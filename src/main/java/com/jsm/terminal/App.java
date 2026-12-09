package com.jsm.terminal;

import com.jsm.terminal.domain.*;
import com.jsm.terminal.service.TerminalService;
import com.jsm.terminal.tide.SinusoidalTideModel;
import com.jsm.terminal.tide.TideModel;

import java.time.Duration;
import java.time.Instant;

/** Console demo: one ship, one berth, one cargo item through the full path. */
public final class App {

    public static void main(String[] args) {
        // Fixed start time so every run gives the same result. It is also a high tide.
        Instant highTide = Instant.parse("2026-12-08T12:00:00Z");
        TideModel tide = new SinusoidalTideModel(1.0, 1.0, highTide); // heights 0 m to 2 m
        TerminalService terminal = new TerminalService(tide, 0.5);

        terminal.registerBerth(Berth.free("B1", 250, 8));
        terminal.registerShip(Ship.expected("S1", 200, 9));
        terminal.registerCargo(Cargo.onShip("C1", "S1", 1000));

        terminal.arrive("S1");
        terminal.dock("S1", "B1", highTide);
        System.out.println("Ship: " + terminal.ship("S1").status());

        terminal.unload("S1", "C1");
        terminal.flag("C1", "Seal damaged");

        try {
            terminal.release("C1");
        } catch (TerminalException e) {
            System.out.println("Release refused: " + e.reason());
        }

        terminal.inspect("C1", InspectionResult.ACCEPT);
        terminal.release("C1");
        System.out.println("Cargo: " + terminal.cargo("C1").location());

        try {
            terminal.depart("S1", highTide.plus(Duration.ofHours(6))); // near low tide
        } catch (TerminalException e) {
            System.out.println("Departure refused: " + e.reason());
        }

        terminal.depart("S1", highTide.plus(SinusoidalTideModel.PERIOD)); // next high tide
        System.out.println("Ship: " + terminal.ship("S1").status());
        System.out.println("Berth free: " + terminal.berth("B1").isFree());
    }
}
