package dev.inventorytype.pnNpcs.model

/** Слоты экипировки NPC. */
enum class NpcSlot(val icon: String) {
    HEAD("LEATHER_HELMET"),
    CHEST("LEATHER_CHESTPLATE"),
    LEGS("LEATHER_LEGGINGS"),
    FEET("LEATHER_BOOTS"),
    MAIN_HAND("IRON_SWORD"),
    OFF_HAND("SHIELD");

    companion object {
        fun byName(name: String): NpcSlot? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}
