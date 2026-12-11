package dev.inventorytype.pnNpcs.menu.kit

import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.npc.Npcs
import org.bukkit.Material
import org.bukkit.entity.Player
import org.pnfolder.pnlibrary.bukkit.inventory.MenuBuilder
import java.util.UUID

/** Готовые плитки меню: число с шагом по кликам и текст через наковальню. Правят NPC и обновляют экран. */
class NpcTiles(private val kit: MenuKit, private val npcs: Npcs, private val input: TextInput) {

    fun change(npcId: UUID, edit: (NpcModel) -> NpcModel) {
        npcs.get(npcId)?.let { npcs.replace(edit(it)) }
    }

    /** ЛКМ плюс, ПКМ минус, Shift умножает шаг, Q сбрасывает значение. */
    fun number(
        builder: MenuBuilder, slot: Int, icon: Material, path: String, values: Array<Pair<String, String>>,
        npcId: UUID, current: Double, step: Double, shiftFactor: Double, reopen: () -> Unit,
        reset: (NpcModel) -> NpcModel, apply: (NpcModel, Double) -> NpcModel,
    ) {
        val shown = values + ("step" to "%.0f".format(step))
        builder.button(slot, kit.item(icon, path, *shown)) { click ->
            if (kit.isDrop(click)) change(npcId, reset) else change(npcId) { apply(it, current + kit.delta(click, step, shiftFactor)) }
            reopen()
        }
    }

    /** ЛКМ задаёт значение в наковальне, ПКМ снимает. */
    fun text(
        builder: MenuBuilder, slot: Int, icon: Material, path: String, titlePath: String,
        values: Array<Pair<String, String>>, player: Player, npcId: UUID, current: String?,
        reopen: () -> Unit, apply: (NpcModel, String?) -> NpcModel,
    ) {
        builder.button(slot, kit.item(icon, path, *values)) { click ->
            if (kit.isRight(click)) {
                change(npcId) { apply(it, null) }
                reopen()
            } else {
                input.ask(player, titlePath, current ?: "") { value ->
                    change(npcId) { apply(it, value) }
                    reopen()
                }
            }
        }
    }

    /** Добавляет игрока в список или убирает. Shift+ПКМ очищает список. */
    fun playerList(
        builder: MenuBuilder, slot: Int, icon: Material, path: String, values: Array<Pair<String, String>>,
        player: Player, npcId: UUID, current: Set<UUID>, reopen: () -> Unit, apply: (NpcModel, Set<UUID>) -> NpcModel,
    ) {
        builder.button(slot, kit.item(icon, path, *values)) { click ->
            val next = when {
                click.click.isShiftClick && click.click.isRightClick -> emptySet()
                player.uniqueId in current -> current - player.uniqueId
                else -> current + player.uniqueId
            }
            change(npcId) { apply(it, next) }
            reopen()
        }
    }
}
