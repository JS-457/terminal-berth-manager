package com.jsm.terminal.tide;

import java.time.Duration;
import java.time.Instant;
import java.lang.Math;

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
        if (referenceHighTide == null) throw new NullPointerException("No time for high tide detected.");
        if (amplitudeMetres <= 0) throw new IllegalArgumentException("Amplitude must only be positive.");

        this.meanMetres = meanMetres;
        this.amplitudeMetres = amplitudeMetres;
        this.referenceHighTide = referenceHighTide;
    }

    @Override
    public double heightMetresAt(Instant time) {
        // Conversion of units to doubles.
        double t = Math.toIntExact(time.getEpochSecond());
        double RHT = Math.toIntExact(referenceHighTide.getEpochSecond());
        double period = Math.toIntExact(PERIOD.toSeconds());

        return meanMetres + amplitudeMetres * Math.cos(2 * Math.PI * (t - RHT) / period);
    }
}
