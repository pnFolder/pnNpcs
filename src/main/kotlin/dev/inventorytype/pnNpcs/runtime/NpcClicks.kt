package dev.inventorytype.pnNpcs.runtime

import com.github.retrooper.packetevents.event.SimplePacketListenerAbstract
import com.github.retrooper.packetevents.event.simple.PacketPlayReceiveEvent
import com.github.retrooper.packetevents.protocol.packettype.PacketType
import com.github.retrooper.packetevents.protocol.player.InteractionHand
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity.InteractAction
import dev.inventorytype.pnNpcs.action.NpcActionRunner
import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.EditMode
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.packet.NpcPackets
import dev.inventorytype.pnNpcs.packet.NpcShopWindow
import dev.inventorytype.pnNpcs.text.Texts
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Ловит клик по NPC в потоке сети и передаёт его дальше в главный поток как `NpcClickEvent`. */
class NpcClicks(
    private val plugin: JavaPlugin,
    private val npcs: Npcs,
    private val packets: NpcPackets,
    private val settings: NpcSettings,
    private val runner: NpcActionRunner,
    private val texts: Texts,
    private val editMode: EditMode,
    private val apiBefore: (NpcModel, Player, Boolean) -> Boolean,
    private val apiClick: (NpcModel, Player, Boolean) -> Unit,
    private val openEditor: (Player, UUID) -> Unit,
) : SimplePacketListenerAbstract() {

    private val lastClick = ConcurrentHashMap<Pair<UUID, UUID>, Long>()

    override fun onPacketPlayReceive(event: PacketPlayReceiveEvent) {
        if (event.packetType != PacketType.Play.Client.INTERACT_ENTITY) return
        val wrapper = WrapperPlayClientInteractEntity(event)
        val npcId = packets.npcByEntity(wrapper.entityId) ?: return
        // Для настоящей сущности этого id на сервере нет, поэтому пакет дальше не пускаем.
        event.isCancelled = true
        val action = wrapper.action
        if (action == InteractAction.INTERACT_AT) return
        if (action == InteractAction.INTERACT && wrapper.hand != InteractionHand.MAIN_HAND) return
        val player = event.getPlayer<Player>() ?: return
        if (tooFast(player, npcId)) return
        val right = action != InteractAction.ATTACK
        plugin.server.scheduler.runTask(plugin, Runnable { handle(player, npcId, right) })
    }

    fun forget(playerId: UUID) {
        lastClick.keys.removeIf { it.first == playerId }
    }

    private fun tooFast(player: Player, npcId: UUID): Boolean {
        val cooldown = npcs.get(npcId)?.cooldownMillis ?: settings.clickCooldownMillis
        val now = System.currentTimeMillis()
        val key = player.uniqueId to npcId
        val previous = lastClick[key]
        // Отклонённый клик паузу не продлевает: иначе непрерывное кликанье блокировало бы NPC насовсем.
        if (previous != null && now - previous < cooldown) return true
        lastClick[key] = now
        return false
    }

    private fun handle(player: Player, npcId: UUID, right: Boolean) {
        if (!player.isOnline) return
        val npc = npcs.get(npcId) ?: return
        // Клиент может прислать клик по NPC с любого расстояния: проверяем, что игрок рядом.
        val location = player.location
        if (!location.world.name.equals(npc.world, ignoreCase = true)) return
        val dx = location.x - npc.x
        val dy = location.y - npc.y
        val dz = location.z - npc.z
        if (dx * dx + dy * dy + dz * dz > MAX_CLICK_DISTANCE * MAX_CLICK_DISTANCE) return
        if (editMode.isEditing(player.uniqueId) && player.hasPermission("pnnpcs.admin")) return openEditor(player, npcId)
        val permission = npc.permission
        if (permission != null && !player.hasPermission(permission)) {
            return texts.send(player, "click-denied")
        }
        if (!apiBefore(npc, player, right)) return
        runner.run(player, npc, right)
        apiClick(npc, player, right)
        if (npc.shop.ready) NpcShopWindow.open(player, npc)
    }

    private companion object {
        const val MAX_CLICK_DISTANCE = 8.0
    }
}
