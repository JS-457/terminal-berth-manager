package com.jsm.terminal.service;

import com.jsm.terminal.domain.CargoLocation;
import com.jsm.terminal.domain.InspectionResult;
import com.jsm.terminal.domain.InspectionStatus;
import com.jsm.terminal.domain.Reason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.jsm.terminal.TestSupport.assertReason;
import static com.jsm.terminal.service.Fixtures.T;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Flag, inspect and release through the service. Covers invariant 6. */
class TerminalServiceCargoRulesTest {

    private TerminalService s;

    /** C1 has been unloaded into the yard. */
    @BeforeEach
    void setUp() {
        s = Fixtures.terminal(2.0);
        s.registerShip(Fixtures.ship("S1"));
        s.registerBerth(Fixtures.berth("B1"));
        s.registerCargo(Fixtures.cargo("C1", "S1"));
        s.arrive("S1");
        s.dock("S1", "B1", T);
        s.unload("S1", "C1");
    }

    @Test
    void flagStoresReason() {
        s.flag("C1", "damaged seal");
        assertEquals(InspectionStatus.FLAGGED, s.cargo("C1").inspection());
        assertEquals("damaged seal", s.cargo("C1").flagReason().orElseThrow());
    }

    @Test
    void blankReasonIsRefusedAndCargoStaysClear() {
        assertReason(Reason.BLANK_REASON, () -> s.flag("C1", ""));
        assertEquals(InspectionStatus.CLEAR, s.cargo("C1").inspection());
    }

    @Test
    void inspectAcceptsFlaggedCargo() {
        s.flag("C1", "damaged seal");
        s.inspect("C1", InspectionResult.ACCEPT);
        assertEquals(InspectionStatus.ACCEPTED, s.cargo("C1").inspection());
    }

    @Test
    void inspectRefusesCargoThatIsNotFlagged() {
        assertReason(Reason.NOT_FLAGGED, () -> s.inspect("C1", InspectionResult.ACCEPT));
        assertEquals(InspectionStatus.CLEAR, s.cargo("C1").inspection());
    }

    @Test
    void releasesClearCargo() {
        s.release("C1");
        assertEquals(CargoLocation.RELEASED, s.cargo("C1").location());
    }

    @Test
    void flaggedCargoStaysInYardWhenReleaseIsRefused() {
        s.flag("C1", "damaged seal");
        assertReason(Reason.CARGO_HELD, () -> s.release("C1"));
        assertEquals(CargoLocation.IN_YARD, s.cargo("C1").location());
        assertEquals(InspectionStatus.FLAGGED, s.cargo("C1").inspection());
    }

    @Test
    void rejectedCargoCannotBeReleased() {
        s.flag("C1", "damaged seal");
        s.inspect("C1", InspectionResult.REJECT);
        assertReason(Reason.CARGO_HELD, () -> s.release("C1"));
    }

    @Test
    void flagThenAcceptThenReleaseWorks() {
        s.flag("C1", "damaged seal");
        s.inspect("C1", InspectionResult.ACCEPT);
        s.release("C1");
        assertEquals(CargoLocation.RELEASED, s.cargo("C1").location());
    }

    @Test
    void cannotReleaseCargoStillOnShip() {
        s.registerCargo(Fixtures.cargo("C2", "S1")); // registered, still ON_SHIP
        assertReason(Reason.NOT_IN_YARD, () -> s.release("C2"));
        assertEquals(CargoLocation.ON_SHIP, s.cargo("C2").location());
    }
}
