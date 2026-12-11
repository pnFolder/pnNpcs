package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcTiles
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.model.DistanceRule
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Кто и с какого расстояния видит NPC: права, дальность по правам, личный NPC, скрытие от игроков. */
class NpcVisibilityMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val tiles: NpcTiles,
    private val input: TextInput,
    private val settings: NpcSettings,
    private val summaries: NpcSummaries,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val v = npc.visibility
        val none = kit.texts.raw("gui.values.none")
        val all = kit.texts.raw("gui.values.everyone")
        val values = arrayOf(
            "name" to npc.name,
            "distance" to (v.distance?.let { "%.0f блоков".format(it) } ?: kit.texts.raw("gui.values.default")),
            "permission" to (v.permission ?: none),
            "hide-permission" to (v.hidePermission ?: none),
            "rules" to summaries.rules(npc),
            "only-for" to if (v.onlyFor.isEmpty()) all else "${v.onlyFor.size}",
            "hidden-from" to if (v.hiddenFrom.isEmpty()) none else "${v.hiddenFrom.size}",
        )
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.visibility.title", "name" to npc.name)).rows(5))
        val reopen = { open(player, npcId) }
        tiles.number(builder, 10, Material.ENDER_EYE, "gui.visibility.distance", values, npcId,
            v.distance ?: settings.viewDistance, DISTANCE_STEP, 4.0, reopen,
            { it.copy(visibility = it.visibility.copy(distance = null)) }) { n, value ->
            n.copy(visibility = n.visibility.copy(distance = value.coerceIn(8.0, 256.0)))
        }
        tiles.text(builder, 11, Material.OAK_SIGN, "gui.visibility.permission", "gui.visibility.permission-title", values,
            player, npcId, v.permission, reopen) { n, value -> n.copy(visibility = n.visibility.copy(permission = value)) }
        tiles.text(builder, 12, Material.BARRIER, "gui.visibility.hide-permission", "gui.visibility.hide-permission-title", values,
            player, npcId, v.hidePermission, reopen) { n, value -> n.copy(visibility = n.visibility.copy(hidePermission = value)) }
        builder.button(13, kit.item(Material.WRITABLE_BOOK, "gui.visibility.rules", *values)) { click -> rules(player, npcId, click.click.isRightClick, click.click.isShiftClick) }
        tiles.playerList(builder, 14, Material.PLAYER_HEAD, "gui.visibility.only-me", values, player, npcId, v.onlyFor, reopen) { n, set ->
            n.copy(visibility = n.visibility.copy(onlyFor = set))
        }
        tiles.playerList(builder, 15, Material.GRAY_DYE, "gui.visibility.hide-me", values, player, npcId, v.hiddenFrom, reopen) { n, set ->
            n.copy(visibility = n.visibility.copy(hiddenFrom = set))
        }
        builder.button(36, kit.back()) { screens().behavior.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun rules(player: Player, npcId: UUID, right: Boolean, shift: Boolean) {
        val npc = npcs.get(npcId) ?: return
        val current = npc.visibility.distanceRules
        when {
            right && shift -> change(npcId, emptyList())
            right -> change(npcId, current.dropLast(1))
            else -> input.ask(player, "gui.visibility.rule-title", "") { text ->
                val rule = parse(text)
                if (rule == null) kit.texts.send(player, "rule-invalid")
                else change(npcId, current.filter { it.permission != rule.permission } + rule)
                open(player, npcId)
            }
        }
        if (right) open(player, npcId)
    }

    private fun change(npcId: UUID, rules: List<DistanceRule>) =
        tiles.change(npcId) { it.copy(visibility = it.visibility.copy(distanceRules = rules)) }

    private fun parse(text: String): DistanceRule? {
        val parts = text.split(':')
        val distance = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return null
        return DistanceRule(parts[0].trim().ifEmpty { return null }, distance.coerceIn(8.0, 256.0))
    }

    private companion object {
        const val DISTANCE_STEP = 4.0
    }
}
