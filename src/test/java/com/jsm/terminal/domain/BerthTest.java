package com.jsm.terminal.domain;

import org.junit.jupiter.api.Test;

import static com.jsm.terminal.TestSupport.assertReason;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests: rules a Berth owns on its own. Covers invariants 1 (berth side) and 9. */
class BerthTest {

    private static Berth free() {
        return Berth.free("B1", 250, 8);
    }

    @Test
    void factoryCreatesFreeBerth() {
        Berth berth = free();
        assertTrue(berth.isFree());
        assertTrue(berth.occupantShipId().isEmpty());
        assertEquals(250, berth.maxLength());
        assertEquals(8, berth.depth());
    }

    @Test
    void rejectsNonPositiveMaxLength() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Berth.free("B1", 0, 8));
    }

    @Test
    void rejectsNonPositiveDepth() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Berth.free("B1", 250, -2));
    }

    @Test
    void occupyReturnsNewBerthAndLeavesOriginalFree() {
        Berth before = free();
        Berth after = before.occupiedBy("S1");
        assertTrue(before.isFree());
        assertFalse(after.isFree());
        assertEquals("S1", after.occupantShipId().orElseThrow());
    }

    @Test
    void secondOccupantIsRefusedAndFirstStays() {
        Berth occupied = free().occupiedBy("S1");
        assertReason(Reason.BERTH_OCCUPIED, () -> occupied.occupiedBy("S2"));
        assertEquals("S1", occupied.occupantShipId().orElseThrow());
    }

    @Test
    void vacateFreesTheBerth() {
        assertTrue(free().occupiedBy("S1").vacated().isFree());
    }

    @Test
    void vacatingFreeBerthIsRefused() {
        assertReason(Reason.BERTH_NOT_OCCUPIED, () -> free().vacated());
    }
}
