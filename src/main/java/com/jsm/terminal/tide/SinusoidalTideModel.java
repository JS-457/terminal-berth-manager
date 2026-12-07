package com.jsm.terminal.tide;

import java.time.Duration;
import java.time.Instant;

/**
 * Smooth wave: height = mean + amplitude * cos(2 * pi * (t - referenceHighTide) / period).
 *
 * <p>Assumes two similar tides per lunar day. High-to-high is 12 h 25 min, so high-to-low
 * is 6 h 12.5 min. Not every coast behaves this way.
 */
public final class SinusoidalTideModel implements TideModel {

    /** High-to-high period: 12 hours 25 minutes. */
    public static final Duration PERIOD = Duration.ofMinutes(12 * 60 + 25);

    private final double meanMetres;
    private final double amplitudeMetres;
    private final Instant referenceHighTide;

    public SinusoidalTideModel(double meanMetres, double amplitudeMetres, Instant referenceHighTide) {
        // TODO: reject null referenceHighTide and non-positive amplitude
        this.meanMetres = meanMetres;
        this.amplitudeMetres = amplitudeMetres;
        this.referenceHighTide = referenceHighTide;
    }

    @Override
    public double heightMetresAt(Instant time) {
        throw new UnsupportedOperationException("TODO");
    }
}
