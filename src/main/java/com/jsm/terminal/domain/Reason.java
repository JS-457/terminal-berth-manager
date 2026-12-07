package com.jsm.terminal.domain;

/** Named failure reasons. Tests assert on these, so every refusal says exactly why. */
public enum Reason {
    // generic
    INVALID_ARGUMENT,
    UNKNOWN_ID,
    DUPLICATE_ID,

    // ship
    NOT_EXPECTED,
    NOT_ARRIVED,
    SHIP_NOT_DOCKED,

    // berth
    BERTH_OCCUPIED,
    BERTH_NOT_OCCUPIED,
    TOO_LONG,
    NOT_ENOUGH_WATER,

    // cargo
    CARGO_NOT_ON_SHIP,
    CARGO_ON_BOARD,
    BLANK_REASON,
    ALREADY_FLAGGED,
    ALREADY_INSPECTED,
    ALREADY_RELEASED,
    NOT_FLAGGED,
    NOT_IN_YARD,
    CARGO_HELD
}
