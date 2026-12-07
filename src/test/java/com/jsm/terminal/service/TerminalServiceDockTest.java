package com.jsm.terminal.service;

import com.jsm.terminal.domain.Reason;
import com.jsm.terminal.domain.Ship;
import com.jsm.terminal.domain.ShipStatus;
import org.junit.jupiter.api.Test;

import static com.jsm.terminal.TestSupport.assertReason;
import static com.jsm.terminal.service.Fixtures.T;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers invariants 1, 2 and 3 for dock. Water rule: berth depth + tide >= draft + clearance. */
class TerminalServiceDockTest {

    /** Service with S1 (draft 9) arrived and B1 (depth 8) free. */
    private static TerminalService withTide(double tide) {
        TerminalService s = Fixtures.terminal(tide);
        s.registerShip(Fixtures.ship("S1"));
        s.registerBerth(Fixtures.berth("B1"));
        s.arrive("S1");
        return s;
    }

    private static void assertNothingChanged(TerminalService s) {
        assertEquals(ShipStatus.ARRIVED, s.ship("S1").status());
        assertTrue(s.berth("B1").isFree());
    }

    @Test
    void docksWhenWaterIsDeepEnough() {
        TerminalService s = withTide(2.0); // 8 + 2.0 >= 9.5
        s.dock("S1", "B1", T);
        assertEquals(ShipStatus.DOCKED, s.ship("S1").status());
        assertEquals("B1", s.ship("S1").berthId().orElseThrow());
        assertFalse(s.berth("B1").isFree());
        assertEquals("S1", s.berth("B1").occupantShipId().orElseThrow());
    }

    @Test
    void docksAtExactBoundary() {
        TerminalService s = withTide(1.5); // 8 + 1.5 == 9.5
        s.dock("S1", "B1", T);
        assertEquals(ShipStatus.DOCKED, s.ship("S1").status());
    }

    @Test
    void refusesJustUnderBoundaryAndChangesNothing() {
        TerminalService s = withTide(1.4); // 9.4 < 9.5
        assertReason(Reason.NOT_ENOUGH_WATER, () -> s.dock("S1", "B1", T));
        assertNothingChanged(s);
    }

    @Test
    void shallowShipDocksEvenAtLowTide() {
        TerminalService s = Fixtures.terminal(-1.0); // 8 - 1.0 = 7 >= 5 + 0.5
        s.registerShip(Ship.expected("S9", 200, 5));
        s.registerBerth(Fixtures.berth("B1"));
        s.arrive("S9");
        s.dock("S9", "B1", T);
        assertEquals(ShipStatus.DOCKED, s.ship("S9").status());
    }

    @Test
    void refusesOccupiedBerthAndFirstShipStays() {
        TerminalService s = withTide(2.0);
        s.registerShip(Fixtures.ship("S2"));
        s.arrive("S2");
        s.dock("S1", "B1", T);

        assertReason(Reason.BERTH_OCCUPIED, () -> s.dock("S2", "B1", T));

        assertEquals(ShipStatus.DOCKED, s.ship("S1").status());
        assertEquals(ShipStatus.ARRIVED, s.ship("S2").status());
        assertEquals("S1", s.berth("B1").occupantShipId().orElseThrow());
    }

    @Test
    void refusesShipLongerThanBerthAndChangesNothing() {
        TerminalService s = Fixtures.terminal(2.0);
        s.registerShip(Ship.expected("S3", 300, 9)); // berth max length is 250
        s.registerBerth(Fixtures.berth("B1"));
        s.arrive("S3");
        assertReason(Reason.TOO_LONG, () -> s.dock("S3", "B1", T));
        assertEquals(ShipStatus.ARRIVED, s.ship("S3").status());
        assertTrue(s.berth("B1").isFree());
    }

    @Test
    void refusesShipThatHasNotArrived() {
        TerminalService s = Fixtures.terminal(2.0);
        s.registerShip(Fixtures.ship("S1"));
        s.registerBerth(Fixtures.berth("B1"));
        assertReason(Reason.NOT_ARRIVED, () -> s.dock("S1", "B1", T));
        assertEquals(ShipStatus.EXPECTED, s.ship("S1").status());
        assertTrue(s.berth("B1").isFree());
    }

    @Test
    void refusesUnknownBerth() {
        TerminalService s = withTide(2.0);
        assertReason(Reason.UNKNOWN_ID, () -> s.dock("S1", "NOPE", T));
        assertEquals(ShipStatus.ARRIVED, s.ship("S1").status());
    }
}
