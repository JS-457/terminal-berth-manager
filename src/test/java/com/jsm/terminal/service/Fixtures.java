package com.jsm.terminal.service;

import com.jsm.terminal.domain.Berth;
import com.jsm.terminal.domain.Cargo;
import com.jsm.terminal.domain.Ship;
import com.jsm.terminal.tide.TideModel;

import java.time.Instant;

/** Shared setup for service tests. Uses fake tides so tests never depend on the clock or the sine maths. */
final class Fixtures {

    static final Instant T = Instant.parse("2026-12-06T12:00:00Z");
    static final double CLEARANCE = 0.5;

    private Fixtures() {
    }

    /** Service whose tide is the same height at every time. */
    static TerminalService terminal(double tideMetres) {
        return new TerminalService(time -> tideMetres, CLEARANCE);
    }

    static TerminalService terminal(TideModel tide) {
        return new TerminalService(tide, CLEARANCE);
    }

    /** Draft 9, length 200. With berth depth 8 and clearance 0.5, docking needs tide >= 1.5. */
    static Ship ship(String id) {
        return Ship.expected(id, 200, 9);
    }

    /** Depth 8, max length 250. */
    static Berth berth(String id) {
        return Berth.free(id, 250, 8);
    }

    static Cargo cargo(String id, String shipId) {
        return Cargo.onShip(id, shipId, 500);
    }
}
