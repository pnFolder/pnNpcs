package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcTiles
import dev.inventorytype.pnNpcs.model.LookMode
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Слежение: режим, дальность, право и список игроков, за которыми NPC смотрит. */
class NpcLookMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val tiles: NpcTiles,
    private val settings: NpcSettings,
    private val summaries: NpcSummaries,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val look = npc.look
        val none = kit.texts.raw("gui.values.none")
        val values = arrayOf(
            "name" to npc.name,
            "mode" to summaries.modeName(look.mode),
            "range" to (look.range?.let { "%.0f блоков".format(it) } ?: kit.texts.raw("gui.values.default")),
            "permission" to (look.permission ?: none),
            "only-for" to if (look.onlyFor.isEmpty()) kit.texts.raw("gui.values.everyone") else "${look.onlyFor.size}",
        )
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.look.title", "name" to npc.name)).rows(5))
        val reopen = { open(player, npcId) }
        builder.button(10, kit.item(Material.PLAYER_HEAD, "gui.look.mode", *values)) { click ->
            val all = LookMode.values()
            val shift = if (kit.isRight(click)) all.size - 1 else 1
            tiles.change(npcId) { it.copy(look = it.look.copy(mode = all[(look.mode.ordinal + shift) % all.size])) }
            reopen()
        }
        tiles.number(builder, 11, Material.COMPASS, "gui.look.range", values, npcId, look.range ?: settings.lookRange, RANGE_STEP, 4.0, reopen,
            { it.copy(look = it.look.copy(range = null)) }) { n, value -> n.copy(look = n.look.copy(range = value.coerceIn(1.0, 64.0))) }
        tiles.text(builder, 12, Material.OAK_SIGN, "gui.look.permission", "gui.look.permission-title", values, player, npcId,
            look.permission, reopen) { n, value -> n.copy(look = n.look.copy(permission = value)) }
        tiles.playerList(builder, 13, Material.PLAYER_HEAD, "gui.look.only-me", values, player, npcId, look.onlyFor, reopen) { n, set ->
            n.copy(look = n.look.copy(onlyFor = set))
        }
        builder.button(36, kit.back()) { screens().behavior.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private companion object {
        const val RANGE_STEP = 1.0
    }
}
