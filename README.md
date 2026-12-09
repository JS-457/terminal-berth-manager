# Terminal Berth Manager

A Java simulation of a port terminal: tide-aware docking, cargo unloading and inspection.

A terminal coordinator uses it to answer two questions: **can this ship safely dock, and which of its cargo can leave the yard?**

Final Project Video:
[Final Project Video]([https://google.com](https://youtu.be/G3XukPfqmX0))
---

## Contents

1. [Problem and user](#1-problem-and-user)
2. [Core use cases](#2-core-use-cases)
3. [Domain rules](#3-domain-rules)
4. [Failure behaviour](#4-failure-behaviour)
5. [The variation: tide models](#5-the-variation-tide-models)
6. [Design](#6-design)
7. [Evidence](#7-evidence)
8. [Project structure](#8-project-structure)
9. [Getting started](#9-getting-started)
10. [Out of scope and rejected ideas](#10-out-of-scope-and-rejected-ideas)
11. [Status](#11-status)

---

## 1. Problem and user

**User:** a terminal coordinator.

**Problem:** the coordinator needs to decide whether an arriving ship can safely dock, and which of its cargo can be released from the yard.

Decisions the system makes safer:

- Is there a free berth long enough for this ship?
- Is there enough water at this time (berth depth plus tide height) for this ship's draft?
- Can this cargo leave the terminal, or is it held for inspection?

---

## 2. Core use cases

Ship status moves forward only: `EXPECTED -> ARRIVED -> DOCKED -> DEPARTED`

Cargo has two independent properties, so flagged cargo can wait in the yard:

| Property | Values |
|---|---|
| Location | `ON_SHIP`, `IN_YARD`, `RELEASED` |
| Inspection | `CLEAR`, `FLAGGED`, `ACCEPTED`, `REJECTED` |

The verbs, as `TerminalService` methods:

| Method | Success | Failure (`Reason`) |
|---|---|---|
| `arrive(shipId)` | Ship is `ARRIVED` | `NOT_EXPECTED` |
| `dock(shipId, berthId, time)` | Ship is `DOCKED`, berth occupied | `NOT_ARRIVED`, `BERTH_OCCUPIED`, `TOO_LONG`, `NOT_ENOUGH_WATER` |
| `unload(shipId, cargoId)` | Cargo is `IN_YARD` | `SHIP_NOT_DOCKED`, `CARGO_NOT_ON_SHIP` |
| `flag(cargoId, reason)` | Cargo is `FLAGGED`, reason stored | `BLANK_REASON`, `ALREADY_FLAGGED`, `ALREADY_INSPECTED`, `ALREADY_RELEASED` |
| `inspect(cargoId, result)` | `FLAGGED` becomes `ACCEPTED` or `REJECTED` | `NOT_FLAGGED` |
| `release(cargoId)` | Cargo is `RELEASED` | `NOT_IN_YARD`, `CARGO_HELD` (flagged or rejected) |
| `depart(shipId, time)` | Ship is `DEPARTED`, berth free | `SHIP_NOT_DOCKED`, `CARGO_ON_BOARD`, `NOT_ENOUGH_WATER` |

Unknown ids are refused with `UNKNOWN_ID`, and registering an id twice with `DUPLICATE_ID`.

---

## 3. Domain rules

| # | Rule | Kind | Owner |
|---|---|---|---|
| 1 | A berth has at most one occupant; a docked ship has exactly one berth | State | `Berth`, `Ship` |
| 2 | A docked ship's length is at most its berth's max length | State | `TerminalService` |
| 3 | `dock` and `depart` need berth depth + tide height >= ship draft + clearance at that time | Precondition | `TerminalService` |
| 4 | Cargo is unloaded only while its ship is `DOCKED` | Precondition | `TerminalService` |
| 5 | A ship departs only with no cargo on board | Precondition | `TerminalService` |
| 6 | Released cargo is always `CLEAR` or `ACCEPTED` | State | `Cargo` |
| 7 | Each cargo item is in exactly one location | State | `Cargo` |
| 8 | Ship status only moves forward | Transition | `Ship` |
| 9 | Lengths, drafts, depths and weights are positive | State | constructors |
| 10 | Returned collections cannot be modified from outside | Encapsulation | `TerminalService` |

Decisions behind the rules:

- Tide is checked at the moment of `dock` and `depart`. A docked ship may sit through low tide.
- Departure needs all cargo off the ship. Flagged cargo may wait in the yard.
- A berth is either occupied or free. There are no time-window reservations.
- A deep ship must wait for water, while a shallow ship may dock at any tide.

---

## 4. Failure behaviour

| Kind of failure | Example | Handling |
|---|---|---|
| Invalid input | Blank id, non-positive length, blank flag reason | Refused with `INVALID_ARGUMENT` or `BLANK_REASON` |
| Conflict | Berth occupied, wrong status | Refused with a named `Reason` |
| Unavailable resource | Not enough water, berth too short | Refused with a named `Reason` |

Every refusal is a `TerminalException` carrying a `Reason`, so tests assert on the exact cause.

**All preconditions are checked before anything changes**, so a refused operation leaves every ship, berth and cargo item exactly as it was. `dock` checks, in order: ship `ARRIVED`, berth free, ship fits berth length, enough water. Only then does it replace the ship and berth together.

---

## 5. The variation: tide models

Tide height depends on time and can be calculated in two ways. `TideModel` hides that choice, so `dock` and `depart` only ask for the height at a time and never change when the calculation does.

```java
@FunctionalInterface
public interface TideModel {
    double heightMetresAt(Instant time);
}
```

| Implementation | How it works |
|---|---|
| `TableTideModel` | Looks up heights from a table of known times, interpolating linearly between entries. Refuses a time outside the table. Copies the table it is given. |
| `SinusoidalTideModel` | `height = mean + amplitude * cos(2π (t - referenceHighTide) / period)` |

Notes on the sinusoidal model:

- `amplitude` is half the distance between high and low tide. `mean` is the water level the wave swings around, so a mean of 3.0 and an amplitude of 2.0 gives a high tide of 5.0 and a low tide of 1.0.
- High to high is 12 h 25 min, because the Earth has to catch up with the Moon. High to low is half of that, 6 h 12.5 min.
- It assumes two similar tides per lunar day. Not every coast behaves this way.

Tests pass a lambda such as `time -> 1.5` as a fake tide, so they never depend on the clock or the sine calculation.

---

## 6. Design

### Class diagram

![Class diagram of terminal-berth-manager](main.png)

Relation of each class:

- **Enums.** `ShipStatus`, `CargoLocation`, `InspectionStatus`, `InspectionResult` and `Reason` are plain value types. `TerminalException` holds exactly one `Reason`.
- **Domain classes.** `Ship`, `Berth` and `Cargo` have private constructors. They are created through `expected`, `free` and `onShip`, or, for `Ship` and `Cargo`, through a nested `Builder`. Private `require(...)` helpers do the validation and throw `TerminalException`, and private helpers such as `withStatus` and `copy` build the changed copy that each transition returns.
- **`TerminalService`.** It holds many ships, berths and cargo items (the `*` links) and one `TideModel`. Its public surface is the verbs and the snapshot getters.
- **Tide models.** `TideModel` is the interface. `SinusoidalTideModel` and `TableTideModel` implement it (the green dashed arrows), and `TerminalService` depends only on the interface.
- **`App`.** A small demo that creates a service and a tide model and runs the full path. Nothing depends on it.

### Immutable domain objects

`Ship`, `Berth` and `Cargo` are immutable. Every transition returns a new object and leaves the original unchanged:

```java
Ship before = Ship.expected("S1", 200, 9);
Ship after  = before.arrive();   // before is still EXPECTED
```

Constructors validate their arguments, so an invalid object cannot exist. For example, a `DOCKED` ship must have a berth, and `RELEASED` cargo cannot be `FLAGGED`.

### Creation: factories and builders

| Class | Factory | Builder | Why |
|---|---|---|---|
| `Ship` | `Ship.expected(id, length, draft)` | Yes | Tests need ships in other valid states |
| `Cargo` | `Cargo.onShip(id, shipId, weightKg)` | Yes | Tests need cargo in other valid states |
| `Berth` | `Berth.free(id, maxLength, depth)` | No | Three fields do not justify one |
| `TableTideModel` | `TableTideModel.of(map)` | No | Makes a defensive copy |

### Who owns which rule

| Class | Owns |
|---|---|
| `Ship` | Status transitions, length, draft, berth link |
| `Berth` | Occupancy, max length, depth |
| `Cargo` | Location and inspection transitions |
| `TerminalService` | Rules that involve more than one object: `dock`, `unload`, `depart` |
| `TideModel` | Water height only |

Rules about one object live in that object, so they hold wherever the object is used. The service holds only the rules that need several objects, which keeps it from becoming a god class.

### How the service holds state

Because the domain objects are immutable, they go stale after each transition. `TerminalService` is the only holder of current state. It keeps the latest instance per id, so callers refer to things by id and read back immutable snapshots. `cargoOnBoard(shipId)` returns an unmodifiable list.

### Packages

`domain` does not import from `service` or `tide`. `service` depends on `domain` and the `TideModel` interface. Nothing depends on `service`.

---

## 7. Evidence

Each behaviour is proven by a test written as: do this, then check that. The helper `assertReason(Reason.X, () -> ...)` asserts the exact refusal.

Water rule in the service tests: ship draft 9, berth depth 8, clearance 0.5, so docking needs a tide of at least 1.5.

### Representative tests

| Behaviour | Test | Observable state |
|---|---|---|
| Dock | Tide 2.0 | Ship `DOCKED`, berth occupied |
| Dock, boundary | Tide exactly 1.5 | Still docks |
| Dock, too shallow | Tide 1.4 | `NOT_ENOUGH_WATER`; ship still `ARRIVED`, berth still free |
| Dock, occupied | Second ship to a taken berth | `BERTH_OCCUPIED`; first ship still `DOCKED`, second still `ARRIVED` |
| Dock, too long | Length 300, berth max 250 | `TOO_LONG`; nothing changed |
| Unload | Ship `DOCKED` | Cargo `IN_YARD`, no longer on board |
| Unload, ship not docked | Ship only `ARRIVED` | `SHIP_NOT_DOCKED`; cargo still `ON_SHIP` |
| Flag | Reason given | `FLAGGED`, reason stored |
| Flag, blank reason | Reason is blank | `BLANK_REASON`; cargo still `CLEAR` |
| Inspect | Flagged cargo | `ACCEPTED` or `REJECTED` |
| Inspect, not flagged | Clear cargo | `NOT_FLAGGED`; status unchanged |
| Release | Clear cargo in the yard | `RELEASED` |
| Release, held | Flagged or rejected cargo | `CARGO_HELD`; cargo stays in the yard |
| Depart | All cargo off, enough water | Ship `DEPARTED`, berth free |
| Depart, cargo aboard | Cargo still on board | `CARGO_ON_BOARD`; ship still `DOCKED` |
| Depart, low water | Tide too low | `NOT_ENOUGH_WATER`; ship still `DOCKED`, berth still occupied |
| Full path | arrive, dock, unload, flag, inspect, release, depart | Cargo `RELEASED`, ship `DEPARTED`, berth free |

### Test classes

| Level | Class | What it proves |
|---|---|---|
| Unit | `ShipTest`, `BerthTest`, `CargoTest` | Single-object rules, validation, and that transitions return new objects |
| Unit | `SinusoidalTideModelTest`, `TableTideModelTest` | Heights at known times, the 12 h 25 min period, defensive copy |
| Service | `TerminalServiceDockTest` | Rules 1, 2, 3 |
| Service | `TerminalServiceUnloadTest` | Rules 4, 7 |
| Service | `TerminalServiceCargoRulesTest` | Flag, inspect and release through the service; rule 6 |
| Service | `TerminalServiceDepartTest` | Rules 3, 5 |
| Service | `TerminalServiceEncapsulationTest` | Rule 10, registration errors |
| Integration | `TerminalServiceIntegrationTest` | The whole path in one scenario |

### Invariant coverage

| Rule | Protecting tests |
|---|---|
| 1 One occupant per berth | `BerthTest.secondOccupantIsRefusedAndFirstStays`, `TerminalServiceDockTest.refusesOccupiedBerthAndFirstShipStays`, `ShipTest.builderRejectsDockedShipWithoutBerth` |
| 2 Length fits | `TerminalServiceDockTest.refusesShipLongerThanBerthAndChangesNothing` |
| 3 Enough water | `docksAtExactBoundary`, `refusesJustUnderBoundaryAndChangesNothing`, `shallowShipDocksEvenAtLowTide`, `TerminalServiceDepartTest.refusesWhenNotEnoughWaterAndChangesNothing` |
| 4 Unload only when docked | `TerminalServiceUnloadTest.refusesWhenShipIsOnlyArrived` |
| 5 No cargo on departure | `TerminalServiceDepartTest.refusesWhileCargoIsStillOnBoard` |
| 6 Released cargo is clear or accepted | `CargoTest.flaggedCargoCannotBeReleased`, `rejectedCargoCannotBeReleased`, `builderRejectsReleasedFlaggedCargo` |
| 7 One location | One `location` field in `Cargo`; `refusesCargoAlreadyUnloaded` |
| 8 Status moves forward | `ShipTest.statusNeverMovesBackward`, `arriveTwiceIsRefused` |
| 9 Positive values | `rejectsNonPositive*` tests in `ShipTest`, `BerthTest`, `CargoTest` |
| 10 No leaked mutable data | `TerminalServiceEncapsulationTest.returnedCargoListCannotBeModified`, `earlierSnapshotDoesNotChangeWhenStateChanges`, `TableTideModelTest.changingCallersMapAfterwardsDoesNotAffectModel` |

---

## 8. Project structure

```
terminal-berth-manager/
├── pom.xml
├── README.md
└── src/
    ├── main/java/com/jsm/terminal/
    │   ├── domain/
    │   │   ├── Ship.java, ShipStatus.java
    │   │   ├── Berth.java
    │   │   ├── Cargo.java, CargoLocation.java
    │   │   ├── InspectionStatus.java, InspectionResult.java
    │   │   └── Reason.java, TerminalException.java
    │   ├── tide/
    │   │   ├── TideModel.java
    │   │   ├── TableTideModel.java
    │   │   └── SinusoidalTideModel.java
    │   ├── service/
    │   │   └── TerminalService.java
    │   └── App.java              (small demo that runs the full path)
    └── test/java/com/jsm/terminal/
        ├── TestSupport.java
        ├── domain/    ShipTest, BerthTest, CargoTest
        ├── tide/      SinusoidalTideModelTest, TableTideModelTest
        └── service/   Fixtures and the TerminalService*Test classes
```

The test folders mirror the main ones. There are no frameworks: plain Java and JUnit 5.

---

## 9. Getting started

**Requirements:** a JDK that matches `maven.compiler.release` in `pom.xml`, and Maven (IntelliJ bundles its own).

**Run the tests in IntelliJ:** right-click `src/test/java` and choose **Run 'All Tests'**, or open the **Maven** tool window and double-click **Lifecycle > test**.

**Run the tests from a terminal:**

```
mvn test
```

**Generate the Javadoc:** in IntelliJ choose **Tools > Generate JavaDoc...**, or add `maven-javadoc-plugin` to `pom.xml` and run `mvn javadoc:javadoc`. Output goes to `target/site/apidocs/index.html`.

---

## 10. Out of scope and rejected ideas

**Out of scope**

- A GUI
- Live tide data from an API
- Cargo loading and ship capacity
- Berth time-window reservations
- Ship types (`Commercial`, `Cargo`, `Utility`, `Naval`), unless one changes a rule
- Persistence, unless the course requires it. If it does, add a repository interface and test that a failed save does not corrupt the previous file.

**Considered and rejected**

- **Singletons for `Ship`, `Berth` and `Cargo`.** A singleton allows one instance of a class, but the terminal needs many ships, berths and cargo items. Immutability comes from `final` fields and no setters, not from limiting instances.
- **An interface for `TerminalService`.** There is only one implementation. An interface is justified by variation, and `TideModel` is the only variation here.
- **Time-window berth reservations.** They add a lot of rules without adding anything new about Java design.

**Possible later changes**

- Pull the water rule shared by `dock` and `depart` into one small concrete class.
- Add a `whyCannotDock(shipId, berthId, time)` query so the coordinator can ask without changing any state.

---

## 11. Status

- [x] Proposal: problem, verbs, rules, variation, evidence plan
- [x] Maven project and package layout
- [x] Skeleton classes with failing tests
- [x] `Ship`, `Berth`, `Cargo` implemented, unit tests green
- [x] `TerminalService` implemented, service and integration tests green
- [x] `TableTideModel` and `SinusoidalTideModel` implemented
- [x] Javadoc generated
