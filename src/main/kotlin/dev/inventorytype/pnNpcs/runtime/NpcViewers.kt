package dev.inventorytype.pnNpcs.runtime

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.packet.NpcPackets
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Кто какого NPC видит. Показывает NPC рядом с игроком и скрывает дальних, обновление раз в секунду. */
class NpcViewers(
    private val plugin: JavaPlugin,
    private val npcs: Npcs,
    private val packets: NpcPackets,
    private val settings: NpcSettings,
) : Listener {

    private val shown = ConcurrentHashMap<UUID, MutableSet<UUID>>()
    private var task: BukkitTask? = null

    /** Игрок начал или перестал видеть NPC. Нужно для событий API. */
    var onShow: (Player, UUID) -> Unit = { _, _ -> }
    var onHide: (Player, UUID) -> Unit = { _, _ -> }

    fun start() {
        task = plugin.server.scheduler.runTaskTimer(plugin, Runnable { plugin.server.onlinePlayers.forEach(::refresh) }, 20L, 20L)
    }

    fun close() {
        task?.cancel()
        task = null
        plugin.server.onlinePlayers.forEach { player ->
            shown.remove(player.uniqueId)?.forEach { packets.despawn(player, it) }
        }
    }

    /** NPC изменился или создан: показать заново тем, кто его видит. */
    fun respawn(npcId: UUID) {
        val npc = npcs.get(npcId) ?: return
        plugin.server.onlinePlayers.forEach { player ->
            val seen = shown[player.uniqueId] ?: return@forEach
            if (seen.remove(npcId)) packets.despawn(player, npcId)
            refreshOne(player, npc)
        }
    }

    /** NPC удалён: убрать у всех. */
    fun hideEverywhere(npcId: UUID) {
        plugin.server.onlinePlayers.forEach { player ->
            if (shown[player.uniqueId]?.remove(npcId) == true) packets.despawn(player, npcId)
        }
        packets.forget(npcId)
    }

    fun isShown(playerId: UUID, npcId: UUID): Boolean = shown[playerId]?.contains(npcId) == true

    fun refresh(player: Player) {
        npcs.all().forEach { refreshOne(player, it) }
        val seen = shown[player.uniqueId] ?: return
        seen.filter { npcs.get(it) == null }.forEach {
            seen.remove(it)
            packets.despawn(player, it)
        }
    }

    private fun refreshOne(player: Player, npc: NpcModel) {
        val seen = shown.computeIfAbsent(player.uniqueId) { ConcurrentHashMap.newKeySet() }
        val visible = inRange(player, npc)
        val has = seen.contains(npc.npcId)
        if (visible && !has) {
            packets.spawn(player, npc)
            seen.add(npc.npcId)
            onShow(player, npc.npcId)
        } else if (!visible && has) {
            packets.despawn(player, npc.npcId)
            seen.remove(npc.npcId)
            onHide(player, npc.npcId)
        }
    }

    private fun inRange(player: Player, npc: NpcModel): Boolean {
        if (!npc.has(NpcFlag.VISIBLE)) return false
        if (!npc.visibility.allows(player)) return false
        val location = player.location
        if (location.world?.name != npc.world) return false
        val distance = npc.visibility.distanceFor(player, settings.viewDistance)
        val dx = location.x - npc.x
        val dy = location.y - npc.y
        val dz = location.z - npc.z
        return dx * dx + dy * dy + dz * dz <= distance * distance
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        plugin.server.scheduler.runTaskLater(plugin, Runnable { if (event.player.isOnline) refresh(event.player) }, 20L)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        shown.remove(event.player.uniqueId)
    }

    // Клиент сам забывает сущности при смене мира и возрождении, поэтому пакеты скрытия не шлём.
    @EventHandler
    fun onWorldChange(event: PlayerChangedWorldEvent) {
        shown.remove(event.player.uniqueId)
        plugin.server.scheduler.runTaskLater(plugin, Runnable { if (event.player.isOnline) refresh(event.player) }, 5L)
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        shown.remove(event.player.uniqueId)
        plugin.server.scheduler.runTaskLater(plugin, Runnable { if (event.player.isOnline) refresh(event.player) }, 10L)
    }

}
