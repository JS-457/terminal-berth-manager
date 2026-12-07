package com.jsm.terminal.domain;

import java.util.Objects;

/** Thrown when an operation is refused. Carries a {@link Reason} so tests can assert on it. */
public final class TerminalException extends RuntimeException {

    private final Reason reason;

    public TerminalException(Reason reason) {
        super(Objects.requireNonNull(reason, "reason").name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
