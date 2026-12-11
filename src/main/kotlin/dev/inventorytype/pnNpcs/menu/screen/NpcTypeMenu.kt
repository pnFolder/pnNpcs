package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcIcons
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Выбор типа NPC из всех поддерживаемых живых существ, постранично. */
class NpcTypeMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID, page: Int = 0) {
        val npc = npcs.get(npcId) ?: return
        val names = NpcTypes.names()
        val pages = kit.pages(names.size, kit.listSlots.size)
        val current = page.coerceIn(0, pages - 1)
        val title = kit.texts.text(
            "gui.types.title", "name" to npc.name, "page" to (current + 1).toString(), "pages" to pages.toString(),
        )
        val builder = kit.frame(Menus.chest(title).rows(6))
        names.drop(current * kit.listSlots.size).take(kit.listSlots.size).forEachIndexed { index, name ->
            val type = NpcTypes.byName(name) ?: return@forEachIndexed
            val selected = if (type == npc.type) kit.texts.text("gui.types.selected") else ""
            builder.button(kit.listSlots[index], kit.item(NpcIcons.of(type), "gui.types.type", "type" to name, "selected" to selected)) {
                val fresh = npcs.get(npcId) ?: return@button
                npcs.replace(fresh.copy(type = type))
                kit.texts.send(player, "type-set", "npc" to fresh.name, "type" to name)
                screens().edit.open(player, npcId)
            }
        }
        kit.nav(builder, current, pages, { open(player, npcId, current - 1) }, { open(player, npcId, current + 1) })
        builder.button(49, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }
}
