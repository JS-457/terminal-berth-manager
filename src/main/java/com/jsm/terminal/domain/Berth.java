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
        requireText(id);
        require(maxLength > 0);
        require(depth > 0);
        require(occupantShipId == null || !occupantShipId.isBlank());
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
        require(isFree(), Reason.BERTH_OCCUPIED);
        requireText(shipId, Reason.INVALID_ARGUMENT);
        return new Berth(id, maxLength, depth, shipId);
    }

    /** Returns this berth with no occupant. Refuses with BERTH_NOT_OCCUPIED if already free. */
    public Berth vacated() {
        require(!isFree(), Reason.BERTH_NOT_OCCUPIED);
        return new Berth(id, maxLength, depth, null);
    }

    // ---- refusal helpers (same idea as require(...) in TerminalService)

    /** Constructor check: refuses with INVALID_ARGUMENT unless the condition holds. */
    private static void require(boolean condition) {
        require(condition, Reason.INVALID_ARGUMENT);
    }

    /** Transition check: refuses with the given reason unless the condition holds. */
    private static void require(boolean condition, Reason reason) {
        if (!condition) {
            throw new TerminalException(reason);
        }
    }

    /** Constructor check: refuses with INVALID_ARGUMENT unless the text is present and not blank. */
    private static void requireText(String text) {
        requireText(text, Reason.INVALID_ARGUMENT);
    }

    /** Transition check: refuses with the given reason unless the text is present and not blank. */
    private static void requireText(String text, Reason reason) {
        require(text != null && !text.isBlank(), reason);
    }
}
