package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.config.NpcSettings
import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcTiles
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Поведение NPC: пауза между кликами, право на клик, имя над головой. Отсюда же переходы к видимости и слежению. */
class NpcBehaviorMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val tiles: NpcTiles,
    private val settings: NpcSettings,
    private val summaries: NpcSummaries,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val default = kit.texts.raw("gui.values.default")
        val none = kit.texts.raw("gui.values.none")
        val v = arrayOf(
            "name" to npc.name,
            "cooldown" to (npc.cooldownMillis?.let { "$it мс" } ?: default),
            "permission" to (npc.permission ?: none),
            "display-name" to (npc.displayName ?: none),
            "visibility" to summaries.visibility(npc),
            "look" to summaries.look(npc),
        )
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.behavior.title", "name" to npc.name)).rows(5))
        val reopen = { open(player, npcId) }
        tiles.number(builder, 10, Material.CLOCK, "gui.behavior.cooldown", v, npcId,
            (npc.cooldownMillis ?: settings.clickCooldownMillis).toDouble(), COOLDOWN_STEP, 10.0, reopen,
            { it.copy(cooldownMillis = null) }) { n, value -> n.copy(cooldownMillis = value.toLong().coerceIn(0, 5000)) }
        tiles.text(builder, 11, Material.OAK_SIGN, "gui.behavior.permission", "gui.behavior.permission-title", v, player, npcId,
            npc.permission, reopen) { n, value -> n.copy(permission = value) }
        tiles.text(builder, 12, Material.NAME_TAG, "gui.behavior.display-name", "gui.behavior.display-name-title", v, player, npcId,
            npc.displayName, reopen) { n, value -> n.copy(displayName = value) }
        builder.button(14, kit.item(Material.ENDER_EYE, "gui.behavior.visibility", *v)) { screens().visibility.open(player, npcId) }
        builder.button(15, kit.item(Material.PLAYER_HEAD, "gui.behavior.look", *v)) { screens().look.open(player, npcId) }
        builder.button(36, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private companion object {
        const val COOLDOWN_STEP = 50.0
    }
}
