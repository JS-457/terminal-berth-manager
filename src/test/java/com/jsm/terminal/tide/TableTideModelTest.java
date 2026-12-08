package com.jsm.terminal.tide;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TableTideModelTest {

    private static final Instant T0 = Instant.parse("2026-12-06T00:00:00Z");
    private static final Instant T1 = T0.plus(Duration.ofHours(1));
    private static final double DELTA = 1e-9;

    private static Map<Instant, Double> table() {
        Map<Instant, Double> m = new HashMap<>();
        m.put(T0, 1.0);
        m.put(T1, 3.0);
        return m;
    }

    @Test
    void returnsExactHeightAtListedTime() {
        TableTideModel model = TableTideModel.of(table());
        assertEquals(1.0, model.heightMetresAt(T0), DELTA);
        assertEquals(3.0, model.heightMetresAt(T1), DELTA);
    }

    @Test
    void interpolatesBetweenListedTimes() {
        TableTideModel model = TableTideModel.of(table());
        assertEquals(2.0, model.heightMetresAt(T0.plus(Duration.ofMinutes(30))), DELTA);
    }

    @Test
    void interpolatesSubsecondSamplesWithNegativeHeights() {
        TableTideModel model = TableTideModel.of(Map.of(T0, -2.0, T0.plusMillis(400), 0.0));
        assertEquals(-1.0, model.heightMetresAt(T0.plusMillis(200)), DELTA);
    }

    @Test
    void rejectsNullOrEmptyTable() {
        assertThrows(IllegalArgumentException.class, () -> TableTideModel.of(null));
        assertThrows(IllegalArgumentException.class, () -> TableTideModel.of(Map.of()));
    }

    @Test
    void refusesTimeOutsideTheTable() {
        TableTideModel model = TableTideModel.of(table());
        assertThrows(IllegalArgumentException.class, () -> model.heightMetresAt(T0.minusSeconds(1)));
    }

    @Test
    void changingCallersMapAfterwardsDoesNotAffectModel() {
        Map<Instant, Double> source = table();
        TableTideModel model = TableTideModel.of(source);
        source.put(T0, 99.0);
        assertEquals(1.0, model.heightMetresAt(T0), DELTA);
    }

    @Test
    void iteratorReturnsReadOnlySamplesInChronologicalOrder() {
        Map<Instant, Double> source = new LinkedHashMap<>();
        source.put(T1, 3.0);
        source.put(T0, 1.0);
        TableTideModel model = TableTideModel.of(source);
        Iterator<Map.Entry<Instant, Double>> samples = model.iterator();

        Map.Entry<Instant, Double> first = samples.next();
        assertEquals(Map.entry(T0, 1.0), first);
        assertThrows(UnsupportedOperationException.class, () -> first.setValue(99.0));
        assertThrows(UnsupportedOperationException.class, samples::remove);
        assertEquals(Map.entry(T1, 3.0), samples.next());
        assertFalse(samples.hasNext());
    }
}
