package dev.inventorytype.pnNpcs.menu

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcTiles
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.menu.screen.ConfirmMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcActionsMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcBehaviorMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcEditMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcEquipmentMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcFlagsMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcHologramMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcListMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcLookMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcPositionMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcShopMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcStyleMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcTradeMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcTypeMenu
import dev.inventorytype.pnNpcs.menu.screen.NpcVisibilityMenu
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.skin.SkinLoader
import org.bukkit.entity.Player

/** Корень меню: все экраны и переходы между ними. Экраны создаются при первом обращении. */
class NpcMenus(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val skins: SkinLoader,
    private val players: NpcPlayers,
    private val settings: NpcSettings,
    private val summaries: NpcSummaries,
) {

    private val input = TextInput(kit)
    private val tiles = NpcTiles(kit, npcs, input)
    private val screens = { this }

    val list: NpcListMenu by lazy { NpcListMenu(kit, npcs, input, players, screens) }
    val edit: NpcEditMenu by lazy { NpcEditMenu(kit, npcs, input, skins, players, summaries, screens) }
    val types: NpcTypeMenu by lazy { NpcTypeMenu(kit, npcs, screens) }
    val position: NpcPositionMenu by lazy { NpcPositionMenu(kit, npcs, players, screens) }
    val flags: NpcFlagsMenu by lazy { NpcFlagsMenu(kit, npcs, screens) }
    val equipment: NpcEquipmentMenu by lazy { NpcEquipmentMenu(kit, npcs, screens) }
    val behavior: NpcBehaviorMenu by lazy { NpcBehaviorMenu(kit, npcs, tiles, settings, summaries, screens) }
    val visibility: NpcVisibilityMenu by lazy { NpcVisibilityMenu(kit, npcs, tiles, input, settings, summaries, screens) }
    val look: NpcLookMenu by lazy { NpcLookMenu(kit, npcs, tiles, settings, summaries, screens) }
    val style: NpcStyleMenu by lazy { NpcStyleMenu(kit, npcs, screens) }
    val shop: NpcShopMenu by lazy { NpcShopMenu(kit, npcs, input, screens) }
    val trade: NpcTradeMenu by lazy { NpcTradeMenu(kit, npcs, screens) }
    val actions: NpcActionsMenu by lazy { NpcActionsMenu(kit, npcs, input, screens) }
    val hologram: NpcHologramMenu by lazy { NpcHologramMenu(kit, npcs, input, screens) }
    val confirm: ConfirmMenu by lazy { ConfirmMenu(kit, npcs) { list.open(it) } }

    fun open(player: Player) = list.open(player)
}
