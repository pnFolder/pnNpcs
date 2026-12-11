package dev.inventorytype.pnNpcs.runtime

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.packet.NpcPackets
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Поворачивает NPC к игрокам. Каждому зрителю поворот отправляется отдельно: либо на него самого,
 * либо на ближайшего игрока. Когда цели нет, NPC возвращается в исходное положение.
 */
class NpcLooks(
    private val plugin: JavaPlugin,
    private val npcs: Npcs,
    private val packets: NpcPackets,
    private val viewers: NpcViewers,
    private val settings: NpcSettings,
) {

    private val lastSent = ConcurrentHashMap<Pair<UUID, UUID>, Pair<Float, Float>>()
    private var task: BukkitTask? = null

    fun start() {
        task = plugin.server.scheduler.runTaskTimer(plugin, Runnable { tick() }, 20L, settings.lookIntervalTicks.toLong())
    }

    fun close() {
        task?.cancel()
        task = null
        lastSent.clear()
    }

    private fun tick() {
        val watchers = npcs.all().filter { it.look.mode != LookMode.OFF }
        if (watchers.isEmpty()) return
        val online = plugin.server.onlinePlayers
        watchers.forEach { npc ->
            val range = npc.look.range ?: settings.lookRange
            val candidates = online.filter { it.world.name == npc.world && npc.look.allows(it) && distanceSquared(it, npc) <= range * range }
            val nearest = if (npc.look.mode == LookMode.NEAREST) candidates.minByOrNull { distanceSquared(it, npc) } else null
            online.forEach { viewer ->
                if (!viewers.isShown(viewer.uniqueId, npc.npcId)) return@forEach
                val target = if (npc.look.mode == LookMode.NEAREST) nearest else viewer.takeIf { it in candidates }
                aim(viewer, npc, target)
            }
        }
    }

    private fun aim(viewer: Player, npc: NpcModel, target: Player?) {
        val key = viewer.uniqueId to npc.npcId
        if (target == null) {
            if (lastSent.remove(key) != null) packets.look(viewer, npc.npcId, npc.yaw, npc.pitch)
            return
        }
        val eyes = target.eyeLocation
        val dx = eyes.x - npc.x
        val dy = eyes.y - (npc.y + EYE_HEIGHT)
        val dz = eyes.z - npc.z
        val yaw = Math.toDegrees(atan2(-dx, dz)).toFloat()
        val pitch = Math.toDegrees(-atan2(dy, sqrt(dx * dx + dz * dz))).toFloat()
        val previous = lastSent[key]
        if (previous != null && abs(previous.first - yaw) < MIN_STEP && abs(previous.second - pitch) < MIN_STEP) return
        lastSent[key] = yaw to pitch
        packets.look(viewer, npc.npcId, yaw, pitch)
    }

    private fun distanceSquared(player: Player, npc: NpcModel): Double {
        val dx = player.location.x - npc.x
        val dy = player.location.y - npc.y
        val dz = player.location.z - npc.z
        return dx * dx + dy * dy + dz * dz
    }

    private companion object {
        const val MIN_STEP = 2f
        const val EYE_HEIGHT = 1.6
    }
}
