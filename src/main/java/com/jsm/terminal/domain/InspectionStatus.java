package com.jsm.terminal.domain;

/** Whether a cargo item is held. Separate from location so flagged cargo can sit in the yard. */
public enum InspectionStatus {
    CLEAR,
    FLAGGED,
    ACCEPTED,
    REJECTED
}
