package dev.inventorytype.pnNpcs.packet

import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import dev.inventorytype.pnNpcs.model.NpcFlag
import dev.inventorytype.pnNpcs.model.NpcModel

/** Где рисовать строки голограммы: высота головы NPC и шаг между строками. */
object NpcHologramLayout {

    private const val GAP = 0.25
    private const val LINE = 0.26
    // Невидимая стойка с флагом marker рисует имя на полблока выше своей точки.
    private const val NAME_RISE = 0.5

    /** Примерная высота NPC от ног до макушки. Точнее подгоняется смещением `offset` у голограммы. */
    fun top(npc: NpcModel): Double = when (npc.type) {
        EntityTypes.PLAYER -> if (npc.has(NpcFlag.SNEAKING)) 1.5 else 1.8
        EntityTypes.ARMOR_STAND -> if (npc.has(NpcFlag.SMALL)) 0.99 else 1.98
        EntityTypes.VILLAGER, EntityTypes.WANDERING_TRADER, EntityTypes.WITCH, EntityTypes.PILLAGER, EntityTypes.VINDICATOR, EntityTypes.EVOKER -> 1.95
        EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.STRAY, EntityTypes.PIGLIN, EntityTypes.ZOMBIFIED_PIGLIN -> 1.95
        EntityTypes.CREEPER -> 1.7
        EntityTypes.ENDERMAN -> 2.9
        EntityTypes.IRON_GOLEM -> 2.7
        EntityTypes.COW, EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.HORSE -> 1.4
        EntityTypes.CHICKEN, EntityTypes.CAT, EntityTypes.WOLF, EntityTypes.FOX, EntityTypes.RABBIT, EntityTypes.PARROT -> 0.7
        else -> 1.9
    }

    /** Высоты стоек от ног NPC: первая строка сверху, остальные ниже. */
    fun heights(top: Double, count: Int, offset: Double): List<Double> =
        List(count) { index -> top + GAP + offset - NAME_RISE + (count - 1 - index) * LINE }
}
