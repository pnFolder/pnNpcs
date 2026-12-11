package dev.inventorytype.pnNpcs.npc

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Игроки в режиме правки: клик по NPC открывает его настройки вместо действий. */
class EditMode {

    private val editors: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    fun isEditing(playerId: UUID): Boolean = playerId in editors

    /** Переключает режим и возвращает, включён ли он теперь. */
    fun toggle(playerId: UUID): Boolean = if (editors.remove(playerId)) false else editors.add(playerId)

    fun forget(playerId: UUID) {
        editors.remove(playerId)
    }
}
