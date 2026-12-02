package com.avatarbending.core.earth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Lavabending's pure rules: the third gate, timings equal to the clips' strike beats, pierce, column, ring. */
class LavabendingRulesTest {

    // ---- the third gate (L-2)
    @Test
    void theGateNeedsBothSeismicSenseAndMetalbending() {
        assertTrue(LavabendingRules.gatePasses(true, true));
        assertFalse(LavabendingRules.gatePasses(true, false), "no metalbending: refused");
        assertFalse(LavabendingRules.gatePasses(false, true), "no seismic sense: refused");
        assertFalse(LavabendingRules.gatePasses(false, false));
        assertEquals(List.of("avatarbending:seismic_sense", "avatarbending:metalbending"), LavabendingRules.GATE_FAMILIES);
    }

    // ---- timings
    @Test
    void theStrikeBeatsAreTheDesignedSeconds() {
        assertEquals(0.9f, LavabendingRules.seconds(LavabendingRules.DISC_STRIKE_TICKS), 1e-6);
        assertEquals(0.5f, LavabendingRules.seconds(LavabendingRules.COLUMN_STRIKE_TICKS), 1e-6);
        assertEquals(1.0f, LavabendingRules.seconds(LavabendingRules.MOAT_STRIKE_TICKS), 1e-6);
        assertEquals(0.6f, LavabendingRules.seconds(LavabendingRules.COOL_STRIKE_TICKS), 1e-6);
        assertEquals(12, LavabendingRules.DISC_SPINUP_TICKS);
        assertTrue(LavabendingRules.DISC_SPINUP_TICKS < LavabendingRules.DISC_STRIKE_TICKS, "spin-up ends before the flick");
    }

    /** Every clip keys a pose exactly at its strike beat (the other half of the timing contract). */
    @Test
    void everyClipKeysItsStrikeBeat() throws IOException {
        assertKeyed("lavabending_release", LavabendingRules.seconds(LavabendingRules.DISC_STRIKE_TICKS));
        assertKeyed("lavabending_column", LavabendingRules.seconds(LavabendingRules.COLUMN_STRIKE_TICKS));
        assertKeyed("lavabending_moat", LavabendingRules.seconds(LavabendingRules.MOAT_STRIKE_TICKS));
        assertKeyed("lavabending_cool", LavabendingRules.seconds(LavabendingRules.COOL_STRIKE_TICKS));
    }

    private static void assertKeyed(String clip, float seconds) throws IOException {
        try (InputStream in = LavabendingRulesTest.class.getResourceAsStream(
                "/assets/avatarbending/player_animation/" + clip + ".json")) {
            assertNotNull(in, "missing clip " + clip);
            JsonObject anim = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("animations").getAsJsonObject(clip);
            Set<Double> keys = new HashSet<>();
            for (var bone : anim.getAsJsonObject("bones").entrySet()) {
                for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                    for (String k : channel.getValue().getAsJsonObject().keySet()) keys.add(Double.parseDouble(k));
                }
            }
            assertTrue(keys.stream().anyMatch(k -> Math.abs(k - seconds) < 1e-6),
                    clip + " must key a pose at its strike beat " + seconds + " s, keys " + keys);
        }
    }

    // ---- disc
    @Test
    void theDiscLivesJustLongEnoughForItsRange() {
        int life = LavabendingRules.discLifeTicks();
        assertTrue(life * LavabendingRules.DISC_SPEED >= LavabendingRules.DISC_RANGE);
        assertTrue((life - 1) * LavabendingRules.DISC_SPEED < LavabendingRules.DISC_RANGE);
    }

    @Test
    void theDiscBurnsThroughThreeBurnableBlocksAndStopsOnAnythingElse() {
        for (int pierced = 0; pierced < LavabendingRules.PIERCE_LIMIT; pierced++) {
            assertFalse(LavabendingRules.discStops(true, false, pierced, true), "burns block #" + (pierced + 1));
        }
        assertTrue(LavabendingRules.discStops(true, false, LavabendingRules.PIERCE_LIMIT, true), "the fourth stops it");
        assertTrue(LavabendingRules.discStops(false, false, 0, true), "stone is not burnable");
        assertTrue(LavabendingRules.discStops(true, true, 0, true), "netherite always stops it");
        assertTrue(LavabendingRules.discStops(true, false, 0, false), "no griefing / protected / capped: it stops");
    }

    // ---- column
    @Test
    void theColumnIsTwoPlusThreeTimesChargeClampedToTwoToFive() {
        assertEquals(2.0, LavabendingRules.columnHeight(0f), 1e-9);
        assertEquals(3.5, LavabendingRules.columnHeight(0.5f), 1e-9);
        assertEquals(5.0, LavabendingRules.columnHeight(1f), 1e-9);
        assertEquals(5.0, LavabendingRules.columnHeight(7f), 1e-9, "over-charge clamps");
        assertEquals(2.0, LavabendingRules.columnHeight(-1f), 1e-9);
        assertEquals(2.0, LavabendingRules.columnHeight(Float.NaN), 1e-9);
    }

    @Test
    void theColumnPhasesAddUp() {
        assertEquals(60, LavabendingRules.COLUMN_LIFE_TICKS);
        assertEquals(20, LavabendingRules.COLUMN_COOLING_TICKS);
        assertEquals(10, LavabendingRules.COLUMN_CRUST_TICKS);
        assertEquals(0, LavabendingRules.COLUMN_LIFE_TICKS % LavabendingRules.COLUMN_DAMAGE_INTERVAL);
    }

    // ---- moat
    @Test
    void theRingIsEveryColumnWhoseCentreIsBetweenTwoAndAHalfAndThreeAndAHalfBlocksOut() {
        double px = 10.5, pz = 20.5;
        List<int[]> ring = LavabendingRules.ringCells(px, pz);
        assertFalse(ring.isEmpty());
        Set<Long> seen = new HashSet<>();
        for (int[] c : ring) {
            double d = Math.hypot(c[0] + 0.5 - px, c[1] + 0.5 - pz);
            assertTrue(d >= 2.5 && d <= 3.5, "cell " + c[0] + "," + c[1] + " at " + d);
            assertTrue(seen.add(((long) c[0] << 32) ^ (c[1] & 0xffffffffL)), "no cell twice");
        }
        // every qualifying column is there (brute force over a wide box)
        int expected = 0;
        for (int x = 0; x <= 21; x++) for (int z = 10; z <= 31; z++) {
            double d = Math.hypot(x + 0.5 - px, z + 0.5 - pz);
            if (d >= 2.5 && d <= 3.5) expected++;
        }
        assertEquals(expected, ring.size());
        // from a block centre: (+-3,0) (0,+-3) and the (+-2,+-2) diagonals at 2.83 are in; the caster's own column and the next ring are out
        assertTrue(seen.contains(((long) 13 << 32) ^ (20 & 0xffffffffL)));
        assertFalse(seen.contains(((long) 10 << 32) ^ (20 & 0xffffffffL)));
    }

    @Test
    void theRippleSpreadsTheCellsOverTenTicksInOrder() {
        int n = 24;
        int last = -1;
        for (int i = 0; i < n; i++) {
            int t = LavabendingRules.rippleTick(i, n);
            assertTrue(t >= last, "monotonic");
            assertTrue(t >= 0 && t < LavabendingRules.MOAT_RIPPLE_TICKS);
            last = t;
        }
        assertEquals(0, LavabendingRules.rippleTick(0, n));
        assertEquals(LavabendingRules.MOAT_RIPPLE_TICKS - 1, LavabendingRules.rippleTick(n - 1, n));
        assertEquals(0, LavabendingRules.rippleTick(0, 0));
    }

    @Test
    void feetInACellMeansTheSameColumnAndAtOrJustAboveTheFloorOfTheCell() {
        assertTrue(LavabendingRules.feetInCell(5.5, 4.0, 7.2, 5, 4, 7));
        assertTrue(LavabendingRules.feetInCell(5.5, 4.9, 7.2, 5, 4, 7), "floating in lava");
        assertFalse(LavabendingRules.feetInCell(5.5, 5.0, 7.2, 5, 4, 7), "standing on the ground beside it");
        assertFalse(LavabendingRules.feetInCell(6.5, 4.0, 7.2, 5, 4, 7), "next column");
    }

    @Test
    void theMoatLastsTenSecondsAndBurnsAtTheDesignedRate() {
        assertEquals(200, LavabendingRules.MOAT_LIFE_TICKS);
        assertEquals(2, LavabendingRules.MOAT_SLOW_AMPLIFIER, "slowness III");
        assertEquals(20, LavabendingRules.MOAT_SLOW_TICKS);
    }

    // ---- cool to stone
    @Test
    void coolToStoneBudgets() {
        assertEquals(8.0, LavabendingRules.COOL_RADIUS);
        assertEquals(6.0, LavabendingRules.COOL_BLOCK_RADIUS);
        assertEquals(12, LavabendingRules.COOL_MAX_BLOCK_EDITS);
        assertEquals(60, LavabendingRules.COOL_LOCK_TICKS, "3 s");
        assertTrue(LavabendingRules.coolsToStone(true), "a source becomes stone");
        assertFalse(LavabendingRules.coolsToStone(false), "flowing lava becomes cobblestone");
    }
}
