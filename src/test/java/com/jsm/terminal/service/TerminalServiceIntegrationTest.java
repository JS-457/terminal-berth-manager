package com.jsm.terminal.service;

import com.jsm.terminal.domain.CargoLocation;
import com.jsm.terminal.domain.InspectionResult;
import com.jsm.terminal.domain.InspectionStatus;
import com.jsm.terminal.domain.ShipStatus;
import org.junit.jupiter.api.Test;

import static com.jsm.terminal.service.Fixtures.T;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One small end-to-end path through every verb. Build this first. */
class TerminalServiceIntegrationTest {

    @Test
    void fullPathFromArrivalToDeparture() {
        TerminalService s = Fixtures.terminal(2.0);
        s.registerShip(Fixtures.ship("S1"));
        s.registerBerth(Fixtures.berth("B1"));
        s.registerCargo(Fixtures.cargo("C1", "S1"));

        s.arrive("S1");
        s.dock("S1", "B1", T);
        s.unload("S1", "C1");
        s.flag("C1", "damaged seal");
        s.inspect("C1", InspectionResult.ACCEPT);
        s.release("C1");
        s.depart("S1", T.plusSeconds(3600));

        assertEquals(CargoLocation.RELEASED, s.cargo("C1").location());
        assertEquals(InspectionStatus.ACCEPTED, s.cargo("C1").inspection());
        assertEquals(ShipStatus.DEPARTED, s.ship("S1").status());
        assertTrue(s.berth("B1").isFree());
    }
}
