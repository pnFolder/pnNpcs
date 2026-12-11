package dev.inventorytype.pnNpcs.model

import org.bukkit.entity.Player
import java.util.UUID

/** Как NPC следит за игроками. */
enum class LookMode {
    /** Не следит. */
    OFF,

    /** Каждый игрок видит, что NPC смотрит именно на него. */
    PERSONAL,

    /** Все видят, что NPC смотрит на ближайшего игрока. */
    NEAREST;

    companion object {
        fun byName(name: String): LookMode? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

/** Настройки слежения. Игроки вне `permission` и `onlyFor` NPC не интересны. */
data class NpcLook(
    val mode: LookMode = LookMode.OFF,
    val range: Double? = null,
    val permission: String? = null,
    val onlyFor: Set<UUID> = emptySet(),
) {

    fun allows(player: Player): Boolean {
        if (permission != null && !player.hasPermission(permission)) return false
        return onlyFor.isEmpty() || player.uniqueId in onlyFor
    }
}
