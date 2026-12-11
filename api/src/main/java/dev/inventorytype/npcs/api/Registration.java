package dev.inventorytype.npcs.api;

/** Подписка, которую можно отменить. */
public interface Registration {

    /** Снимает подписку. Повторный вызов ничего не делает. */
    void unregister();
}
