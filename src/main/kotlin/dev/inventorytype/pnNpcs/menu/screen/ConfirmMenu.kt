package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus

/** Подтверждение удаления NPC. */
class ConfirmMenu(private val kit: MenuKit, private val npcs: Npcs, private val afterDelete: (Player) -> Unit) {

    fun open(player: Player, npc: NpcModel, cancel: () -> Unit) {
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.confirm.title", "name" to npc.name)).rows(3))
        builder.button(11, kit.item(Material.RED_CONCRETE, "gui.confirm.yes", "name" to npc.name)) {
            npcs.remove(npc.npcId)
            kit.texts.send(player, "removed", "npc" to npc.name)
            afterDelete(player)
        }
        builder.button(15, kit.item(Material.LIME_CONCRETE, "gui.confirm.no", "name" to npc.name)) { cancel() }
        kit.open(player, builder.build())
    }
}
