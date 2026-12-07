package com.jsm.terminal.domain;

import org.junit.jupiter.api.Test;

import static com.jsm.terminal.TestSupport.assertReason;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests: rules a Cargo item owns on its own. Covers invariants 6, 7 and 9. */
class CargoTest {

    private static Cargo onShip() {
        return Cargo.onShip("C1", "S1", 500);
    }

    private static Cargo inYard() {
        return onShip().unload();
    }

    // ---- creation

    @Test
    void factoryCreatesClearCargoOnShip() {
        Cargo c = onShip();
        assertEquals(CargoLocation.ON_SHIP, c.location());
        assertEquals(InspectionStatus.CLEAR, c.inspection());
        assertTrue(c.flagReason().isEmpty());
    }

    @Test
    void rejectsNonPositiveWeight() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Cargo.onShip("C1", "S1", 0));
    }

    @Test
    void builderRejectsReleasedFlaggedCargo() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Cargo.builder().id("C1").shipId("S1").weightKg(500)
                .location(CargoLocation.RELEASED)
                .inspection(InspectionStatus.FLAGGED).flagReason("damaged seal").build());
    }

    @Test
    void builderRejectsReleasedRejectedCargo() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Cargo.builder().id("C1").shipId("S1").weightKg(500)
                .location(CargoLocation.RELEASED)
                .inspection(InspectionStatus.REJECTED).build());
    }

    @Test
    void builderRejectsFlaggedCargoWithoutReason() {
        assertReason(Reason.INVALID_ARGUMENT, () -> Cargo.builder().id("C1").shipId("S1").weightKg(500)
                .inspection(InspectionStatus.FLAGGED).build());
    }

    // ---- unload

    @Test
    void unloadMovesToYardAndLeavesOriginalUnchanged() {
        Cargo before = onShip();
        Cargo after = before.unload();
        assertEquals(CargoLocation.ON_SHIP, before.location());
        assertEquals(CargoLocation.IN_YARD, after.location());
    }

    @Test
    void unloadingTwiceIsRefused() {
        Cargo yard = inYard();
        assertReason(Reason.CARGO_NOT_ON_SHIP, yard::unload);
    }

    // ---- flag

    @Test
    void flagStoresReason() {
        Cargo flagged = onShip().flag("damaged seal");
        assertEquals(InspectionStatus.FLAGGED, flagged.inspection());
        assertEquals("damaged seal", flagged.flagReason().orElseThrow());
    }

    @Test
    void blankReasonIsRefusedAndCargoStaysClear() {
        Cargo c = onShip();
        assertReason(Reason.BLANK_REASON, () -> c.flag("  "));
        assertEquals(InspectionStatus.CLEAR, c.inspection());
    }

    @Test
    void flaggingTwiceIsRefused() {
        Cargo flagged = onShip().flag("damaged seal");
        assertReason(Reason.ALREADY_FLAGGED, () -> flagged.flag("again"));
    }

    @Test
    void flaggingInspectedCargoIsRefused() {
        Cargo accepted = onShip().flag("damaged seal").inspect(InspectionResult.ACCEPT);
        assertReason(Reason.ALREADY_INSPECTED, () -> accepted.flag("again"));
    }

    @Test
    void flaggingReleasedCargoIsRefused() {
        Cargo released = inYard().release();
        assertReason(Reason.ALREADY_RELEASED, () -> released.flag("too late"));
    }

    // ---- inspect

    @Test
    void inspectAccept() {
        Cargo c = onShip().flag("damaged seal").inspect(InspectionResult.ACCEPT);
        assertEquals(InspectionStatus.ACCEPTED, c.inspection());
    }

    @Test
    void inspectReject() {
        Cargo c = onShip().flag("damaged seal").inspect(InspectionResult.REJECT);
        assertEquals(InspectionStatus.REJECTED, c.inspection());
    }

    @Test
    void inspectingUnflaggedCargoIsRefusedAndStatusUnchanged() {
        Cargo c = onShip();
        assertReason(Reason.NOT_FLAGGED, () -> c.inspect(InspectionResult.ACCEPT));
        assertEquals(InspectionStatus.CLEAR, c.inspection());
    }

    // ---- release

    @Test
    void releaseClearCargoInYard() {
        assertEquals(CargoLocation.RELEASED, inYard().release().location());
    }

    @Test
    void releaseNeedsCargoInYard() {
        Cargo c = onShip();
        assertReason(Reason.NOT_IN_YARD, c::release);
    }

    @Test
    void flaggedCargoCannotBeReleased() {
        Cargo flaggedInYard = inYard().flag("damaged seal");
        assertReason(Reason.CARGO_HELD, flaggedInYard::release);
        assertEquals(CargoLocation.IN_YARD, flaggedInYard.location());
        assertEquals(InspectionStatus.FLAGGED, flaggedInYard.inspection());
    }

    @Test
    void rejectedCargoCannotBeReleased() {
        Cargo rejected = inYard().flag("damaged seal").inspect(InspectionResult.REJECT);
        assertReason(Reason.CARGO_HELD, rejected::release);
    }

    @Test
    void acceptedCargoCanBeReleased() {
        Cargo released = inYard().flag("damaged seal").inspect(InspectionResult.ACCEPT).release();
        assertEquals(CargoLocation.RELEASED, released.location());
        assertEquals(InspectionStatus.ACCEPTED, released.inspection());
    }
}
