package dev.inventorytype.pnNpcs.model

/**
 * Голограмма над NPC: несколько строк текста с цветами (`&a`, `&#RRGGBB`). В тексте работает `{player}`,
 * он заменяется на ник того, кто смотрит. `offset` поднимает или опускает весь текст относительно головы.
 */
data class NpcHologram(val lines: List<String> = emptyList(), val offset: Double = 0.0) {

    val isEmpty: Boolean get() = lines.isEmpty()

    companion object {
        const val MAX_LINES = 20
        const val MAX_OFFSET = 5.0
    }
}
