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
        if (tide == null) throw new IllegalArgumentException("Tide must exist");
        if (clearanceMetres < 0) throw new IllegalArgumentException("clearance meters must be non-negative");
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
        Objects.requireNonNull(berth, "berth");
        require(!berths.containsKey(berth.id()), Reason.DUPLICATE_ID);
        require(berth.isFree(), Reason.BERTH_OCCUPIED);
        berths.put(berth.id(), berth);
    }

    public void registerCargo(Cargo item) {
        Objects.requireNonNull(item, "cargo");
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

    /**
     * Cargo currently ON_SHIP for this ship. Unmodifiable copy (invariant 10).
     */
    public List<Cargo> cargoOnBoard(String shipId) {
        ship(shipId);
        return cargo.values().stream()
                .filter(c -> c.shipId().equals(shipId))
                .filter(c -> c.location() == CargoLocation.ON_SHIP)
                .toList();
    }

    // ---- verbs

    /**
     * EXPECTED -> ARRIVED.
     */
    public void arrive(String shipId) {
        ships.put(shipId, ship(shipId).arrive());
    }

    /**
     * Checks, in order: ship ARRIVED, berth free, ship fits berth length, and
     * berth depth + tide height >= ship draft + clearance at {@code time}.
     * Only then updates ship and berth together.
     */
    public void dock(String shipId, String berthId, Instant time) {
        Objects.requireNonNull(time, "time");
        Ship ship = ship(shipId);
        Berth berth = berth(berthId);
        double water = berth.depth() + tide.heightMetresAt(time);

        require(ship.status() == ShipStatus.ARRIVED, Reason.NOT_ARRIVED);           // ship has arrived
        require(berth.isFree(), Reason.BERTH_OCCUPIED);                                      // berth free
        require(ship.length() <= berth.maxLength(), Reason.TOO_LONG);               // ship fits into berth
        require(water >= ship.draft() + clearanceMetres, Reason.NOT_ENOUGH_WATER);  // high enough water

        ships.put(shipId, ship.dock(berthId));
        berths.put(berthId, berth.occupiedBy(shipId));
    }

    /**
     * Needs the ship DOCKED and the cargo ON_SHIP and belonging to that ship.
     */
    public void unload(String shipId, String cargoId) {
        Ship ship = ship(shipId);
        Cargo currentCargo = cargo(cargoId);

        require(ship.status() == ShipStatus.DOCKED, Reason.SHIP_NOT_DOCKED);
        require(currentCargo.shipId().equals(shipId), Reason.CARGO_NOT_ON_SHIP);

        cargo.put(cargoId, currentCargo.unload());
    }

    public void flag(String cargoId, String reason) {
        cargo.put(cargoId, cargo(cargoId).flag(reason));
    }

    public void inspect(String cargoId, InspectionResult result) {
        cargo.put(cargoId, cargo(cargoId).inspect(result));
    }

    public void release(String cargoId) {
        cargo.put(cargoId, cargo(cargoId).release());
    }

    /**
     * Needs the ship DOCKED, no cargo on board, and enough water at {@code time}.
     * Frees the berth and marks the ship DEPARTED together.
     */
    public void depart(String shipId, Instant time) {
        Objects.requireNonNull(time, "time");
        Ship ship = ship(shipId);
        Ship departed = ship.depart();                       // SHIP_NOT_DOCKED
        Berth berth = berth(ship.berthId().orElseThrow());   // old ship still has the berth

        require(cargoOnBoard(shipId).isEmpty(), Reason.CARGO_ON_BOARD);
        double water = berth.depth() + tide.heightMetresAt(time);
        require(water >= ship.draft() + clearanceMetres, Reason.NOT_ENOUGH_WATER);

        Berth vacated = berth.vacated();
        ships.put(shipId, departed);
        berths.put(berth.id(), vacated);
    }
}
