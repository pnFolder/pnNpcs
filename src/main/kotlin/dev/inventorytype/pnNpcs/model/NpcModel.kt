package dev.inventorytype.pnNpcs.model

import com.github.retrooper.packetevents.protocol.entity.type.EntityType
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import org.bukkit.inventory.ItemStack
import java.util.UUID

/** Описание одного NPC. Неизменяемое: правки делаются через `copy` и `Npcs.replace`. */
data class NpcModel(
    val npcId: UUID = UUID.randomUUID(),
    val name: String,
    val description: List<String> = emptyList(),
    val type: EntityType = EntityTypes.VILLAGER,
    val world: String,
    val x: Double,
    val y: Double,
    val z: Double,
    val yaw: Float,
    val pitch: Float,
    val skin: NpcSkin? = null,
    val flags: Set<NpcFlag> = NpcFlag.DEFAULTS,
    val displayName: String? = null,
    val permission: String? = null,
    val cooldownMillis: Long? = null,
    val visibility: NpcVisibility = NpcVisibility(),
    val look: NpcLook = NpcLook(),
    val style: NpcStyle = NpcStyle(),
    val shop: NpcShop = NpcShop(),
    /** Плагин, создавший NPC через API, или null. */
    val owner: String? = null,
    /** Сохраняется ли NPC в файл. Созданные через API по умолчанию нет. */
    val persistent: Boolean = true,
    val equipment: Map<NpcSlot, ItemStack> = emptyMap(),
    val actions: List<NpcAction> = emptyList(),
    val hologram: NpcHologram = NpcHologram(),
) {

    fun has(flag: NpcFlag): Boolean = flag in flags

    fun with(flag: NpcFlag, enabled: Boolean): NpcModel = copy(flags = if (enabled) flags + flag else flags - flag)

    fun toggled(flag: NpcFlag): NpcModel = with(flag, !has(flag))
}
