package com.jsm.terminal.service;

import com.jsm.terminal.domain.*;
import com.jsm.terminal.tide.TideModel;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Coordinates rules that involve more than one object: dock, unload, depart.
 * Rules about a single object live in that object (Ship, Berth, Cargo).
 *
 * <p>Ship, Berth and Cargo are immutable. This service is the only holder of "current state":
 * it keeps the latest instance per id and replaces instances only after every check has
 * passed, so a refused operation leaves all state untouched.
 *
 * <p>Callers refer to things by id and read back immutable snapshots.
 */
public final class TerminalService {

    private final TideModel tide;
    private final double clearanceMetres;

    private final Map<String, Ship> ships = new HashMap<>();
    private final Map<String, Berth> berths = new HashMap<>();
    private final Map<String, Cargo> cargo = new HashMap<>();

    public TerminalService(TideModel tide, double clearanceMetres) {
        // TODO: reject null tide and negative clearance
        this.tide = tide;
        this.clearanceMetres = clearanceMetres;
    }

    // ---- registration (DUPLICATE_ID if the id exists; cargo needs a known ship, else UNKNOWN_ID)

    public void registerShip(Ship ship) {
        Objects.requireNonNull(ship, "ship");
        require(!ships.containsKey(ship.id()), Reason.DUPLICATE_ID);
        require(ship.status() == ShipStatus.EXPECTED, Reason.NOT_EXPECTED);
        ships.put(ship.id(), ship);
    }

    public void registerBerth(Berth berth) {
        Objects.requireNonNull(berth, "ship");
        require(!berths.containsKey(berth.id()), Reason.DUPLICATE_ID);
        require(berth.isFree(), Reason.BERTH_OCCUPIED);
        berths.put(berth.id(), berth);
    }

    public void registerCargo(Cargo item) {
        Objects.requireNonNull(item, "ship");
        require(!cargo.containsKey(item.id()), Reason.DUPLICATE_ID);
        ship(item.shipId());    // Otherwise UNKNOWN_ID, if no such ship exists
        cargo.put(item.id(), item);
    }

    private static void require(boolean condition, Reason reason) {
        if (!condition) {
            throw new TerminalException(reason);
        }
    }

    // ---- snapshots (UNKNOWN_ID if missing)

    public Ship ship(String shipId) {
        Ship found = ships.get(shipId);
        require(found != null, Reason.UNKNOWN_ID);
        return found;
    }

    public Berth berth(String berthId) {
        Berth found = berths.get(berthId);
        require(found != null, Reason.UNKNOWN_ID);
        return found;
    }

    public Cargo cargo(String cargoId) {
        Cargo found = cargo.get(cargoId);
        require(found != null, Reason.UNKNOWN_ID);
        return found;
    }

    /** Cargo currently ON_SHIP for this ship. Unmodifiable copy (invariant 10). */
    public List<Cargo> cargoOnBoard(String shipId) {
        ship(shipId);
        return cargo.values().stream()
                .filter(c -> c.shipId().equals(shipId))
                .filter(c -> c.location() == CargoLocation.ON_SHIP)
                .toList();
    }

    // ---- verbs

    /** EXPECTED -> ARRIVED. */
    public void arrive(String shipId) {
        ships.put(shipId, ship(shipId).arrive());
    }

    /**
     * Checks, in order: ship ARRIVED, berth free, ship fits berth length, and
     * berth depth + tide height >= ship draft + clearance at {@code time}.
     * Only then updates ship and berth together.
     */
    public void dock(String shipId, String berthId, Instant time) {
        throw new UnsupportedOperationException("TODO");
    }

    /** Needs the ship DOCKED and the cargo ON_SHIP and belonging to that ship. */
    public void unload(String shipId, String cargoId) {
        throw new UnsupportedOperationException("TODO");
    }

    public void flag(String cargoId, String reason) {
        throw new UnsupportedOperationException("TODO");
    }

    public void inspect(String cargoId, InspectionResult result) {
        throw new UnsupportedOperationException("TODO");
    }

    public void release(String cargoId) {
        throw new UnsupportedOperationException("TODO");
    }

    /**
     * Needs the ship DOCKED, no cargo on board, and enough water at {@code time}.
     * Frees the berth and marks the ship DEPARTED together.
     */
    public void depart(String shipId, Instant time) {
        throw new UnsupportedOperationException("TODO");
    }
}
