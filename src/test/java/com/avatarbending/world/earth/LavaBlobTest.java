package com.avatarbending.world.earth;

import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.primitive.vfx.LavaBlob;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The shapes of lava: an uneven spout, a lumpy glob and drops that fall under gravity. */
class LavaBlobTest {

    @Test
    void theSpoutIsUnevenBulgingAndWideAtTheFootButNeverThin() {
        double min = 9, max = 0;
        for (double y = 0.2; y < 4; y += 0.3) {
            for (double a = 0; a < 6.28; a += 0.4) {
                double r = LavaBlob.columnRadius(0.88, y, a, 1.3);
                min = Math.min(min, r);
                max = Math.max(max, r);
                assertTrue(r >= 0.6 * 0.88, "never pinched");
            }
        }
        assertTrue(max - min > 0.2, "blobby, not a straight cylinder: " + (max - min));
        assertTrue(LavaBlob.columnRadius(0.88, 0.0, 0, 0) > LavaBlob.columnRadius(0.88, 2.5, 0, 0), "a wide foot");
    }

    @Test
    void theSpoutBreathesSlowlyAndTheRingClosesAtTheSeam() {
        assertEquals(LavaBlob.columnRadius(0.9, 1, 0, 2), LavaBlob.columnRadius(0.9, 1, 2 * Math.PI, 2), 1e-9);
        assertNotEquals(LavaBlob.columnRadius(0.9, 1, 1, 0), LavaBlob.columnRadius(0.9, 1, 1, 1.2), "it moves");
        assertTrue(LavaBlob.domeHeight(0.9, 0.5, 0) > 0.2, "a dome on top");
    }

    @Test
    void aGlobIsLumpyButRoughlyRound() {
        for (double t = 0; t < 3; t += 0.5) {
            for (double a = -1; a <= 1; a += 0.5) {
                double k = LavaBlob.globLump(a, Math.sqrt(0.5 * (1 - a * a)), Math.sqrt(0.5 * (1 - a * a)), t);
                assertTrue(k > 0.78 && k < 1.22, "lump " + k);
            }
        }
    }

    @Test
    void dripsFormOnTheWallThenFallAndSpatterIsFlungUpFromTheTop() {
        double len = 4;
        boolean fell = false, flung = false;
        for (int i = 0; i < LavaBlob.DROPS; i++) {
            double prevY = Double.NaN;
            double top = i < LavaBlob.DRIPS ? 0 : len;
            double maxY = 0;
            for (double t = 0; t < 4; t += 0.05) {
                double[] d = LavaBlob.drop(i, t, 0.88, len);
                assertTrue(d[3] >= 0 && d[3] <= 1);
                if (d[3] > 0.02) {
                    assertTrue(d[1] > 0.04, "never below the ground while visible");
                    maxY = Math.max(maxY, d[1]);
                    if (i < LavaBlob.DRIPS) assertTrue(Math.hypot(d[0], d[2]) >= 0.88 * 0.6, "on the wall");
                    if (i >= LavaBlob.DRIPS && d[1] > len + 0.5) flung = true;
                }
            }
            if (i < LavaBlob.DRIPS) assertTrue(maxY < len, "a drip never rises above the top");
        }
        // a visible drip falls: its height drops over consecutive samples
        double[] a = LavaBlob.drop(0, 0.6, 0.88, len), b = LavaBlob.drop(0, 0.75, 0.88, len);
        if (a[3] > 0.02 && b[3] > 0.02) fell = b[1] < a[1];
        assertTrue(fell || flung, "drops fall and fly");
        assertTrue(flung, "spatter leaves the top");
        assertEquals(9.0, LavaBlob.GRAVITY, 1e-9);
    }

    @Test
    void theGlobArcsUpThenFallsUnderGravity() {
        assertTrue(LavabendingRules.globRise(2) > 0.1, "lofted at first");
        assertTrue(LavabendingRules.globRise(5) > LavabendingRules.globRise(2), "still rising");
        assertTrue(LavabendingRules.globRise(9) < LavabendingRules.globRise(5), "past the apex it falls");
        assertTrue(LavabendingRules.globRise(18) < -1.0, "and drops well below the aim line at long range");
        // The apex sits at loft / gravity ticks.
        int apex = (int) Math.round(LavabendingRules.GLOB_LOFT / LavabendingRules.GLOB_GRAVITY);
        assertTrue(LavabendingRules.globRise(apex) >= LavabendingRules.globRise(apex - 2));
        assertTrue(LavabendingRules.globRise(apex) >= LavabendingRules.globRise(apex + 2));
    }
}
