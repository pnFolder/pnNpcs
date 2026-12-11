package dev.inventorytype.pnNpcs.menu.screen

import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.NpcIcons
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.model.NpcTypes
import dev.inventorytype.pnNpcs.npc.NpcPlayers
import dev.inventorytype.pnNpcs.npc.NpcSummaries
import dev.inventorytype.pnNpcs.npc.Npcs
import dev.inventorytype.pnNpcs.skin.SkinLoader
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Главная страница настроек одного NPC: отсюда открываются подменю. */
class NpcEditMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val input: TextInput,
    private val skins: SkinLoader,
    private val players: NpcPlayers,
    private val summaries: NpcSummaries,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().open(player)
        val v = values(npc)
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.edit.title", "name" to npc.name)).rows(5))
        builder.slot(4, kit.item(NpcIcons.of(npc.type), "gui.edit.info", *v))
        builder.button(10, kit.item(Material.NAME_TAG, "gui.edit.rename", *v)) {
            input.ask(player, "gui.edit.rename-title", npc.name) { rename(player, npcId, it) }
        }
        builder.button(11, kit.item(NpcIcons.of(npc.type), "gui.edit.type", *v)) { screens().types.open(player, npcId) }
        builder.button(12, kit.item(Material.PLAYER_HEAD, "gui.edit.skin", *v)) { askSkin(player, npcId) }
        builder.button(13, kit.item(Material.COMPASS, "gui.edit.position", *v)) { screens().position.open(player, npcId) }
        builder.button(14, kit.item(kit.material(NpcFlag.GLOWING.icon), "gui.edit.appearance", *v)) { screens().flags.open(player, npcId) }
        builder.button(15, kit.item(Material.IRON_CHESTPLATE, "gui.edit.equipment", *v)) { screens().equipment.open(player, npcId) }
        builder.button(16, kit.item(Material.REPEATER, "gui.edit.behavior", *v)) { screens().behavior.open(player, npcId) }
        builder.button(19, kit.item(Material.COMMAND_BLOCK, "gui.edit.actions", *v)) { screens().actions.open(player, npcId) }
        builder.button(20, kit.item(Material.ENDER_EYE, "gui.edit.visibility", *v)) { screens().visibility.open(player, npcId) }
        builder.button(21, kit.item(Material.PLAYER_HEAD, "gui.edit.look", *v)) { screens().look.open(player, npcId) }
        builder.button(22, kit.item(Material.LEATHER_CHESTPLATE, "gui.edit.style", *v)) { screens().style.open(player, npcId) }
        builder.button(25, kit.item(Material.EMERALD, "gui.edit.shop", *v)) { screens().shop.open(player, npcId) }
        builder.button(28, kit.item(Material.OAK_SIGN, "gui.edit.hologram", *v)) { screens().hologram.open(player, npcId) }
        builder.button(23, kit.item(Material.ENDER_PEARL, "gui.edit.teleport", *v)) { players.teleport(player, npc) }
        builder.button(24, kit.item(Material.WRITABLE_BOOK, "gui.edit.clone", *v)) {
            players.clone(player, npc)?.let { copy -> open(player, copy.npcId) }
        }
        builder.button(36, kit.back()) { screens().list.open(player) }
        builder.button(44, kit.item(Material.TNT, "gui.edit.delete", *v)) {
            screens().confirm.open(player, npc) { open(player, npcId) }
        }
        kit.open(player, builder.build())
    }

    private fun values(npc: NpcModel): Array<Pair<String, String>> = arrayOf(
        "name" to npc.name, "type" to NpcTypes.nameOf(npc.type), "world" to npc.world,
        "x" to "%.1f".format(npc.x), "y" to "%.1f".format(npc.y), "z" to "%.1f".format(npc.z),
        "skin" to kit.texts.raw(if (npc.skin != null) "gui.values.skin-yes" else "gui.values.none"),
        "visible" to kit.texts.raw(if (npc.has(NpcFlag.VISIBLE)) "gui.values.yes" else "gui.values.no"),
        "shop" to (npc.shop.trades.count { it.complete }.toString() + if (npc.shop.enabled) "" else " (выкл)"), "style" to (npc.style.glow?.name?.lowercase() ?: kit.texts.raw("gui.values.none")), "visibility" to summaries.visibility(npc), "look" to summaries.look(npc),
        "equipment" to npc.equipment.size.toString(), "hologram" to npc.hologram.lines.size.toString(),
        "actions" to (npc.actions.size + npc.description.size).toString(),
    )

    private fun rename(player: Player, npcId: UUID, name: String) {
        val npc = npcs.get(npcId) ?: return
        try {
            npcs.replace(npc.copy(name = name))
            kit.texts.send(player, "renamed", "npc" to name)
        } catch (failure: IllegalArgumentException) {
            kit.texts.send(player, "name-taken", "npc" to name)
        }
        open(player, npcId)
    }

    private fun askSkin(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return
        if (npc.type != EntityTypes.PLAYER) {
            return kit.texts.send(player, "skin-only-player", "type" to NpcTypes.nameOf(EntityTypes.PLAYER))
        }
        input.ask(player, "gui.edit.skin-title", "") { nick ->
            kit.texts.send(player, "skin-loading", "player" to nick)
            skins.load(nick) { skin ->
                val current = npcs.get(npcId) ?: return@load
                if (skin == null) {
                    kit.texts.send(player, "skin-failed", "player" to nick)
                } else {
                    npcs.replace(current.copy(skin = skin))
                    kit.texts.send(player, "skin-set", "player" to nick, "npc" to current.name)
                }
                open(player, npcId)
            }
        }
    }
}
