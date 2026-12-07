package com.jsm.terminal.domain;

import org.junit.jupiter.api.Test;

import static com.jsm.terminal.TestSupport.assertReason;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests: rules a Ship owns on its own. Covers invariants 1 (ship side), 8 and 9. */
class ShipTest {

    private static Ship expected() {
        return Ship.expected("S1", 200, 9);
    }

    @Test
    void factoryCreatesExpectedShipWithNoBerth() {
        Ship ship = expected();
        assertEquals(ShipStatus.EXPECTED, ship.status());
        assertTrue(ship.berthId().isEmpty());
        assertEquals(200, ship.length());
        assertEquals(9, ship.draft());
    }

    @Test
    void rejectsNonPositiveLength() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Ship.expected("S1", 0, 9));
    }

    @Test
    void rejectsNonPositiveDraft() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Ship.expected("S1", 200, -1));
    }

    @Test
    void rejectsBlankId() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Ship.expected(" ", 200, 9));
    }

    @Test
    void builderRejectsDockedShipWithoutBerth() {
        assertReason(Reason.INVALID_ARGUMENT, () ->
                Ship.builder().id("S1").length(200).draft(9).status(ShipStatus.DOCKED).build());
    }

    @Test
    void builderRejectsBerthOnNonDockedShip() {
        assertReason(Reason.INVALID_ARGUMENT, () ->
                Ship.builder().id("S1").length(200).draft(9).status(ShipStatus.ARRIVED).berthId("B1").build());
    }

    @Test
    void arriveMovesExpectedToArrived() {
        assertEquals(ShipStatus.ARRIVED, expected().arrive().status());
    }

    @Test
    void transitionReturnsNewShipAndLeavesOriginalUnchanged() {
        Ship before = expected();
        Ship after = before.arrive();
        assertEquals(ShipStatus.EXPECTED, before.status());
        assertEquals(ShipStatus.ARRIVED, after.status());
    }

    @Test
    void arriveTwiceIsRefused() {
        Ship arrived = expected().arrive();
        assertReason(Reason.NOT_EXPECTED, arrived::arrive);
    }

    @Test
    void dockRecordsBerth() {
        Ship docked = expected().arrive().dock("B1");
        assertEquals(ShipStatus.DOCKED, docked.status());
        assertEquals("B1", docked.berthId().orElseThrow());
    }

    @Test
    void cannotDockWithoutArriving() {
        assertReason(Reason.NOT_ARRIVED, () -> expected().dock("B1"));
    }

    @Test
    void departClearsBerth() {
        Ship departed = expected().arrive().dock("B1").depart();
        assertEquals(ShipStatus.DEPARTED, departed.status());
        assertTrue(departed.berthId().isEmpty());
    }

    @Test
    void cannotDepartUnlessDocked() {
        Ship arrived = expected().arrive();
        assertReason(Reason.SHIP_NOT_DOCKED, arrived::depart);
    }

    @Test
    void statusNeverMovesBackward() {
        Ship departed = expected().arrive().dock("B1").depart();
        assertReason(Reason.NOT_EXPECTED, departed::arrive);
        assertReason(Reason.NOT_ARRIVED, () -> departed.dock("B1"));
    }
}
