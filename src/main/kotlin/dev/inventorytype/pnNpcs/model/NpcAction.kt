package dev.inventorytype.pnNpcs.model

/** Что делает NPC при клике. Значение зависит от типа, `{player}` заменяется на ник кликнувшего. */
enum class NpcActionType {
    MESSAGE, TITLE, ACTIONBAR, SOUND, PLAYER_COMMAND, CONSOLE_COMMAND, SERVER;

    companion object {
        fun byName(name: String): NpcActionType? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

/** На какой клик срабатывает действие. */
enum class ClickTrigger {
    ANY, LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT;

    fun matches(right: Boolean, sneaking: Boolean): Boolean = when (this) {
        ANY -> true
        LEFT -> !right && !sneaking
        RIGHT -> right && !sneaking
        SHIFT_LEFT -> !right && sneaking
        SHIFT_RIGHT -> right && sneaking
    }

    fun next(): ClickTrigger = values()[(ordinal + 1) % values().size]

    companion object {
        fun byName(name: String?): ClickTrigger = values().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ANY
    }
}

/**
 * Одно действие NPC. Кроме типа, значения и клика у него есть условия:
 * право игрока, мир, в котором он должен быть, и задержка перед выполнением в тиках.
 */
data class NpcAction(
    val type: NpcActionType,
    val value: String,
    val trigger: ClickTrigger = ClickTrigger.ANY,
    val permission: String? = null,
    val delayTicks: Int = 0,
    val world: String? = null,
)
