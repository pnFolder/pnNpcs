package dev.inventorytype.pnNpcs.command

import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTrade
import dev.inventorytype.pnNpcs.model.ShopTemplate
import org.bukkit.command.CommandSender

/** Торговля NPC. */
class ShopCommands(context: CommandContext) : CommandGroup(context) {

    fun shop(sender: CommandSender, npc: NpcModel, args: Array<String>) {
        val shop = npc.shop
        val tail = args.drop(3).joinToString(" ")
        when (args.getOrNull(2)?.lowercase()) {
            "on" -> { npcs.replace(npc.copy(shop = shop.copy(enabled = true))); texts.send(sender, "shop-on", "npc" to npc.name) }
            "off" -> { npcs.replace(npc.copy(shop = shop.copy(enabled = false))); texts.send(sender, "shop-off", "npc" to npc.name) }
            "clear" -> { npcs.replace(npc.copy(shop = shop.copy(trades = emptyList()))); texts.send(sender, "shop-cleared", "npc" to npc.name) }
            "title" -> {
                npcs.replace(npc.copy(shop = shop.copy(title = if (isClear(tail)) null else tail)))
                texts.send(sender, "shop-title", "npc" to npc.name, "title" to tail.ifEmpty { "-" })
            }
            "list" -> shop.trades.forEachIndexed { i, t ->
                val label = { item: org.bukkit.inventory.ItemStack? -> item?.let { "${it.amount} ${it.type.name.lowercase()}" } ?: "-" }
                sender.sendMessage("§7${i + 1}. §f${label(t.cost1)} §8+ §f${label(t.cost2)} §8→ §f${label(t.result)}")
            }
            "remove" -> {
                val index = (args.getOrNull(3)?.toIntOrNull() ?: 0) - 1
                if (index !in shop.trades.indices) return texts.send(sender, "shop-usage")
                npcs.replace(npc.copy(shop = shop.copy(trades = shop.trades.filterIndexed { i, _ -> i != index })))
                texts.send(sender, "shop-removed", "npc" to npc.name, "index" to (index + 1).toString())
            }
            "add" -> {
                val player = playerOrNull(sender) ?: return
                val result = player.inventory.itemInMainHand.takeIf { !it.type.isAir }
                val cost = player.inventory.itemInOffHand.takeIf { !it.type.isAir }
                if (result == null || cost == null) return texts.send(sender, "shop-hands")
                npcs.replace(npc.copy(shop = shop.copy(trades = shop.trades + NpcTrade(cost.clone(), null, result.clone()))))
                texts.send(sender, "shop-added", "npc" to npc.name, "trade" to (shop.trades.size + 1).toString())
            }
            "template" -> {
                val template = ShopTemplate.byName(args.getOrNull(3) ?: "")
                    ?: return texts.send(sender, "shop-template-usage", "templates" to ShopTemplate.values().joinToString(", ") { it.name.lowercase() })
                npcs.replace(npc.copy(shop = shop.copy(trades = shop.trades + template.trades())))
                texts.send(sender, "shop-template", "npc" to npc.name, "template" to template.name.lowercase())
            }
            "copy" -> {
                val source = args.getOrNull(3)?.let { npcs.find(it) } ?: return texts.send(sender, "not-found", "npc" to (args.getOrNull(3) ?: "-"))
                npcs.replace(npc.copy(shop = source.shop))
                texts.send(sender, "shop-copied", "npc" to npc.name, "source" to source.name)
            }
            "open" -> {
                val player = playerOrNull(sender) ?: return
                if (npc.shop.trades.none { it.complete }) texts.send(sender, "shop-empty", "npc" to npc.name)
                else dev.inventorytype.pnNpcs.packet.NpcShopWindow.open(player, npc)
            }
            else -> texts.send(sender, "shop-usage")
        }
    }
}
