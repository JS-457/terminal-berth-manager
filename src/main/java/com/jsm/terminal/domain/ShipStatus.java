package com.jsm.terminal.domain;

/** Ship lifecycle. Only ever moves forward: EXPECTED -> ARRIVED -> DOCKED -> DEPARTED. */
public enum ShipStatus {
    EXPECTED,
    ARRIVED,
    DOCKED,
    DEPARTED
}
