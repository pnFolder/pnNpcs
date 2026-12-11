package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcIcons
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.Menus

/** Главное меню: все NPC постранично, создание нового. */
class NpcListMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val input: TextInput,
    private val players: NpcPlayers,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, page: Int = 0) {
        val all = npcs.all()
        val pages = kit.pages(all.size, kit.listSlots.size)
        val current = page.coerceIn(0, pages - 1)
        val title = kit.texts.text("gui.list.title", "page" to (current + 1).toString(), "pages" to pages.toString())
        val builder = kit.frame(Menus.chest(title).rows(6))
        if (all.isEmpty()) builder.slot(22, kit.item(Material.PAPER, "gui.list.empty"))
        all.drop(current * kit.listSlots.size).take(kit.listSlots.size).forEachIndexed { index, npc ->
            builder.button(kit.listSlots[index], icon(npc)) { click -> handle(player, npc, click, current) }
        }
        kit.nav(builder, current, pages, { open(player, current - 1) }, { open(player, current + 1) })
        builder.button(48, kit.item(Material.EMERALD, "gui.list.create")) {
            input.ask(player, "gui.create.title", "") { name -> create(player, name) }
        }
        builder.button(49, kit.close()) { it.close() }
        kit.open(player, builder.build())
    }

    private fun handle(player: Player, npc: NpcModel, click: MenuClick, page: Int) {
        when {
            kit.isDrop(click) -> {
                players.clone(player, npc)
                open(player, page)
            }
            click.click.isShiftClick && click.click.isRightClick -> screens().confirm.open(player, npc) { open(player, page) }
            click.click.isRightClick -> players.teleport(player, npc)
            else -> screens().edit.open(player, npc.npcId)
        }
    }

    private fun create(player: Player, name: String) {
        if (!players.create(player, name)) return open(player)
        npcs.findByName(name)?.let { screens().edit.open(player, it.npcId) }
    }

    private fun icon(npc: NpcModel) = kit.item(
        NpcIcons.of(npc.type), "gui.list.npc",
        "name" to npc.name, "type" to NpcTypes.nameOf(npc.type), "world" to npc.world,
        "x" to npc.x.toInt().toString(), "y" to npc.y.toInt().toString(), "z" to npc.z.toInt().toString(),
        "skin" to kit.texts.raw(if (npc.skin != null) "gui.values.skin-yes" else "gui.values.none"),
        "visible" to kit.texts.raw(if (npc.has(NpcFlag.VISIBLE)) "gui.values.yes" else "gui.values.no"),
        "actions" to (npc.actions.size + npc.description.size).toString(),
    )
}
