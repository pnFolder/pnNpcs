package dev.inventorytype.pnNpcs.menu.screen

import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.model.Angle
import dev.inventorytype.pnNpcs.model.Limb
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.model.PosePreset
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Стиль: цвет свечения, поза тела и повороты частей тела у стойки для брони. */
class NpcStyleMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID, preset: Int = 0) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val style = npc.style
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.style.title", "name" to npc.name)).rows(5))
        val glowName = style.glow?.let { colorName(it.name) } ?: kit.texts.raw("gui.values.none")
        builder.button(10, kit.item(kit.material(style.glow?.icon ?: "GLOWSTONE_DUST"), "gui.style.glow", "glow" to glowName)) { click ->
            val next = when {
                kit.isDrop(click) -> null
                click.click.isRightClick -> (style.glow ?: dev.inventorytype.pnNpcs.model.GlowColor.WHITE).next(-1)
                else -> (style.glow ?: dev.inventorytype.pnNpcs.model.GlowColor.BLACK).let { if (style.glow == null) it else it.next(1) }
            }
            // Цвет виден только при включённом свечении, поэтому включаем его вместе с цветом.
            npcs.replace(npc.copy(style = style.copy(glow = next), flags = if (next != null) npc.flags + NpcFlag.GLOWING else npc.flags))
            open(player, npcId, preset)
        }
        builder.button(11, kit.item(kit.material(style.pose.icon), "gui.style.pose", "pose" to kit.texts.raw("gui.style.poses.${style.pose.name}"))) { click ->
            npcs.replace(npc.copy(style = style.copy(pose = style.pose.next(if (click.click.isRightClick) -1 else 1))))
            open(player, npcId, preset)
        }
        val presets = PosePreset.values()
        val current = presets[preset % presets.size]
        builder.button(12, kit.item(Material.ARMOR_STAND, "gui.style.preset", "preset" to kit.texts.raw("gui.style.presets.${current.name}"))) { click ->
            if (click.click.isRightClick) return@button open(player, npcId, (preset + 1) % presets.size)
            npcs.replace(npc.copy(style = style.copy(limbs = current.limbs), flags = if (current.arms) npc.flags + NpcFlag.ARMS else npc.flags))
            open(player, npcId, preset)
        }
        if (npc.type == EntityTypes.ARMOR_STAND) {
            Limb.values().forEachIndexed { index, limb ->
                val angle = style.limbs[limb] ?: Angle()
                val text = "%.0f / %.0f / %.0f".format(angle.x, angle.y, angle.z)
                builder.button(19 + index, kit.item(kit.material(limb.icon), "gui.style.limb", "part" to kit.texts.raw("gui.style.limbs.${limb.name}"), "angle" to text, "step" to STEP.toInt().toString())) { click ->
                    turn(player, npcId, limb, click.click, preset)
                }
            }
        } else {
            builder.button(22, kit.item(Material.ARMOR_STAND, "gui.style.make-stand")) {
                NpcTypes.byName("armor_stand")?.let { stand ->
                    npcs.replace(npc.copy(type = stand, flags = npc.flags + NpcFlag.ARMS))
                }
                open(player, npcId, preset)
            }
        }
        builder.button(36, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun turn(player: Player, npcId: UUID, limb: Limb, click: ClickType, preset: Int) {
        val npc = npcs.get(npcId) ?: return
        val current = npc.style.limbs[limb] ?: Angle()
        val updated = when {
            click == ClickType.DROP || click == ClickType.CONTROL_DROP -> null
            click == ClickType.MIDDLE -> current.plus(0f, 0f, STEP)
            click.isShiftClick -> current.plus(0f, if (click.isRightClick) -STEP else STEP, 0f)
            else -> current.plus(if (click.isRightClick) -STEP else STEP, 0f, 0f)
        }
        val limbs = if (updated == null) npc.style.limbs - limb else npc.style.limbs + (limb to updated)
        npcs.replace(npc.copy(style = npc.style.copy(limbs = limbs), flags = npc.flags + NpcFlag.ARMS))
        open(player, npcId, preset)
    }

    private fun colorName(name: String): String = name.lowercase().replace('_', ' ')

    private companion object {
        const val STEP = 15f
    }
}
