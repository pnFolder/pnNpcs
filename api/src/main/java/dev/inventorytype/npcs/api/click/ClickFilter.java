package dev.inventorytype.npcs.api.click;

/** На какие клики срабатывает обработчик. */
public enum ClickFilter {
    /** Любой клик. */
    ANY,
    /** Левая кнопка, с Shift или без. */
    LEFT,
    /** Правая кнопка, с Shift или без. */
    RIGHT,
    /** Только левая без Shift. */
    PLAIN_LEFT,
    /** Только правая без Shift. */
    PLAIN_RIGHT,
    /** Левая с Shift. */
    SHIFT_LEFT,
    /** Правая с Shift. */
    SHIFT_RIGHT,
    /** Любая кнопка с Shift. */
    SHIFT,
    /** Любая кнопка без Shift. */
    NO_SHIFT;

    /** Подходит ли фильтр под этот клик. */
    public boolean matches(ClickType click) {
        switch (this) {
            case LEFT:
                return click.isLeft();
            case RIGHT:
                return click.isRight();
            case PLAIN_LEFT:
                return click == ClickType.LEFT;
            case PLAIN_RIGHT:
                return click == ClickType.RIGHT;
            case SHIFT_LEFT:
                return click == ClickType.SHIFT_LEFT;
            case SHIFT_RIGHT:
                return click == ClickType.SHIFT_RIGHT;
            case SHIFT:
                return click.isShift();
            case NO_SHIFT:
                return !click.isShift();
            default:
                return true;
        }
    }
}
