package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Переключатели внешности и поведения: гравитация, свечение, присед и другие. */
class NpcFlagsMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.flags.title", "name" to npc.name)).rows(5))
        NpcFlag.values().forEachIndexed { index, flag ->
            val state = kit.texts.text(if (npc.has(flag)) "gui.flags.on" else "gui.flags.off")
            builder.button(SLOTS[index], kit.item(kit.material(flag.icon), "gui.flags.${flag.name}", "state" to state)) {
                toggle(player, npcId, flag)
            }
        }
        builder.button(36, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun toggle(player: Player, npcId: UUID, flag: NpcFlag) {
        val npc = npcs.get(npcId) ?: return
        val updated = npc.toggled(flag)
        npcs.replace(updated)
        kit.texts.send(player, if (updated.has(flag)) "flag-on" else "flag-off", "npc" to npc.name, "flag" to flag.name.lowercase())
        open(player, npcId)
    }

    private companion object {
        val SLOTS = listOf(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23)
    }
}
