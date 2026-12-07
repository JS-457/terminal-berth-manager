package com.jsm.terminal.tide;

import java.time.Instant;

/**
 * The one genuine variation: two ways to calculate tide height. The service depends only on
 * this interface, so swapping the model never changes docking code.
 */
@FunctionalInterface
public interface TideModel {

    /** Tide height in metres at the given time (can be negative). */
    double heightMetresAt(Instant time);
}
