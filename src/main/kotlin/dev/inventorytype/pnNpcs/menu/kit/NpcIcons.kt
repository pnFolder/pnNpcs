package dev.inventorytype.pnNpcs.menu.kit

import com.github.retrooper.packetevents.protocol.entity.type.EntityType
import dev.inventorytype.pnNpcs.model.NpcTypes
import org.bukkit.Material

/** Иконка типа: яйцо призыва, если оно есть в этой версии, иначе бирка. Имя ищется строкой, чтобы работать на всех версиях. */
object NpcIcons {

    fun of(type: EntityType): Material =
        Material.matchMaterial(NpcTypes.nameOf(type).uppercase() + "_SPAWN_EGG") ?: Material.NAME_TAG
}
