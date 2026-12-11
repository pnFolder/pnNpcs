package dev.inventorytype.pnNpcs.runtime

import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.packet.NpcPackets
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import kotlin.math.floor
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Гравитация для пакетных NPC. У них нет настоящей физики, поэтому падение считаем сами:
 * если под NPC с включённой гравитацией нет опоры, он падает и плавно, с ускорением, приземляется.
 */
class NpcGravity(
    private val plugin: JavaPlugin,
    private val npcs: Npcs,
    private val packets: NpcPackets,
    private val viewers: NpcViewers,
) {

    private class Fall(var y: Double, var speed: Double)

    private val falling = ConcurrentHashMap<UUID, Fall>()
    private var task: BukkitTask? = null
    private var counter = 0

    fun start() {
        task = plugin.server.scheduler.runTaskTimer(plugin, Runnable { tick() }, 20L, STEP_TICKS)
    }

    fun close() {
        task?.cancel()
        task = null
        falling.clear()
    }

    private fun tick() {
        counter++
        val live = npcs.all().filter { it.has(NpcFlag.GRAVITY) }.map { it.npcId }.toSet()
        falling.keys.retainAll(live)
        npcs.all().filter { it.has(NpcFlag.GRAVITY) }.forEach { npc ->
            val state = falling[npc.npcId]
            if (state == null && counter % IDLE_CHECK != 0) return@forEach
            val world = plugin.server.getWorld(npc.world) ?: return@forEach
            if (!world.isChunkLoaded(floor(npc.x).toInt() shr 4, floor(npc.z).toInt() shr 4)) return@forEach
            val y = state?.y ?: npc.y
            val ground = groundBelow(world, npc.x, y, npc.z) ?: return@forEach
            if (y <= ground + EPSILON) {
                if (state != null) land(npc.npcId, ground)
                return@forEach
            }
            val fall = state ?: Fall(y, 0.0).also { falling[npc.npcId] = it }
            fall.speed = minOf(fall.speed + GRAVITY * STEP_TICKS, MAX_SPEED)
            fall.y = maxOf(ground, fall.y - fall.speed * STEP_TICKS)
            val current = fall.y
            plugin.server.onlinePlayers.forEach {
                if (viewers.isShown(it.uniqueId, npc.npcId)) packets.teleport(it, npc.npcId, npc.x, current, npc.z, npc.yaw, npc.pitch)
            }
            if (current <= ground + EPSILON) land(npc.npcId, ground)
        }
    }

    // Фиксируем новое место: NPC сохраняется и заново показывается игрокам уже на земле.
    private fun land(npcId: UUID, ground: Double) {
        falling.remove(npcId)
        npcs.get(npcId)?.let { npcs.replace(it.copy(y = ground)) }
    }

    // Верх первого твёрдого блока под NPC в пределах MAX_DEPTH блоков. Нет опоры: null (пустота).
    private fun groundBelow(world: org.bukkit.World, x: Double, y: Double, z: Double): Double? {
        val bx = floor(x).toInt()
        val bz = floor(z).toInt()
        var by = floor(y - EPSILON).toInt()
        val bottom = maxOf(world.minHeight, by - MAX_DEPTH)
        while (by >= bottom) {
            val block = world.getBlockAt(bx, by, bz)
            if (!block.isPassable) return block.boundingBox.maxY
            by--
        }
        return null
    }

    private companion object {
        const val STEP_TICKS = 2L
        const val IDLE_CHECK = 10
        const val GRAVITY = 0.08
        const val MAX_SPEED = 3.0
        const val MAX_DEPTH = 96
        const val EPSILON = 0.01
    }
}
