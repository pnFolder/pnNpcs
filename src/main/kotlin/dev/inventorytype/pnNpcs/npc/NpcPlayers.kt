package dev.inventorytype.pnNpcs.npc

import com.github.retrooper.packetevents.protocol.entity.type.EntityType
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.text.Texts
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.util.Vector
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.sqrt

/** Действия над NPC от лица игрока: создать на своём месте, телепортироваться. Общие для команды и меню. */
class NpcPlayers(private val plugin: JavaPlugin, private val npcs: Npcs, private val texts: Texts) {

    fun create(player: Player, name: String, type: EntityType? = null): Boolean {
        val here = player.location
        val base = NpcModel(
            name = name, world = here.world!!.name,
            x = here.x, y = here.y, z = here.z, yaw = here.yaw, pitch = here.pitch,
        )
        val npc = if (type != null) base.copy(type = type) else base
        return try {
            npcs.add(npc)
            texts.send(player, "created", "npc" to npc.name, "type" to NpcTypes.nameOf(npc.type))
            true
        } catch (failure: IllegalArgumentException) {
            texts.send(player, "name-taken", "npc" to name)
            false
        }
    }

    fun teleport(player: Player, npc: NpcModel) {
        val world = plugin.server.getWorld(npc.world) ?: return
        player.teleport(Location(world, npc.x, npc.y, npc.z, npc.yaw, npc.pitch))
        texts.send(player, "teleported", "npc" to npc.name)
    }

    /** Копия NPC на месте игрока. Без имени подбирается свободное `имя-copy`. */
    fun clone(player: Player, source: NpcModel, name: String? = null): NpcModel? {
        val here = player.location
        val copy = source.copy(
            npcId = UUID.randomUUID(), name = name ?: freeName(source.name), world = here.world!!.name,
            x = here.x, y = here.y, z = here.z, yaw = here.yaw, pitch = here.pitch,
        )
        return try {
            npcs.add(copy)
            texts.send(player, "cloned", "npc" to source.name, "copy" to copy.name)
            copy
        } catch (failure: IllegalArgumentException) {
            texts.send(player, "name-taken", "npc" to copy.name)
            null
        }
    }

    /** NPC с углами, при которых он смотрит игроку в глаза. */
    fun facing(player: Player, npc: NpcModel): NpcModel {
        val eyes = player.eyeLocation
        val dx = eyes.x - npc.x
        val dy = eyes.y - (npc.y + 1.6)
        val dz = eyes.z - npc.z
        val yaw = Math.toDegrees(atan2(-dx, dz)).toFloat()
        val pitch = Math.toDegrees(-atan2(dy, sqrt(dx * dx + dz * dz))).toFloat()
        return npc.copy(yaw = yaw, pitch = pitch)
    }

    private fun freeName(base: String): String {
        var index = 1
        while (true) {
            val candidate = if (index == 1) "$base-copy" else "$base-copy$index"
            if (npcs.findByName(candidate) == null) return candidate
            index++
        }
    }

    /** Ближайший NPC в радиусе: для цели `@near`. */
    fun nearest(player: Player, radius: Double = 16.0): NpcModel? =
        inWorld(player).map { it to distance(player, it) }.filter { it.second <= radius }.minByOrNull { it.second }?.first

    /** NPC, на которого смотрит игрок (в пределах около 14 градусов): для цели `@look`. */
    fun lookedAt(player: Player, range: Double = 12.0): NpcModel? {
        val eyes = player.eyeLocation
        val direction = eyes.direction
        return inWorld(player).mapNotNull { npc ->
            val toNpc = Vector(npc.x - eyes.x, npc.y + 1.0 - eyes.y, npc.z - eyes.z)
            val length = toNpc.length()
            if (length == 0.0 || length > range || toNpc.dot(direction) / length < LOOK_COSINE) null else npc to length
        }.minByOrNull { it.second }?.first
    }

    fun distance(player: Player, npc: NpcModel): Double {
        val dx = player.location.x - npc.x
        val dy = player.location.y - npc.y
        val dz = player.location.z - npc.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun nearby(player: Player, radius: Double): List<Pair<NpcModel, Double>> =
        inWorld(player).map { it to distance(player, it) }.filter { it.second <= radius }.sortedBy { it.second }

    private fun inWorld(player: Player): List<NpcModel> = npcs.all().filter { it.world == player.world.name }

    private companion object {
        const val LOOK_COSINE = 0.97
    }
}
