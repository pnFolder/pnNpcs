package dev.inventorytype.npcs.api.click;

/** Какой клик сделал игрок: кнопка мыши и зажат ли Shift. */
public enum ClickType {
    LEFT(false, false),
    RIGHT(true, false),
    SHIFT_LEFT(false, true),
    SHIFT_RIGHT(true, true);

    private final boolean right;
    private final boolean shift;

    ClickType(boolean right, boolean shift) {
        this.right = right;
        this.shift = shift;
    }

    /** Правая кнопка мыши. */
    public boolean isRight() {
        return right;
    }

    /** Левая кнопка мыши (удар). */
    public boolean isLeft() {
        return !right;
    }

    /** Зажат ли Shift. */
    public boolean isShift() {
        return shift;
    }

    public static ClickType of(boolean right, boolean shift) {
        if (right) {
            return shift ? SHIFT_RIGHT : RIGHT;
        }
        return shift ? SHIFT_LEFT : LEFT;
    }
}
