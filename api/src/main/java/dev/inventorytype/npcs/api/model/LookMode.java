package dev.inventorytype.npcs.api.model;

/** Как NPC следит за игроками. */
public enum LookMode {
    /** Не следит. */
    OFF,
    /** Каждый игрок видит, что NPC смотрит именно на него. */
    PERSONAL,
    /** Все видят, что NPC смотрит на ближайшего игрока. */
    NEAREST
}
