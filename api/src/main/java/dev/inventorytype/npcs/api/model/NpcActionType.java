package dev.inventorytype.npcs.api.model;

/** Встроенные действия по клику. Сохраняются вместе с NPC, в отличие от обработчиков в коде. */
public enum NpcActionType {
    /** Сообщение игроку. */
    MESSAGE,
    /** Заголовок на экране. */
    TITLE,
    /** Сообщение над панелью предметов. */
    ACTIONBAR,
    /** Звук. */
    SOUND,
    /** Команда от имени игрока. */
    PLAYER_COMMAND,
    /** Команда от консоли. */
    CONSOLE_COMMAND
}
