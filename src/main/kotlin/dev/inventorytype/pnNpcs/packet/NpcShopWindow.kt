package dev.inventorytype.pnNpcs.packet

import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.text.Colors
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.MerchantRecipe

/** Открывает игроку окно торговли NPC. Обмены берутся из настроек NPC, запас предметов не ограничен. */
object NpcShopWindow {

    private const val UNLIMITED = 1_000_000

    fun open(player: Player, npc: NpcModel) {
        @Suppress("DEPRECATION")
        val merchant = Bukkit.createMerchant(Colors.color(npc.shop.title ?: npc.displayName ?: npc.name))
        merchant.recipes = npc.shop.trades.filter { it.complete }.map { trade ->
            MerchantRecipe(trade.result!!.clone(), UNLIMITED).also { recipe ->
                recipe.addIngredient(trade.cost1!!.clone())
                trade.cost2?.let { recipe.addIngredient(it.clone()) }
                recipe.setExperienceReward(false)
            }
        }
        player.openMerchant(merchant, true)
    }
}
