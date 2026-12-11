package dev.inventorytype.npcs.api.click;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClickTypesTest {

    @Test
    void ofCombinesButtonAndShift() {
        assertEquals(ClickType.LEFT, ClickType.of(false, false));
        assertEquals(ClickType.RIGHT, ClickType.of(true, false));
        assertEquals(ClickType.SHIFT_LEFT, ClickType.of(false, true));
        assertEquals(ClickType.SHIFT_RIGHT, ClickType.of(true, true));
    }

    @Test
    void typeFlagsAreConsistent() {
        for (ClickType type : ClickType.values()) {
            assertEquals(!type.isRight(), type.isLeft());
        }
        assertTrue(ClickType.SHIFT_RIGHT.isShift());
        assertFalse(ClickType.RIGHT.isShift());
    }

    @Test
    void anyMatchesEveryClick() {
        for (ClickType type : ClickType.values()) {
            assertTrue(ClickFilter.ANY.matches(type));
        }
    }

    @Test
    void sideFiltersIgnoreShift() {
        assertTrue(ClickFilter.LEFT.matches(ClickType.LEFT));
        assertTrue(ClickFilter.LEFT.matches(ClickType.SHIFT_LEFT));
        assertFalse(ClickFilter.LEFT.matches(ClickType.RIGHT));
        assertTrue(ClickFilter.RIGHT.matches(ClickType.SHIFT_RIGHT));
    }

    @Test
    void plainAndShiftFiltersAreExact() {
        assertTrue(ClickFilter.PLAIN_RIGHT.matches(ClickType.RIGHT));
        assertFalse(ClickFilter.PLAIN_RIGHT.matches(ClickType.SHIFT_RIGHT));
        assertTrue(ClickFilter.SHIFT_LEFT.matches(ClickType.SHIFT_LEFT));
        assertFalse(ClickFilter.SHIFT_LEFT.matches(ClickType.LEFT));
    }

    @Test
    void shiftGroupFilters() {
        assertTrue(ClickFilter.SHIFT.matches(ClickType.SHIFT_LEFT));
        assertTrue(ClickFilter.SHIFT.matches(ClickType.SHIFT_RIGHT));
        assertFalse(ClickFilter.SHIFT.matches(ClickType.LEFT));
        assertTrue(ClickFilter.NO_SHIFT.matches(ClickType.RIGHT));
        assertFalse(ClickFilter.NO_SHIFT.matches(ClickType.SHIFT_RIGHT));
    }
}
