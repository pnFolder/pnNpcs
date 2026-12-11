package dev.inventorytype.pnNpcs.model

import com.github.retrooper.packetevents.protocol.entity.type.EntityType
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes

/** Типы сущностей, которые можно сделать NPC: только живые существа. Имя типа хранится строкой. */
object NpcTypes {

    fun isSupported(type: EntityType): Boolean = EntityTypes.isTypeInstanceOf(type, EntityTypes.LIVINGENTITY)

    fun nameOf(type: EntityType): String = type.name.toString().substringAfter(':')

    fun byName(name: String): EntityType? {
        val full = if (name.contains(':')) name else "minecraft:$name"
        val type = EntityTypes.getByName(full.lowercase()) ?: return null
        return if (isSupported(type)) type else null
    }

    fun names(): List<String> = EntityTypes.values().filter(::isSupported).map(::nameOf).sorted()
}
