package com.jsm.terminal.service;

import com.jsm.terminal.domain.CargoLocation;
import com.jsm.terminal.domain.Reason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.jsm.terminal.TestSupport.assertReason;
import static com.jsm.terminal.service.Fixtures.T;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers invariants 4 and 7 for unload. */
class TerminalServiceUnloadTest {

    private TerminalService s;

    /** S1 and S2 arrived; C1 on S1; C2 on S2; B1 free; tide high enough. */
    @BeforeEach
    void setUp() {
        s = Fixtures.terminal(2.0);
        s.registerShip(Fixtures.ship("S1"));
        s.registerShip(Fixtures.ship("S2"));
        s.registerBerth(Fixtures.berth("B1"));
        s.registerCargo(Fixtures.cargo("C1", "S1"));
        s.registerCargo(Fixtures.cargo("C2", "S2"));
        s.arrive("S1");
        s.arrive("S2");
    }

    @Test
    void unloadsFromDockedShip() {
        s.dock("S1", "B1", T);
        s.unload("S1", "C1");
        assertEquals(CargoLocation.IN_YARD, s.cargo("C1").location());
        assertTrue(s.cargoOnBoard("S1").isEmpty());
    }

    @Test
    void refusesWhenShipIsOnlyArrived() {
        assertReason(Reason.SHIP_NOT_DOCKED, () -> s.unload("S1", "C1"));
        assertEquals(CargoLocation.ON_SHIP, s.cargo("C1").location());
    }

    @Test
    void refusesCargoThatBelongsToAnotherShip() {
        s.dock("S1", "B1", T);
        assertReason(Reason.CARGO_NOT_ON_SHIP, () -> s.unload("S1", "C2"));
        assertEquals(CargoLocation.ON_SHIP, s.cargo("C2").location());
    }

    @Test
    void refusesCargoAlreadyUnloaded() {
        s.dock("S1", "B1", T);
        s.unload("S1", "C1");
        assertReason(Reason.CARGO_NOT_ON_SHIP, () -> s.unload("S1", "C1"));
        assertEquals(CargoLocation.IN_YARD, s.cargo("C1").location());
    }
}
