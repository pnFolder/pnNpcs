package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.MenuBuilder
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import kotlin.math.floor
import java.util.UUID

/** Точная настройка положения: каждая координата и поворот правятся кликами, шаг выбирается. */
class NpcPositionMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val players: NpcPlayers,
    private val screens: () -> NpcMenus,
) {

    private val stepIndex = HashMap<UUID, Int>()

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val step = STEPS[stepIndex[player.uniqueId] ?: DEFAULT_STEP]
        val v = arrayOf(
            "name" to npc.name, "world" to npc.world, "step" to "%.2f".format(step), "angle" to ANGLE.toInt().toString(),
            "x" to "%.2f".format(npc.x), "y" to "%.2f".format(npc.y), "z" to "%.2f".format(npc.z),
            "yaw" to "%.0f".format(npc.yaw), "pitch" to "%.0f".format(npc.pitch),
        )
        val here = player.location
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.position.title", "name" to npc.name)).rows(5))
        number(builder, 10, Material.RED_CONCRETE, "gui.position.x", v, player, npcId, npc.x, step, 10.0, here.x) { n, value -> n.copy(x = value) }
        number(builder, 11, Material.LIME_CONCRETE, "gui.position.y", v, player, npcId, npc.y, step, 10.0, here.y) { n, value -> n.copy(y = value) }
        number(builder, 12, Material.BLUE_CONCRETE, "gui.position.z", v, player, npcId, npc.z, step, 10.0, here.z) { n, value -> n.copy(z = value) }
        number(builder, 14, Material.COMPASS, "gui.position.yaw", v, player, npcId, npc.yaw.toDouble(), ANGLE, 3.0, here.yaw.toDouble()) { n, value ->
            n.copy(yaw = wrap(value).toFloat())
        }
        number(builder, 15, Material.ARROW, "gui.position.pitch", v, player, npcId, npc.pitch.toDouble(), ANGLE, 3.0, here.pitch.toDouble()) { n, value ->
            n.copy(pitch = value.coerceIn(-90.0, 90.0).toFloat())
        }
        builder.button(13, kit.item(Material.REPEATER, "gui.position.step", *v)) { click ->
            val size = STEPS.size
            val shift = if (kit.isRight(click)) -1 else 1
            stepIndex[player.uniqueId] = ((stepIndex[player.uniqueId] ?: DEFAULT_STEP) + shift + size) % size
            open(player, npcId)
        }
        builder.button(20, kit.item(Material.ENDER_PEARL, "gui.position.to-me", *v)) {
            change(player, npcId) { n ->
                n.copy(world = here.world!!.name, x = here.x, y = here.y, z = here.z, yaw = here.yaw, pitch = here.pitch)
            }
        }
        builder.button(21, kit.item(Material.TARGET, "gui.position.center", *v)) {
            change(player, npcId) { n -> n.copy(x = floor(n.x) + 0.5, z = floor(n.z) + 0.5, y = floor(n.y)) }
        }
        builder.button(22, kit.item(Material.PLAYER_HEAD, "gui.position.face", *v)) {
            change(player, npcId) { n -> players.facing(player, n) }
        }
        builder.button(23, kit.item(Material.DIRT, "gui.position.ground", *v)) { ground(player, npcId) }
        builder.button(24, kit.item(Material.MAP, "gui.position.world", *v)) { click ->
            val worlds = player.server.worlds.map { it.name }
            change(player, npcId) { n ->
                when {
                    kit.isRight(click) && worlds.isNotEmpty() -> {
                        val step = if (click.click.isShiftClick) -1 else 1
                        n.copy(world = worlds[(worlds.indexOf(n.world).coerceAtLeast(0) + step + worlds.size) % worlds.size])
                    }
                    else -> n.copy(world = here.world!!.name)
                }
            }
        }
        builder.button(36, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun number(
        builder: MenuBuilder, slot: Int, material: Material, path: String, values: Array<Pair<String, String>>,
        player: Player, npcId: UUID, current: Double, step: Double, shiftFactor: Double, here: Double,
        apply: (NpcModel, Double) -> NpcModel,
    ) {
        builder.button(slot, kit.item(material, path, *values)) { click: MenuClick ->
            val next = if (kit.isDrop(click)) here else current + kit.delta(click, step, shiftFactor)
            change(player, npcId) { apply(it, next) }
        }
    }

    private fun ground(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return
        val world = player.server.getWorld(npc.world) ?: return
        val top = world.getHighestBlockYAt(floor(npc.x).toInt(), floor(npc.z).toInt()) + 1.0
        change(player, npcId) { it.copy(y = top) }
    }

    private fun change(player: Player, npcId: UUID, edit: (NpcModel) -> NpcModel) {
        val npc = npcs.get(npcId) ?: return
        npcs.replace(edit(npc))
        open(player, npcId)
    }

    private fun wrap(angle: Double): Double = ((angle + 180.0) % 360.0 + 360.0) % 360.0 - 180.0

    private companion object {
        val STEPS = doubleArrayOf(0.05, 0.1, 0.25, 0.5, 1.0, 2.0, 5.0)
        const val DEFAULT_STEP = 3
        const val ANGLE = 15.0
    }
}
