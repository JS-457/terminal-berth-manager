package com.jsm.terminal.domain;

import java.util.Optional;

/**
 * Immutable berth. {@link #occupiedBy(String)} and {@link #vacated()} return a NEW Berth.
 *
 * <p>Rules owned here: at most one occupant (invariant 1); positive max length and depth
 * (invariant 9). Whether the ship fits (length, water) is a multi-object rule, so the
 * service checks that.
 */
public final class Berth {

    private final String id;
    private final double maxLength;
    private final double depth;
    private final String occupantShipId; // null when free

    private Berth(String id, double maxLength, double depth, String occupantShipId) {
        // TODO: validate id not blank, maxLength > 0, depth > 0 (INVALID_ARGUMENT)
        if (id == null || id.isBlank()) throw new IllegalArgumentException();
        if (maxLength < 0) throw new IllegalArgumentException();
        if (depth < 0) throw new IllegalArgumentException();
        this.id = id;
        this.maxLength = maxLength;
        this.depth = depth;
        this.occupantShipId = occupantShipId;
    }

    /** Factory: a free berth. */
    public static Berth free(String id, double maxLength, double depth) {
        return new Berth(id, maxLength, depth, null);
    }

    public String id() {
        return id;
    }

    public double maxLength() {
        return maxLength;
    }

    public double depth() {
        return depth;
    }

    public boolean isFree() {
        return occupantShipId == null;
    }

    public Optional<String> occupantShipId() {
        return Optional.ofNullable(occupantShipId);
    }

    /** Returns this berth with the ship as occupant. Refuses with BERTH_OCCUPIED if not free. */
    public Berth occupiedBy(String shipId) {
        throw new UnsupportedOperationException("TODO");
    }

    /** Returns this berth with no occupant. Refuses with BERTH_NOT_OCCUPIED if already free. */
    public Berth vacated() {
        throw new UnsupportedOperationException("TODO");
    }
}
