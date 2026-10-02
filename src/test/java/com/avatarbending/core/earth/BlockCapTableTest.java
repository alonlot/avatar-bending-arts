package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockCapTableTest {
    @Test
    void configuredCapsOverrideTheAbilityDefault() {
        BlockCapTable t = BlockCapTable.parse(List.of("earth_wall=64", "rock_column=12"));
        assertEquals(64, t.capFor("earth_wall", 32));
        assertEquals(12, t.capFor("rock_column", 32));
        assertEquals(32, t.capFor("earth_wave", 32));
    }

    @Test
    void namespacedEntriesAndLookupsAreEquivalent() {
        BlockCapTable t = BlockCapTable.parse(List.of("avatarbending:earth_wall=8"));
        assertEquals(8, t.capFor("earth_wall", 32));
        assertEquals(8, t.capFor("avatarbending:earth_wall", 32));
    }

    @Test
    void malformedEntriesAreIgnoredAndCapsAreClamped() {
        BlockCapTable t = BlockCapTable.parse(List.of("earth_wall", "=5", "mire=abc", "mire=-3", "earth_wave=999999"));
        assertEquals(20, t.capFor("earth_wall", 20));
        assertEquals(20, t.capFor("mire", 20));
        assertEquals(BlockCapTable.MAX_CAP, t.capFor("earth_wave", 20));
    }

    @Test
    void zeroIsAllowedAndLaterEntriesWin() {
        BlockCapTable t = BlockCapTable.parse(List.of("earth_fists=4", "earth_fists=0"));
        assertEquals(0, t.capFor("earth_fists", 4));
    }

    @Test
    void validatorMatchesTheParser() {
        assertTrue(BlockCapTable.isValidEntry("earth_wall=64"));
        assertFalse(BlockCapTable.isValidEntry("earth_wall"));
        assertFalse(BlockCapTable.isValidEntry("mire=-3"));
        assertFalse(BlockCapTable.isValidEntry(42));
    }
}
