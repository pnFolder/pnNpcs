package dev.inventorytype.pnNpcs.api

import dev.inventorytype.npcs.api.Npc
import dev.inventorytype.npcs.api.NpcBuilder
import dev.inventorytype.npcs.api.PnNpcs
import dev.inventorytype.npcs.api.Registration
import dev.inventorytype.npcs.api.click.ClickFilter
import dev.inventorytype.npcs.api.click.ClickType
import dev.inventorytype.npcs.api.click.NpcClick
import dev.inventorytype.npcs.api.event.NpcClickEvent
import dev.inventorytype.npcs.api.event.NpcCreateEvent
import dev.inventorytype.npcs.api.event.NpcHideEvent
import dev.inventorytype.npcs.api.event.NpcRemoveEvent
import dev.inventorytype.npcs.api.event.NpcShowEvent
import dev.inventorytype.npcs.api.event.NpcUpdateEvent
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.packet.NpcPackets
import dev.inventorytype.pnNpcs.runtime.NpcViewers
import dev.inventorytype.pnNpcs.skin.SkinLoader
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.server.PluginDisableEvent
import org.bukkit.plugin.Plugin
import org.pnfolder.pnlibrary.api.events.Event
import kotlin.math.sqrt
import java.util.Optional
import java.util.UUID
import java.util.function.Consumer
import java.util.logging.Level

/** Реализация публичного API для других плагинов. Регистрируется в ServicesManager. */
class NpcApi(
    private val self: Plugin,
    private val npcs: Npcs,
    private val skins: SkinLoader,
    private val packets: NpcPackets,
    private val npcViewers: NpcViewers,
    private val players: NpcPlayers,
) : PnNpcs, Listener {

    private val core = ApiCore(self, npcs, skins, packets, npcViewers, players)
    private val handlers = core.handlers
    private val globalHandlers = core.globalHandlers
    private val walks = core.walks
    private val data = core.data
    private val names = core.names

    // ---------- PnNpcs ----------

    override fun getApiVersion(): Int = PnNpcs.API_VERSION

    override fun create(owner: Plugin, name: String, location: Location): NpcBuilder = NpcBuilderImpl(core, owner, name, location)

    override fun find(nameOrId: String): Optional<Npc> = Optional.ofNullable(npcs.find(nameOrId)?.let { core.handle(it.npcId) })

    override fun byId(id: UUID): Optional<Npc> = Optional.ofNullable(npcs.get(id)?.let { core.handle(it.npcId) })

    override fun all(): List<Npc> = npcs.all().map { core.handle(it.npcId) }

    override fun ownedBy(owner: Plugin): List<Npc> = npcs.all().filter { it.owner == owner.name }.map { core.handle(it.npcId) }

    override fun nearest(location: Location, radius: Double): Optional<Npc> = Optional.ofNullable(nearby(location, radius).firstOrNull())

    override fun nearby(location: Location, radius: Double): List<Npc> {
        val world = location.world?.name ?: return emptyList()
        return npcs.all().filter { it.world == world }
            .map { it to distance(it, location) }.filter { it.second <= radius }.sortedBy { it.second }
            .map { core.handle(it.first.npcId) }
    }

    override fun lookedAt(player: Player): Optional<Npc> = Optional.ofNullable(players.lookedAt(player)?.let { core.handle(it.npcId) })

    override fun inWorld(world: World): List<Npc> = npcs.all().filter { it.world == world.name }.map { core.handle(it.npcId) }

    override fun exists(name: String): Boolean = npcs.findByName(name) != null

    override fun count(): Int = npcs.all().size

    override fun onClick(handler: Consumer<NpcClick>): Registration {
        val entry = ClickEntry(ClickFilter.ANY, handler)
        globalHandlers.add(entry)
        return Registration { globalHandlers.remove(entry) }
    }

    override fun removeAll(owner: Plugin): Int {
        val mine = npcs.all().filter { it.owner == owner.name && !it.persistent }
        mine.forEach { npcs.remove(it.npcId) }
        return mine.size
    }

    private fun distance(npc: NpcModel, at: Location): Double {
        val dx = npc.x - at.x
        val dy = npc.y - at.y
        val dz = npc.z - at.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    // ---------- Мост от плагина ----------

    private fun clickType(right: Boolean, player: Player) = ClickType.of(right, player.isSneaking)

    /** Событие pnLibrary перед всем остальным. Возвращает false, если слушатель запретил клик. */
    fun beforeClick(npc: NpcModel, player: Player, right: Boolean): Boolean {
        val event = NpcClickEvent(NpcClick(core.handle(npc.npcId), player, clickType(right, player)))
        if (event.callEvent()) return true
        event.denyReason?.let { player.sendMessage(LegacyComponentSerializer.legacySection().serialize(it)) }
        return false
    }

    /** Обработчики из кода: вызываются после встроенных действий. */
    fun fire(npc: NpcModel, player: Player, right: Boolean) {
        val click = NpcClick(core.handle(npc.npcId), player, clickType(right, player))
        val own = handlers[npc.npcId] ?: emptyList<ClickEntry>()
        (own + globalHandlers).filter { it.filter.matches(click.clickType) }.forEach {
            try {
                it.handler.accept(click)
            } catch (failure: Throwable) {
                self.logger.log(Level.WARNING, "Ошибка в обработчике клика NPC ${npc.name}", failure)
            }
        }
    }

    fun created(npcId: UUID) {
        npcs.get(npcId)?.let { names[npcId] = it.name }
        call(NpcCreateEvent(core.handle(npcId)))
    }

    fun updated(npcId: UUID) {
        npcs.get(npcId)?.let { names[npcId] = it.name }
        call(NpcUpdateEvent(core.handle(npcId)))
    }

    fun removed(npcId: UUID) {
        handlers.remove(npcId)
        data.remove(npcId)
        walks.remove(npcId)?.task?.cancel()
        call(NpcRemoveEvent(npcId, names.remove(npcId) ?: ""))
    }

    fun shown(player: Player, npcId: UUID) = call(NpcShowEvent(core.handle(npcId), player))

    fun hidden(player: Player, npcId: UUID) = call(NpcHideEvent(core.handle(npcId), player))

    fun track(all: List<NpcModel>) = all.forEach { names[it.npcId] = it.name }

    fun close() {
        walks.values.forEach { it.task.cancel() }
        walks.clear()
    }

    // События pnLibrary отправляются из основного потока сервера.
    private fun call(event: Event) {
        if (self.server.isPrimaryThread) event.callEvent()
        else self.server.scheduler.runTask(self, Runnable { event.callEvent() })
    }

    @EventHandler
    fun onPluginDisable(event: PluginDisableEvent) {
        if (event.plugin !== self) removeAll(event.plugin)
    }
}
