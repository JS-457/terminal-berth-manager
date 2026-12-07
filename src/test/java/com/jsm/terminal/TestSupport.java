package com.jsm.terminal;

import com.jsm.terminal.domain.Reason;
import com.jsm.terminal.domain.TerminalException;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Shared test helper: assert an operation is refused for one specific reason. */
public final class TestSupport {

    private TestSupport() {
    }

    public static void assertReason(Reason expected, Executable action) {
        TerminalException ex = assertThrows(TerminalException.class, action);
        assertEquals(expected, ex.reason());
    }
}
