package dev.inventorytype.pnNpcs.packet

import com.github.retrooper.packetevents.protocol.entity.data.EntityData
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes
import com.github.retrooper.packetevents.protocol.entity.pose.EntityPose
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import com.github.retrooper.packetevents.protocol.player.ClientVersion
import com.github.retrooper.packetevents.util.Vector3f
import dev.inventorytype.pnNpcs.model.Angle
import dev.inventorytype.pnNpcs.model.Limb
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcPose
import dev.inventorytype.pnNpcs.model.NpcModel
import dev.inventorytype.pnNpcs.text.Colors
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import java.util.Optional

/** Метаданные сущности NPC: флаги, имя над головой, гравитация, слои скина. Номера полей общие для 1.16 и новее. */
object NpcMetadata {

    private const val ON_FIRE = 0x01
    private const val SNEAKING = 0x02
    private const val INVISIBLE = 0x20
    private const val GLOWING = 0x40
    private const val ALL_SKIN_LAYERS: Byte = 0x7F
    private const val MARKER = 0x10

    fun build(npc: NpcModel, version: ClientVersion): List<EntityData<*>> {
        val data = mutableListOf<EntityData<*>>()
        data.add(EntityData(0, EntityDataTypes.BYTE, bits(npc).toByte()))
        val displayName = npc.displayName
        if (displayName != null && npc.type != EntityTypes.PLAYER) {
            data.add(EntityData(2, EntityDataTypes.OPTIONAL_ADV_COMPONENT, Optional.of(LegacyComponentSerializer.legacySection().deserialize(Colors.color(displayName)))))
            data.add(EntityData(3, EntityDataTypes.BOOLEAN, npc.has(NpcFlag.NAME_VISIBLE)))
        }
        data.add(EntityData(4, EntityDataTypes.BOOLEAN, npc.has(NpcFlag.SILENT)))
        data.add(EntityData(5, EntityDataTypes.BOOLEAN, !npc.has(NpcFlag.GRAVITY)))
        val pose = poseOf(npc)
        if (pose != null) data.add(EntityData(6, EntityDataTypes.ENTITY_POSE, pose))
        if (npc.type == EntityTypes.ARMOR_STAND) addArmorStand(data, npc, version)
        if (npc.type == EntityTypes.PLAYER && npc.has(NpcFlag.SKIN_LAYERS)) {
            data.add(EntityData(skinLayersIndex(version), EntityDataTypes.BYTE, ALL_SKIN_LAYERS))
        }
        return data
    }

    /** Метаданные одной строки голограммы: невидимая стойка-маркер с именем. */
    fun hologramLine(text: String, version: ClientVersion): List<EntityData<*>> {
        val flags = if (version.isOlderThan(ClientVersion.V_1_17)) 14 else 15
        return listOf(
            EntityData(0, EntityDataTypes.BYTE, INVISIBLE.toByte()),
            EntityData(2, EntityDataTypes.OPTIONAL_ADV_COMPONENT, Optional.of(LegacyComponentSerializer.legacySection().deserialize(Colors.color(text)))),
            EntityData(3, EntityDataTypes.BOOLEAN, text.isNotBlank()),
            EntityData(5, EntityDataTypes.BOOLEAN, true),
            EntityData(flags, EntityDataTypes.BYTE, MARKER.toByte()),
        )
    }

    private fun poseOf(npc: NpcModel): EntityPose? = when (npc.style.pose) {
        NpcPose.SWIMMING -> EntityPose.SWIMMING
        NpcPose.SLEEPING -> EntityPose.SLEEPING
        NpcPose.FALL_FLYING -> EntityPose.FALL_FLYING
        NpcPose.SPIN_ATTACK -> EntityPose.SPIN_ATTACK
        NpcPose.STANDING -> if (npc.has(NpcFlag.SNEAKING)) EntityPose.CROUCHING else null
    }

    // Поля стойки для брони: в 1.17 добавилось поле замерзания, поэтому всё сдвинулось на один.
    private fun addArmorStand(data: MutableList<EntityData<*>>, npc: NpcModel, version: ClientVersion) {
        val base = if (version.isOlderThan(ClientVersion.V_1_17)) 14 else 15
        var bits = 0
        if (npc.has(NpcFlag.SMALL)) bits = bits or 0x01
        if (npc.has(NpcFlag.ARMS)) bits = bits or 0x04
        if (npc.has(NpcFlag.NO_BASE)) bits = bits or 0x08
        data.add(EntityData(base, EntityDataTypes.BYTE, bits.toByte()))
        Limb.values().forEachIndexed { index, limb ->
            val a = npc.style.limbs[limb] ?: DEFAULTS[limb] ?: Angle()
            data.add(EntityData(base + 1 + index, EntityDataTypes.ROTATION, Vector3f(a.x, a.y, a.z)))
        }
    }

    // Обычная поза стойки в игре.
    private val DEFAULTS = mapOf(Limb.LEFT_ARM to Angle(-10f, 0f, -10f), Limb.RIGHT_ARM to Angle(-15f, 0f, 10f), Limb.LEFT_LEG to Angle(-1f, 0f, -1f), Limb.RIGHT_LEG to Angle(1f, 0f, 1f))

    // В 1.17 в сущности добавилось поле замерзания, и все поля игрока сдвинулись на один.
    private fun skinLayersIndex(version: ClientVersion): Int = if (version.isOlderThan(ClientVersion.V_1_17)) 16 else 17

    private fun bits(npc: NpcModel): Int {
        var bits = 0
        if (npc.has(NpcFlag.ON_FIRE)) bits = bits or ON_FIRE
        if (npc.has(NpcFlag.SNEAKING)) bits = bits or SNEAKING
        if (npc.has(NpcFlag.INVISIBLE)) bits = bits or INVISIBLE
        if (npc.has(NpcFlag.GLOWING)) bits = bits or GLOWING
        return bits
    }
}
