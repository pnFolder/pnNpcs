package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.model.NpcHologram
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID
import kotlin.math.round

/**
 * Голограмма над NPC. Каждая строка настраивается кликами: ЛКМ изменить текст, ПКМ поднять выше,
 * Shift+ЛКМ вставить пустую строку после неё, Shift+ПКМ удалить. Текст вводится в чат, цвета: `&a`, `&#RRGGBB`.
 */
class NpcHologramMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val input: TextInput,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val hologram = npc.hologram
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.hologram.title", "name" to npc.name)).rows(6))
        if (hologram.isEmpty) builder.slot(22, kit.item(Material.PAPER, "gui.hologram.empty"))
        hologram.lines.take(kit.listSlots.size).forEachIndexed { index, line ->
            val shown = line.ifEmpty { kit.texts.raw("gui.hologram.blank") }
            builder.button(kit.listSlots[index], kit.item(Material.OAK_SIGN, "gui.hologram.entry", "index" to (index + 1).toString(), "text" to shown)) { click ->
                handle(player, npcId, index, click)
            }
        }
        builder.button(49, kit.item(Material.EMERALD, "gui.hologram.add", "count" to hologram.lines.size.toString(), "max" to NpcHologram.MAX_LINES.toString())) {
            if (hologram.lines.size >= NpcHologram.MAX_LINES) {
                kit.texts.send(player, "hologram-limit", "max" to NpcHologram.MAX_LINES.toString())
                return@button open(player, npcId)
            }
            input.ask(player, "gui.hologram.add-title", "", onCancel = { open(player, npcId) }) { text ->
                change(npcId) { it.copy(lines = it.lines + clean(text)) }
                open(player, npcId)
            }
        }
        builder.button(47, kit.item(Material.PISTON, "gui.hologram.offset", "offset" to "%.2f".format(hologram.offset))) { click ->
            val step = if (click.click.isShiftClick) 0.5 else 0.1
            val value = when {
                kit.isDrop(click) -> 0.0
                kit.isRight(click) -> hologram.offset - step
                else -> hologram.offset + step
            }
            change(npcId) { it.copy(offset = (round(value * 100) / 100).coerceIn(-NpcHologram.MAX_OFFSET, NpcHologram.MAX_OFFSET)) }
            open(player, npcId)
        }
        builder.button(52, kit.item(Material.BARRIER, "gui.hologram.clear")) {
            change(npcId) { it.copy(lines = emptyList()) }
            open(player, npcId)
        }
        builder.button(45, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun handle(player: Player, npcId: UUID, index: Int, click: MenuClick) {
        val lines = npcs.get(npcId)?.hologram?.lines?.toMutableList() ?: return
        if (index !in lines.indices) return
        when {
            click.click.isShiftClick && kit.isRight(click) -> lines.removeAt(index)
            click.click.isShiftClick -> if (lines.size < NpcHologram.MAX_LINES) lines.add(index + 1, "")
            kit.isRight(click) -> if (index > 0) lines.add(index - 1, lines.removeAt(index))
            else -> return input.ask(player, "gui.hologram.edit-title", lines[index], onCancel = { open(player, npcId) }) { text ->
                change(npcId) { holo -> holo.copy(lines = holo.lines.mapIndexed { i, old -> if (i == index) clean(text) else old }) }
                open(player, npcId)
            }
        }
        change(npcId) { it.copy(lines = lines) }
        open(player, npcId)
    }

    // `_` значит пустая строка.
    private fun clean(text: String) = if (text == "_") "" else text

    private fun change(npcId: UUID, edit: (NpcHologram) -> NpcHologram) {
        npcs.get(npcId)?.let { npcs.replace(it.copy(hologram = edit(it.hologram))) }
    }
}
