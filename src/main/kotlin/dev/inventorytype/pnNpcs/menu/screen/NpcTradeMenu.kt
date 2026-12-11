package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.model.NpcTrade
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.pnfolder.pnlibrary.bukkit.inventory.MenuSession
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/**
 * Одна сделка: цена 1, цена 2 (необязательно) и товар. Три слота настоящие: предмет кладут и забирают как в сундуке
 * (с курсора или Shift-кликом из инвентаря). Сохраняется при выходе из меню и при нажатии кнопок.
 */
class NpcTradeMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val screens: () -> NpcMenus,
) {

    private enum class Part(val slot: Int) { COST1(10), COST2(12), RESULT(16) }

    fun open(player: Player, npcId: UUID, index: Int) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val trade = npc.shop.trades.getOrNull(index) ?: return screens().shop.open(player, npcId)
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.trade.title", "index" to (index + 1).toString())).rows(4))
        Part.values().forEach { part ->
            val stack = stack(trade, part)
            if (stack == null) builder.editable(part.slot) else builder.editable(part.slot, stack.clone())
        }
        builder.slot(11, kit.item(Material.PAPER, "gui.trade.cost1"))
        builder.slot(13, kit.item(Material.PAPER, "gui.trade.cost2"))
        builder.slot(15, kit.item(Material.ARROW, "gui.trade.arrow"))
        builder.slot(17, kit.item(Material.PAPER, "gui.trade.result"))
        builder.button(27, kit.back()) { click ->
            save(click.session, npcId, index)
            screens().shop.open(player, npcId)
        }
        builder.button(35, kit.item(Material.TNT, "gui.trade.delete")) { click ->
            // Закрытие меню ниже тоже сохранит, поэтому сначала помечаем сделку удалённой.
            deleted.add(click.session)
            change(npcId) { it.copy(shop = it.shop.copy(trades = it.shop.trades.filterIndexed { i, _ -> i != index })) }
            screens().shop.open(player, npcId)
        }
        builder.onClose { close -> save(close.session, npcId, index) }
        kit.open(player, builder.build())
    }

    private val deleted = java.util.Collections.newSetFromMap(java.util.WeakHashMap<MenuSession, Boolean>())

    private fun stack(trade: NpcTrade, part: Part): ItemStack? = when (part) {
        Part.COST1 -> trade.cost1
        Part.COST2 -> trade.cost2
        Part.RESULT -> trade.result
    }

    // Читаем три слота прямо из окна и записываем в сделку.
    private fun save(session: MenuSession, npcId: UUID, index: Int) {
        if (session in deleted) return
        val inventory = session.inventory
        fun read(part: Part): ItemStack? = inventory.getItem(part.slot)?.takeIf { it.type != Material.AIR }?.clone()
        val npc = npcs.get(npcId) ?: return
        val trade = npc.shop.trades.getOrNull(index) ?: return
        val updated = trade.copy(cost1 = read(Part.COST1), cost2 = read(Part.COST2), result = read(Part.RESULT))
        if (updated == trade) return
        change(npcId) { it.copy(shop = it.shop.copy(trades = it.shop.trades.mapIndexed { i, t -> if (i == index) updated else t })) }
    }

    private fun change(npcId: UUID, edit: (dev.inventorytype.pnNpcs.model.NpcModel) -> dev.inventorytype.pnNpcs.model.NpcModel) {
        npcs.get(npcId)?.let { npcs.replace(edit(it)) }
    }
}
