package com.jsm.terminal.service;

import com.jsm.terminal.domain.Cargo;
import com.jsm.terminal.domain.Reason;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.jsm.terminal.TestSupport.assertReason;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Covers invariant 10 (no leaked mutable data) and registration rules. */
class TerminalServiceEncapsulationTest {

    private static TerminalService withTwoCargoItems() {
        TerminalService s = Fixtures.terminal(2.0);
        s.registerShip(Fixtures.ship("S1"));
        s.registerCargo(Fixtures.cargo("C1", "S1"));
        s.registerCargo(Fixtures.cargo("C2", "S1"));
        return s;
    }

    @Test
    void returnedCargoListCannotBeModified() {
        TerminalService s = withTwoCargoItems();
        List<Cargo> onBoard = s.cargoOnBoard("S1");
        assertThrows(UnsupportedOperationException.class, () -> onBoard.add(Fixtures.cargo("C3", "S1")));
        assertThrows(UnsupportedOperationException.class, () -> onBoard.remove(0));
        assertEquals(2, s.cargoOnBoard("S1").size());
    }

    @Test
    void earlierSnapshotDoesNotChangeWhenStateChanges() {
        TerminalService s = withTwoCargoItems();
        List<Cargo> before = s.cargoOnBoard("S1");
        s.arrive("S1");
        s.registerBerth(Fixtures.berth("B1"));
        s.dock("S1", "B1", Fixtures.T);
        s.unload("S1", "C1");
        assertEquals(2, before.size());
        assertEquals(1, s.cargoOnBoard("S1").size());
    }

    @Test
    void duplicateShipIdIsRefused() {
        TerminalService s = withTwoCargoItems();
        assertReason(Reason.DUPLICATE_ID, () -> s.registerShip(Fixtures.ship("S1")));
    }

    @Test
    void cargoForUnknownShipIsRefused() {
        TerminalService s = Fixtures.terminal(2.0);
        assertReason(Reason.UNKNOWN_ID, () -> s.registerCargo(Fixtures.cargo("C1", "NOPE")));
    }
}
