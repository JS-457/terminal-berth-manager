package com.jsm.terminal.tide;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

/** Heights looked up from a table of known times, linearly interpolated between entries. */
public final class TableTideModel implements TideModel {

    private final TreeMap<Instant, Double> heights;

    private TableTideModel(Map<Instant, Double> heights) {
        // TODO: reject null/empty table; keep a private sorted copy (defensive copy)
        this.heights = new TreeMap<>(heights);
    }

    /** Factory: copies the table so later changes to the caller's map cannot affect this model. */
    public static TableTideModel of(Map<Instant, Double> heights) {
        return new TableTideModel(heights);
    }

    /**
     * Exact height at a listed time, interpolated between two listed times.
     * Throws IllegalArgumentException for a time outside the table.
     */
    @Override
    public double heightMetresAt(Instant time) {
        throw new UnsupportedOperationException("TODO");
    }
}
