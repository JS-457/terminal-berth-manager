package com.jsm.terminal.tide;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SinusoidalTideModelTest {

    private static final Instant HIGH = Instant.parse("2026-12-06T00:00:00Z");
    private static final double DELTA = 1e-9;

    private final SinusoidalTideModel model = new SinusoidalTideModel(3.0, 2.0, HIGH);

    @Test
    void reachesMeanPlusAmplitudeAtReferenceHighTide() {
        assertEquals(5.0, model.heightMetresAt(HIGH), DELTA);
    }

    @Test
    void reachesMeanMinusAmplitudeHalfAPeriodLater() {
        // 6 h 12.5 min = 22350 s
        assertEquals(1.0, model.heightMetresAt(HIGH.plus(Duration.ofSeconds(22350))), DELTA);
    }

    @Test
    void repeatsAfterTwelveHoursTwentyFiveMinutes() {
        Instant t = HIGH.plus(Duration.ofMinutes(100));
        assertEquals(model.heightMetresAt(t), model.heightMetresAt(t.plus(Duration.ofMinutes(745))), DELTA);
    }

    @Test
    void rejectsNonPositiveAmplitude() {
        assertThrows(IllegalArgumentException.class, () -> new SinusoidalTideModel(3.0, 0.0, HIGH));
    }
}
