package dev.inventorytype.pnNpcs.model

/** Включаемые свойства NPC. Всё, что клиент показывает через метаданные сущности. */
enum class NpcFlag(val default: Boolean, val icon: String) {
    VISIBLE(true, "ENDER_EYE"),
    GRAVITY(false, "ANVIL"),
    GLOWING(false, "GLOWSTONE_DUST"),
    INVISIBLE(false, "GLASS"),
    SNEAKING(false, "LEATHER_BOOTS"),
    ON_FIRE(false, "BLAZE_POWDER"),
    SILENT(true, "NOTE_BLOCK"),
    NAME_VISIBLE(true, "NAME_TAG"),
    SKIN_LAYERS(true, "LEATHER_CHESTPLATE"),
    ARMS(false, "STICK"),
    SMALL(false, "RABBIT_FOOT"),
    NO_BASE(false, "SMOOTH_STONE_SLAB");

    companion object {
        val DEFAULTS: Set<NpcFlag> = values().filter { it.default }.toSet()

        fun byName(name: String): NpcFlag? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}
