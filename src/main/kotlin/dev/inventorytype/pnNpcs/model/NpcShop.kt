package dev.inventorytype.pnNpcs.model

import org.bukkit.Material
import org.bukkit.inventory.ItemStack

/** Одна сделка: одна или две цены и товар. Пока цена или товар не заданы, сделка не показывается игрокам. */
data class NpcTrade(
    val cost1: ItemStack? = null,
    val cost2: ItemStack? = null,
    val result: ItemStack? = null,
) {
    val complete: Boolean get() = cost1 != null && result != null
}

/** Торговля: клик по NPC открывает окно торговли, как у жителя. */
data class NpcShop(
    val enabled: Boolean = false,
    val title: String? = null,
    val trades: List<NpcTrade> = emptyList(),
) {
    val ready: Boolean get() = enabled && trades.any { it.complete }
}

/** Готовые наборы сделок для быстрого старта. Предметы, которых нет в этой версии игры, пропускаются. */
enum class ShopTemplate(private val build: () -> List<NpcTrade>) {
    FARMER({
        listOfNotNull(
            trade("WHEAT", 20, null, 0, "EMERALD", 1), trade("CARROT", 22, null, 0, "EMERALD", 1),
            trade("EMERALD", 1, null, 0, "BREAD", 6), trade("EMERALD", 2, null, 0, "PUMPKIN_PIE", 4),
        )
    }),
    BLACKSMITH({
        listOfNotNull(
            trade("COAL", 15, null, 0, "EMERALD", 1), trade("EMERALD", 6, null, 0, "IRON_SWORD", 1),
            trade("EMERALD", 8, null, 0, "IRON_CHESTPLATE", 1), trade("EMERALD", 4, "IRON_INGOT", 4, "IRON_PICKAXE", 1),
        )
    }),
    MINER({
        listOfNotNull(
            trade("IRON_INGOT", 8, null, 0, "EMERALD", 1), trade("GOLD_INGOT", 6, null, 0, "EMERALD", 1),
            trade("DIAMOND", 1, null, 0, "EMERALD", 6), trade("EMERALD", 3, null, 0, "TORCH", 32),
        )
    }),
    WIZARD({
        listOfNotNull(
            trade("EMERALD", 5, null, 0, "EXPERIENCE_BOTTLE", 3), trade("LAPIS_LAZULI", 12, null, 0, "EMERALD", 1),
            trade("EMERALD", 10, "BOOK", 1, "ENCHANTED_GOLDEN_APPLE", 1),
        )
    });

    fun trades(): List<NpcTrade> = build()

    companion object {
        fun byName(name: String): ShopTemplate? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }

        private fun trade(a: String, an: Int, b: String?, bn: Int, r: String, rn: Int): NpcTrade? {
            val cost1 = Material.matchMaterial(a)?.let { ItemStack(it, an) } ?: return null
            val cost2 = b?.let { name -> Material.matchMaterial(name)?.let { ItemStack(it, bn) } }
            val result = Material.matchMaterial(r)?.let { ItemStack(it, rn) } ?: return null
            return NpcTrade(cost1, cost2, result)
        }
    }
}
