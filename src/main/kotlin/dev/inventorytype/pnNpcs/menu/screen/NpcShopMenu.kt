package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTrade
import dev.inventorytype.pnNpcs.model.ShopTemplate
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Магазин NPC: список сделок, включение торговли, заголовок окна и готовые наборы. */
class NpcShopMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val input: TextInput,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID, template: Int = 0) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val shop = npc.shop
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.shop.title", "name" to npc.name)).rows(6))
        if (shop.trades.isEmpty()) builder.slot(22, kit.item(Material.PAPER, "gui.shop.empty"))
        shop.trades.take(kit.listSlots.size).forEachIndexed { index, trade ->
            builder.button(kit.listSlots[index], icon(trade, index)) { click -> handle(player, npcId, index, click, template) }
        }
        val state = kit.texts.text(if (shop.enabled) "gui.flags.on" else "gui.flags.off")
        builder.button(46, kit.item(Material.LEVER, "gui.shop.toggle", "state" to state)) {
            npcs.replace(npc.copy(shop = shop.copy(enabled = !shop.enabled)))
            open(player, npcId, template)
        }
        builder.button(47, kit.item(Material.NAME_TAG, "gui.shop.window-title", "window" to (shop.title ?: kit.texts.raw("gui.values.default")))) { click ->
            if (kit.isRight(click)) {
                npcs.replace(npc.copy(shop = shop.copy(title = null)))
                open(player, npcId, template)
            } else {
                input.ask(player, "gui.shop.window-title-input", shop.title ?: "") { text ->
                    npcs.get(npcId)?.let { npcs.replace(it.copy(shop = it.shop.copy(title = text))) }
                    open(player, npcId, template)
                }
            }
        }
        builder.button(49, kit.item(Material.EMERALD, "gui.shop.add")) {
            npcs.replace(npc.copy(shop = shop.copy(trades = shop.trades + NpcTrade())))
            screens().trade.open(player, npcId, shop.trades.size)
        }
        val templates = ShopTemplate.values()
        val chosen = templates[template % templates.size]
        builder.button(51, kit.item(Material.BOOKSHELF, "gui.shop.template", "template" to kit.texts.raw("gui.shop.templates.${chosen.name}"))) { click ->
            if (kit.isRight(click)) return@button open(player, npcId, (template + 1) % templates.size)
            npcs.replace(npc.copy(shop = shop.copy(trades = shop.trades + chosen.trades())))
            open(player, npcId, template)
        }
        builder.button(52, kit.item(Material.BARRIER, "gui.shop.clear")) {
            npcs.replace(npc.copy(shop = shop.copy(trades = emptyList())))
            open(player, npcId, template)
        }
        builder.button(45, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun handle(player: Player, npcId: UUID, index: Int, click: MenuClick, template: Int) {
        val npc = npcs.get(npcId) ?: return
        val trades = npc.shop.trades.toMutableList()
        when {
            click.click.isShiftClick && click.click.isRightClick -> trades.removeAt(index)
            click.click.isRightClick -> if (index > 0) trades.add(index - 1, trades.removeAt(index))
            else -> return screens().trade.open(player, npcId, index)
        }
        npcs.replace(npc.copy(shop = npc.shop.copy(trades = trades)))
        open(player, npcId, template)
    }

    private fun icon(trade: NpcTrade, index: Int): ItemStack {
        val label = { item: ItemStack? -> item?.let { "${it.amount} × ${it.type.name.lowercase()}" } ?: "-" }
        val base = kit.item(
            trade.result?.type?.takeIf { trade.complete } ?: Material.BARRIER,
            if (trade.complete) "gui.shop.trade" else "gui.shop.trade-incomplete",
            "index" to (index + 1).toString(), "cost1" to label(trade.cost1), "cost2" to label(trade.cost2), "result" to label(trade.result),
        )
        return base
    }
}
