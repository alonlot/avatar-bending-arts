package com.avatarbending.command.air;

import com.avatarbending.core.air.HeadStyle;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** The pure part of /bending air head: HeadStyle.byName falls back to NONE, the command must not. */
class AirCommandTest {
    @Test
    void knownStylesParseInAnyCase() {
        assertEquals(Optional.of(HeadStyle.SHAVED), AirCommand.parseHeadStyle("shaved"));
        assertEquals(Optional.of(HeadStyle.SHAVED), AirCommand.parseHeadStyle("SHAVED"));
        assertEquals(Optional.of(HeadStyle.FOREHEAD), AirCommand.parseHeadStyle("Forehead"));
        assertEquals(Optional.of(HeadStyle.NONE), AirCommand.parseHeadStyle("none"));
    }

    @Test
    void anythingElseIsRefusedRatherThanSilentlyBecomingNone() {
        assertEquals(Optional.empty(), AirCommand.parseHeadStyle("mohawk"));
        assertEquals(Optional.empty(), AirCommand.parseHeadStyle(""));
        assertEquals(Optional.empty(), AirCommand.parseHeadStyle(null));
    }
}
