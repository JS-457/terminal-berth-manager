package com.jsm.terminal.service;

import com.jsm.terminal.domain.Reason;
import com.jsm.terminal.domain.ShipStatus;
import com.jsm.terminal.tide.TideModel;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static com.jsm.terminal.TestSupport.assertReason;
import static com.jsm.terminal.service.Fixtures.T;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers invariants 3 and 5 for depart. */
class TerminalServiceDepartTest {

    private static final Instant LATER = T.plus(Duration.ofHours(6));

    /** S1 docked at B1 with C1 on board. Tide is high at T and low at LATER. */
    private static TerminalService dockedWithCargo(TideModel tide) {
        TerminalService s = Fixtures.terminal(tide);
        s.registerShip(Fixtures.ship("S1"));
        s.registerBerth(Fixtures.berth("B1"));
        s.registerCargo(Fixtures.cargo("C1", "S1"));
        s.arrive("S1");
        s.dock("S1", "B1", T);
        return s;
    }

    private static final TideModel HIGH_THEN_LOW = time -> time.isBefore(LATER) ? 2.0 : 1.0;

    @Test
    void departsWhenAllCargoIsOffAndWaterIsDeepEnough() {
        TerminalService s = dockedWithCargo(time -> 2.0);
        s.unload("S1", "C1");
        s.depart("S1", LATER);
        assertEquals(ShipStatus.DEPARTED, s.ship("S1").status());
        assertTrue(s.berth("B1").isFree());
    }

    @Test
    void refusesWhileCargoIsStillOnBoard() {
        TerminalService s = dockedWithCargo(time -> 2.0);
        assertReason(Reason.CARGO_ON_BOARD, () -> s.depart("S1", LATER));
        assertEquals(ShipStatus.DOCKED, s.ship("S1").status());
        assertFalse(s.berth("B1").isFree());
    }

    @Test
    void refusesWhenNotEnoughWaterAndChangesNothing() {
        TerminalService s = dockedWithCargo(HIGH_THEN_LOW);
        s.unload("S1", "C1");
        assertReason(Reason.NOT_ENOUGH_WATER, () -> s.depart("S1", LATER)); // 8 + 1.0 < 9.5
        assertEquals(ShipStatus.DOCKED, s.ship("S1").status());
        assertFalse(s.berth("B1").isFree());
    }

    @Test
    void flaggedCargoInYardDoesNotBlockDeparture() {
        TerminalService s = dockedWithCargo(time -> 2.0);
        s.unload("S1", "C1");
        s.flag("C1", "damaged seal");
        s.depart("S1", LATER);
        assertEquals(ShipStatus.DEPARTED, s.ship("S1").status());
    }

    @Test
    void refusesShipThatIsNotDocked() {
        TerminalService s = Fixtures.terminal(2.0);
        s.registerShip(Fixtures.ship("S1"));
        s.arrive("S1");
        assertReason(Reason.SHIP_NOT_DOCKED, () -> s.depart("S1", LATER));
        assertEquals(ShipStatus.ARRIVED, s.ship("S1").status());
    }
}
