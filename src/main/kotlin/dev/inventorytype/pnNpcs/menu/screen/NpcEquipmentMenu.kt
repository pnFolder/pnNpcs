package dev.inventorytype.pnNpcs.menu.screen

import dev.inventorytype.pnNpcs.menu.NpcMenus
import dev.inventorytype.pnNpcs.menu.kit.MenuKit
import dev.inventorytype.pnNpcs.model.NpcSlot
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.pnfolder.pnlibrary.bukkit.inventory.MenuClick
import org.pnfolder.pnlibrary.bukkit.inventory.Menus
import java.util.UUID

/** Экипировка NPC: предмет с курсора или из руки кладётся в слот, ПКМ очищает. */
class NpcEquipmentMenu(
    private val kit: MenuKit,
    private val npcs: Npcs,
    private val screens: () -> NpcMenus,
) {

    fun open(player: Player, npcId: UUID) {
        val npc = npcs.get(npcId) ?: return screens().list.open(player)
        val builder = kit.frame(Menus.chest(kit.texts.text("gui.equipment.title", "name" to npc.name)).rows(5))
        NpcSlot.values().forEach { slot ->
            val current = npc.equipment[slot]
            val label = current?.type?.name?.lowercase() ?: kit.texts.raw("gui.values.empty")
            builder.button(SLOTS.getValue(slot), icon(slot, current, label)) { click -> handle(player, npcId, slot, click) }
        }
        builder.button(36, kit.back()) { screens().edit.open(player, npcId) }
        kit.open(player, builder.build())
    }

    private fun icon(slot: NpcSlot, current: ItemStack?, label: String): ItemStack {
        val base = kit.item(kit.material(slot.icon), "gui.equipment.${slot.name}", "item" to label)
        if (current == null) return base
        val shown = current.clone()
        val meta = shown.itemMeta ?: return base
        meta.setDisplayName(base.itemMeta?.displayName)
        meta.lore = base.itemMeta?.lore
        shown.itemMeta = meta
        return shown
    }

    private fun handle(player: Player, npcId: UUID, slot: NpcSlot, click: MenuClick) {
        val npc = npcs.get(npcId) ?: return
        if (kit.isRight(click)) {
            npcs.replace(npc.copy(equipment = npc.equipment - slot))
            kit.texts.send(player, "equip-cleared", "npc" to npc.name, "slot" to slot.name.lowercase())
            return open(player, npcId)
        }
        val source = listOf(click.cursor, player.inventory.itemInMainHand).firstOrNull { it != null && it.type != Material.AIR }
            ?: return kit.texts.send(player, "equip-empty-hand")
        val item = source.clone().also { it.amount = 1 }
        npcs.replace(npc.copy(equipment = npc.equipment + (slot to item)))
        kit.texts.send(player, "equip-set", "npc" to npc.name, "slot" to slot.name.lowercase(), "item" to item.type.name.lowercase())
        open(player, npcId)
    }

    private companion object {
        val SLOTS = mapOf(
            NpcSlot.HEAD to 13, NpcSlot.MAIN_HAND to 20, NpcSlot.CHEST to 22,
            NpcSlot.OFF_HAND to 24, NpcSlot.LEGS to 31, NpcSlot.FEET to 40,
        )
    }
}
