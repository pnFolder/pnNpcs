package dev.inventorytype.pnNpcs.model

import org.bukkit.entity.Player
import java.util.UUID

/** Дальность видимости для игроков с определённым правом: первое подходящее правило побеждает. */
data class DistanceRule(val permission: String, val distance: Double)

/** Кто и с какого расстояния видит NPC. Пустое значение значит «как в settings.yml». */
data class NpcVisibility(
    val distance: Double? = null,
    val permission: String? = null,
    val hidePermission: String? = null,
    val onlyFor: Set<UUID> = emptySet(),
    val hiddenFrom: Set<UUID> = emptySet(),
    val distanceRules: List<DistanceRule> = emptyList(),
) {

    /** Можно ли игроку видеть NPC вообще, без учёта расстояния. */
    fun allows(player: Player): Boolean {
        if (onlyFor.isNotEmpty() && player.uniqueId !in onlyFor) return false
        if (player.uniqueId in hiddenFrom) return false
        if (permission != null && !player.hasPermission(permission)) return false
        if (hidePermission != null && player.hasPermission(hidePermission)) return false
        return true
    }

    fun distanceFor(player: Player, default: Double): Double =
        distanceRules.firstOrNull { player.hasPermission(it.permission) }?.distance ?: distance ?: default
}
