package com.jsm.terminal.domain;

import java.util.Optional;

/**
 * Immutable ship. Every transition returns a NEW Ship and leaves this one unchanged.
 *
 * <p>Creation: {@link #expected(String, double, double)} (factory) for the normal case,
 * {@link #builder()} when a test or loader needs a ship in another valid state.
 *
 * <p>Rules owned here: status only moves forward (invariant 8); positive length and draft
 * (invariant 9); a DOCKED ship has exactly one berth, any other status has none (invariant 1).
 */
public final class Ship {

    private final String id;
    private final double length;
    private final double draft;
    private final ShipStatus status;
    private final String berthId; // null unless DOCKED

    private Ship(Builder b) {
        require(hasText(b.id));
        require(Double.isFinite(b.length) && b.length > 0);
        require(Double.isFinite(b.draft) && b.draft > 0);
        require(b.status != null);
        require(b.status == ShipStatus.DOCKED ? hasText(b.berthId) : b.berthId == null);
        this.id = b.id;
        this.length = b.length;
        this.draft = b.draft;
        this.status = b.status;
        this.berthId = b.berthId;
    }

    /** Factory: a new ship that has not arrived yet. */
    public static Ship expected(String id, double length, double draft) {
        return builder().id(id).length(length).draft(draft).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public String id() {
        return id;
    }

    public double length() {
        return length;
    }

    public double draft() {
        return draft;
    }

    public ShipStatus status() {
        return status;
    }

    public Optional<String> berthId() {
        return Optional.ofNullable(berthId);
    }

    /** EXPECTED -> ARRIVED. Refuses with NOT_EXPECTED otherwise. */
    public Ship arrive() {
        require(status == ShipStatus.EXPECTED, Reason.NOT_EXPECTED);
        return withStatus(ShipStatus.ARRIVED, null);
    }

    /** ARRIVED -> DOCKED at the given berth. Refuses with NOT_ARRIVED otherwise. */
    public Ship dock(String berthId) {
        require(status == ShipStatus.ARRIVED, Reason.NOT_ARRIVED);
        return withStatus(ShipStatus.DOCKED, berthId);
    }

    /** DOCKED -> DEPARTED, berth link cleared. Refuses with SHIP_NOT_DOCKED otherwise. */
    public Ship depart() {
        require(status == ShipStatus.DOCKED, Reason.SHIP_NOT_DOCKED);
        return withStatus(ShipStatus.DEPARTED, null);
    }

    private Ship withStatus(ShipStatus nextStatus, String nextBerthId) {
        return builder().id(id).length(length).draft(draft)
                .status(nextStatus).berthId(nextBerthId).build();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static void require(boolean condition) {
        require(condition, Reason.INVALID_ARGUMENT);
    }

    private static void require(boolean condition, Reason reason) {
        if (!condition) {
            throw new TerminalException(reason);
        }
    }

    public static final class Builder {
        private String id;
        private double length;
        private double draft;
        private ShipStatus status = ShipStatus.EXPECTED;
        private String berthId;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder length(double length) {
            this.length = length;
            return this;
        }

        public Builder draft(double draft) {
            this.draft = draft;
            return this;
        }

        public Builder status(ShipStatus status) {
            this.status = status;
            return this;
        }

        public Builder berthId(String berthId) {
            this.berthId = berthId;
            return this;
        }

        public Ship build() {
            return new Ship(this);
        }
    }
}
