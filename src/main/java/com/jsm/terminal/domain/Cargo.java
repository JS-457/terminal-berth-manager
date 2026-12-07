package com.jsm.terminal.domain;

import java.util.Optional;

/**
 * Immutable cargo item. Every transition returns a NEW Cargo.
 *
 * <p>Location (where it is) and inspection (whether it is held) are separate, so flagged
 * cargo can wait in the yard.
 *
 * <p>Rules owned here: flag / inspect / release transitions, released cargo is always CLEAR
 * or ACCEPTED (invariant 6), a FLAGGED item always has a reason, positive weight (invariant 9).
 * Whether the SHIP is docked is a multi-object rule, so the service checks that.
 */
public final class Cargo {

    private final String id;
    private final String shipId;
    private final double weightKg;
    private final CargoLocation location;
    private final InspectionStatus inspection;
    private final String flagReason; // null unless FLAGGED

    private Cargo(Builder b) {
        // TODO: validate id and shipId not blank, weightKg > 0, location and inspection not null,
        //       flagReason present if and only if inspection == FLAGGED,
        //       and RELEASED only with CLEAR or ACCEPTED (INVALID_ARGUMENT)
        this.id = b.id;
        this.shipId = b.shipId;
        this.weightKg = b.weightKg;
        this.location = b.location;
        this.inspection = b.inspection;
        this.flagReason = b.flagReason;
    }

    /** Factory: a clear item that arrived on the given ship. */
    public static Cargo onShip(String id, String shipId, double weightKg) {
        return builder().id(id).shipId(shipId).weightKg(weightKg).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public String id() {
        return id;
    }

    public String shipId() {
        return shipId;
    }

    public double weightKg() {
        return weightKg;
    }

    public CargoLocation location() {
        return location;
    }

    public InspectionStatus inspection() {
        return inspection;
    }

    public Optional<String> flagReason() {
        return Optional.ofNullable(flagReason);
    }

    /** ON_SHIP -> IN_YARD. Refuses with CARGO_NOT_ON_SHIP otherwise. */
    public Cargo unload() {
        throw new UnsupportedOperationException("TODO");
    }

    /**
     * CLEAR -> FLAGGED with a reason. Refuses with BLANK_REASON, ALREADY_RELEASED,
     * ALREADY_FLAGGED, or ALREADY_INSPECTED (accepted or rejected).
     */
    public Cargo flag(String reason) {
        throw new UnsupportedOperationException("TODO");
    }

    /** FLAGGED -> ACCEPTED or REJECTED. Refuses with NOT_FLAGGED otherwise. */
    public Cargo inspect(InspectionResult result) {
        throw new UnsupportedOperationException("TODO");
    }

    /**
     * IN_YARD -> RELEASED. Refuses with NOT_IN_YARD if not in the yard, or CARGO_HELD
     * if FLAGGED or REJECTED.
     */
    public Cargo release() {
        throw new UnsupportedOperationException("TODO");
    }

    public static final class Builder {
        private String id;
        private String shipId;
        private double weightKg;
        private CargoLocation location = CargoLocation.ON_SHIP;
        private InspectionStatus inspection = InspectionStatus.CLEAR;
        private String flagReason;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder shipId(String shipId) {
            this.shipId = shipId;
            return this;
        }

        public Builder weightKg(double weightKg) {
            this.weightKg = weightKg;
            return this;
        }

        public Builder location(CargoLocation location) {
            this.location = location;
            return this;
        }

        public Builder inspection(InspectionStatus inspection) {
            this.inspection = inspection;
            return this;
        }

        public Builder flagReason(String flagReason) {
            this.flagReason = flagReason;
            return this;
        }

        public Cargo build() {
            return new Cargo(this);
        }
    }
}
