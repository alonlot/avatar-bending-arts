package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TimedFlagsTest {

    @Test
    void aFlagIsActiveUntilItsTick() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        f.set(EarthStatus.ROCK_SHOES, 100);
        assertTrue(f.active(EarthStatus.ROCK_SHOES, 99));
        assertFalse(f.active(EarthStatus.ROCK_SHOES, 100));
        assertFalse(f.active(EarthStatus.MAGNETIZATION, 0));
    }

    @Test
    void expiredListsOnlyFinishedFlags() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        f.set(EarthStatus.ROCK_SHOES, 10);
        f.set(EarthStatus.SEISMIC_SENSE, Long.MAX_VALUE);
        assertEquals(List.of(EarthStatus.ROCK_SHOES), f.expired(10));
        assertEquals(List.of(EarthStatus.SEISMIC_SENSE), f.active(10));
    }

    @Test
    void clearReportsWhetherSomethingWasSet() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        assertFalse(f.clear(EarthStatus.EARTH_ARMOR));
        f.set(EarthStatus.EARTH_ARMOR, 5);
        assertTrue(f.clear(EarthStatus.EARTH_ARMOR));
        assertTrue(f.isEmpty());
    }

    @Test
    void keysListsEverythingSetExpiredOrNot() {
        TimedFlags<EarthStatus> f = new TimedFlags<>(EarthStatus.class);
        f.set(EarthStatus.ROCK_SHOES, 1);
        f.set(EarthStatus.METEOR_FALL, 50);
        assertEquals(List.of(EarthStatus.ROCK_SHOES, EarthStatus.METEOR_FALL), f.keys());
    }

    @Test
    void everyLaterStatusIsAlreadyDeclaredAndMasksRoundTrip() {
        // Tasks 14, 16, 18 and 19 register behaviours for these; they must never edit the enum.
        for (String name : List.of("SEISMIC_SENSE", "DUST_STEPPING", "SUMMON_THE_STORM", "EARTH_ARMOR",
                "EARTH_TUNNELING", "METEOR_FALL", "METAL_ARMOR", "LINE_SKATING")) {
            assertNotNull(EarthStatus.valueOf(name));
        }
        int mask = EarthStatus.ROCK_SHOES.bit() | EarthStatus.LINE_SKATING.bit();
        assertTrue(EarthStatus.ROCK_SHOES.in(mask));
        assertTrue(EarthStatus.LINE_SKATING.in(mask));
        assertFalse(EarthStatus.MAGNETIZATION.in(mask));
        assertEquals(mask, EarthStatus.clampMask(mask | (1 << 30)));
    }
}
