package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.menu.kit.TextInput
import dev.inventorytype.pnNpcs.model.ClickTrigger
import dev.inventorytype.pnNpcs.model.NpcAction
import dev.inventorytype.pnNpcs.model.NpcActionType
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/**
 * Действия по клику. Каждое действие настраивается кликами по нему: какой клик (левый, правый, с Shift или без),
 * нужное право, мир и задержка. Новое действие добавляется в три шага: тип, клик, значение.
 */
class NpcActionsMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val input: TextInput,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.actions.title", "name" to npc.name)).rows(6))
        if (npc.actions.isEmpty()) builder.slot(22, kit.item(Material.PAPER, "gui.actions.empty"))
        val none = kit.texts.raw("gui.values.none")
        npc.actions.take(kit.listSlots.size).forEachIndexed { index, action ->
            val entry = kit.item(
                material(action.type), "gui.actions.entry",
                "type" to kit.texts.raw("gui.actions.kind.${action.type.name}.name"),
                "index" to (index + 1).toString(), "value" to action.value,
                "trigger" to kit.texts.raw("gui.actions.trigger.${action.trigger.name}"),
                "permission" to (action.permission ?: none),
                "delay" to if (action.delayTicks > 0) "${action.delayTicks} тиков" else none,
                "world" to (action.world ?: kit.texts.raw("gui.values.everyone")),
            )
            builder.button(kit.listSlots[index], entry) { click -> handle(player, npcId, index, click) }
        }
        builder.button(49, kit.item(Material.EMERALD, "gui.actions.add")) { chooseKind(player, npcId) }
        builder.button(45, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    // ЛКМ клик, ПКМ выше, Shift+ПКМ удалить, Shift+ЛКМ задержка, колёсико право, Q мир.
    private fun handle(player: Player, npcId: UUID, index: Int, click: MenuClick) {
        val npc = npcs.get(npcId) ?: return
        if (index !in npc.actions.indices) return
        val list = npc.actions.toMutableList()
        val action = list[index]
        when {
            click.click.isShiftClick && click.click.isRightClick -> {
                list.removeAt(index)
                kit.texts.send(player, "action-removed", "index" to (index + 1).toString())
            }
            click.click.isShiftClick -> list[index] = action.copy(delayTicks = DELAYS[(DELAYS.indexOf(action.delayTicks) + 1) % DELAYS.size])
            click.click == ClickType.MIDDLE -> return askPermission(player, npcId, index)
            kit.isDrop(click) -> list[index] = action.copy(world = if (action.world == null) player.world.name else null)
            click.click.isRightClick -> if (index > 0) list.add(index - 1, list.removeAt(index))
            else -> list[index] = action.copy(trigger = action.trigger.next())
        }
        npcs.replace(npc.copy(actions = list))
        open(player, npcId)
    }

    private fun askPermission(player: Player, npcId: UUID, index: Int) {
        val current = npcs.get(npcId)?.actions?.getOrNull(index)?.permission ?: ""
        input.ask(player, "gui.actions.permission-title", current, onCancel = { open(player, npcId) }) { text ->
            val value = if (text.equals("off", true) || text == "-") null else text
            npcs.get(npcId)?.let { npc ->
                if (index in npc.actions.indices) {
                    npcs.replace(npc.copy(actions = npc.actions.mapIndexed { i, a -> if (i == index) a.copy(permission = value) else a }))
                }
            }
            open(player, npcId)
        }
    }

    private fun chooseKind(player: Player, npcId: UUID) {
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.actions.kind-title")).rows(3))
        NpcActionType.values().forEachIndexed { index, type ->
            builder.button(10 + index, kit.item(material(type), "gui.actions.kind.${type.name}")) { chooseClick(player, npcId, type) }
        }
        builder.button(22, kit.back()) { open(player, npcId) }
        kit.open(player, builder.build())
    }

    // Второй шаг: на какой клик действие сработает.
    private fun chooseClick(player: Player, npcId: UUID, type: NpcActionType) {
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.actions.click-title")).rows(3))
        val icons = mapOf(
            ClickTrigger.ANY to Material.NETHER_STAR, ClickTrigger.LEFT to Material.IRON_SWORD, ClickTrigger.RIGHT to Material.STICK,
            ClickTrigger.SHIFT_LEFT to Material.GOLDEN_SWORD, ClickTrigger.SHIFT_RIGHT to Material.BLAZE_ROD,
        )
        ClickTrigger.values().forEachIndexed { index, trigger ->
            builder.button(11 + index, kit.item(icons.getValue(trigger), "gui.actions.click.${trigger.name}")) {
                input.ask(player, "gui.actions.value-title", "", onCancel = { open(player, npcId) }) { value ->
                    add(player, npcId, NpcAction(type, value, trigger))
                }
            }
        }
        builder.button(22, kit.back()) { chooseKind(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun add(player: Player, npcId: UUID, action: NpcAction) {
        val npc = npcs.get(npcId) ?: return
        npcs.replace(npc.copy(actions = npc.actions + action))
        kit.texts.send(player, "action-added", "action" to action.type.name, "npc" to npc.name)
        open(player, npcId)
    }

    private fun material(type: NpcActionType): Material = when (type) {
        NpcActionType.MESSAGE -> Material.PAPER
        NpcActionType.TITLE -> Material.OAK_SIGN
        NpcActionType.ACTIONBAR -> Material.NAME_TAG
        NpcActionType.SOUND -> Material.NOTE_BLOCK
        NpcActionType.PLAYER_COMMAND -> Material.COMMAND_BLOCK
        NpcActionType.CONSOLE_COMMAND -> Material.REDSTONE_BLOCK
        NpcActionType.SERVER -> Material.ENDER_PEARL
    }

    private companion object {
        val DELAYS = listOf(0, 10, 20, 40, 100, 200)
    }
}
