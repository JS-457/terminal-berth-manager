package com.jsm.terminal.tide;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** Heights looked up from a table of known times, linearly interpolated between entries. */
public final class TableTideModel implements TideModel, Iterable<Map.Entry<Instant, Double>> {

    private final NavigableMap<Instant, Double> heights;

    private TableTideModel(Map<Instant, Double> heights) {
        if (heights == null || heights.isEmpty()) {
            throw new IllegalArgumentException("Tide table must contain at least one sample");
        }

        NavigableMap<Instant, Double> sortedHeights = new TreeMap<>();
        for (Map.Entry<Instant, Double> sample : heights.entrySet()) {
            Instant time = sample.getKey();
            Double height = sample.getValue();
            if (time == null || height == null || !Double.isFinite(height)) {
                throw new IllegalArgumentException("Each tide sample needs a time and a finite height");
            }
            sortedHeights.put(time, height);
        }
        this.heights = Collections.unmodifiableNavigableMap(sortedHeights);
    }

    /** Factory: copies the table so later changes to the caller's map cannot affect this model. */
    public static TableTideModel of(Map<Instant, Double> heights) {
        return new TableTideModel(heights);
    }

    /**
     * Exact height at a listed time, interpolated between two listed times.
     * Throws IllegalArgumentException for a missing time or a time outside the table.
     */
    @Override
    public double heightMetresAt(Instant time) {
        if (time == null || time.isBefore(heights.firstKey()) || time.isAfter(heights.lastKey())) {
            throw new IllegalArgumentException("Time must be within the tide table");
        }

        Map.Entry<Instant, Double> before = heights.floorEntry(time);
        if (before.getKey().equals(time)) {
            return before.getValue();
        }

        Map.Entry<Instant, Double> after = heights.ceilingEntry(time);
        double elapsed = secondsBetween(before.getKey(), time);
        double interval = secondsBetween(before.getKey(), after.getKey());
        double fraction = elapsed / interval;
        return (1 - fraction) * before.getValue() + fraction * after.getValue();
    }

    /** Iterates over the stored samples from earliest to latest. The entries are read-only. */
    @Override
    public Iterator<Map.Entry<Instant, Double>> iterator() {
        return heights.entrySet().iterator();
    }

    private static double secondsBetween(Instant start, Instant end) {
        Duration duration = Duration.between(start, end);
        return duration.getSeconds() + duration.getNano() / 1_000_000_000.0;
    }
}
