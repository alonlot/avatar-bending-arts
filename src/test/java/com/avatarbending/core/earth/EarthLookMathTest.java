package com.avatarbending.core.earth;

import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.earth.EarthRamps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthLookMathTest {
    @Test
    void heavierRockShakesHarderAndFurtherUpToTheCaps() {
        float pebble = EarthLookMath.shakeStrength(EarthLookMath.massOfScale(0.3f));
        float chunk = EarthLookMath.shakeStrength(EarthLookMath.massOfScale(0.62f));
        float block = EarthLookMath.shakeStrength(1f);
        assertTrue(pebble < chunk && chunk < block, pebble + " " + chunk + " " + block);
        assertEquals(EarthLookMath.MAX_SHAKE, EarthLookMath.shakeStrength(50f));
        assertTrue(EarthLookMath.shakeRadius(0.1f) < EarthLookMath.shakeRadius(1f));
        assertEquals(EarthLookMath.MAX_SHAKE_RADIUS, EarthLookMath.shakeRadius(99f));
    }

    @Test
    void garbageInputStaysInsideTheSpecLimits() {
        for (float bad : new float[]{Float.NaN, Float.POSITIVE_INFINITY, -3f}) {
            float s = EarthLookMath.shakeStrength(bad);
            assertTrue(s >= EarthLookMath.MIN_SHAKE && s <= 1f, "strength " + s);
            float r = EarthLookMath.shakeRadius(bad);
            assertTrue(r >= 5f && r <= 64f, "radius " + r);
        }
        assertEquals(0f, EarthLookMath.massOfScale(Float.NaN));
    }

    @Test
    void stompShakeGrowsWithPower() {
        assertTrue(EarthLookMath.stompShake(0f) < EarthLookMath.stompShake(1f));
        assertEquals(EarthLookMath.stompShake(1f), EarthLookMath.stompShake(7f));
    }

    @Test
    void grainsGrowWithPowerAndNeverReachZero() {
        assertEquals(10, EarthLookMath.grains(10, 0f));
        assertEquals(20, EarthLookMath.grains(10, 1f));
        assertEquals(1, EarthLookMath.grains(0, 0f));
    }

    @Test
    void dustIsTintedLikeTheBlock() {
        assertSame(VfxRamp.EARTH_STONE, EarthRamps.forMapColour(0x707070)); // stone
        assertSame(VfxRamp.EARTH_DIRT, EarthRamps.forMapColour(0x976D4D));  // dirt
        assertSame(VfxRamp.EARTH_SAND, EarthRamps.forMapColour(0xF7E9A3));  // sand
        assertSame(VfxRamp.EARTH_DARK, EarthRamps.forMapColour(0x4C4C4C));  // deepslate-ish
        assertSame(VfxRamp.EARTH_DARK, EarthRamps.forMapColour(0x191919));
    }

    @Test
    void dustIsHalvedShortLivedSmallAndLow() {
        assertEquals(6, EarthLookMath.dustCount(12));
        assertEquals(1, EarthLookMath.dustCount(1));
        assertEquals(1, EarthLookMath.dustCount(-5));
        // life: about 0.5-0.6 s (10-12 ticks), whatever a caller asks for
        assertEquals(EarthLookMath.MAX_DUST_LIFE_TICKS, EarthLookMath.dustLife(40));
        assertEquals(8, EarthLookMath.dustLife(8));
        assertTrue(EarthLookMath.DUST_LIFE_TICKS >= 10 && EarthLookMath.DUST_LIFE_TICKS <= 12);
        assertTrue(EarthLookMath.MAX_DUST_LIFE_TICKS <= 12);
        assertEquals(EarthLookMath.MAX_DUST_SCALE, EarthLookMath.dustScale(4f));
        assertEquals(0.5f, EarthLookMath.TARGET_CLOUD_FACTOR);
    }

    @Test
    void dustIsNeverBornAboveTheKneeOrBelowTheFloor() {
        double floor = 64.0;
        // a chest-height request (caster's body) is pulled down to below knee height
        assertEquals(floor + EarthLookMath.MAX_DUST_HEIGHT, EarthLookMath.dustHeight(floor + 1.3, floor), 1e-9);
        assertTrue(EarthLookMath.MAX_DUST_HEIGHT <= 0.5);
        assertEquals(floor + 0.2, EarthLookMath.dustHeight(floor + 0.2, floor), 1e-9);
        assertEquals(floor + 0.05, EarthLookMath.dustHeight(floor - 3, floor), 1e-9);
        assertEquals(floor + 0.05, EarthLookMath.dustHeight(Double.NaN, floor), 1e-9);
    }

    @Test
    void aBreakingSlabLeavesHalfTheDustAndItClearsInUnderFourTenthsOfASecond() {
        assertEquals(8, EarthLookMath.slabDust(16));
        assertEquals(1, EarthLookMath.slabDust(1));
        assertEquals(1, EarthLookMath.slabDust(-5));
        assertTrue(EarthLookMath.SLAB_DUST_LIFE_TICKS <= 8, "0.4 s at 20 ticks per second");
        assertTrue(EarthLookMath.SLAB_DUST_LIFE_TICKS <= EarthLookMath.MAX_DUST_LIFE_TICKS);
    }

    @Test
    void aBrokenSlabThrowsThreeOrFourDistinctChunksUpAndOut() {
        assertTrue(EarthLookMath.SLAB_CHUNKS >= 3 && EarthLookMath.SLAB_CHUNKS <= 4);
        double[][] v = EarthLookMath.chunkVelocities(0, 1, EarthLookMath.SLAB_CHUNKS);
        assertEquals(EarthLookMath.SLAB_CHUNKS, v.length);
        for (int i = 0; i < v.length; i++) {
            assertTrue(v[i][1] > 0.2, "every chunk is thrown upward");
            assertTrue(v[i][2] > 0, "and carried on along the slab's travel");
            for (int j = i + 1; j < v.length; j++) {
                assertTrue(Math.abs(v[i][0] - v[j][0]) > 0.05 || Math.abs(v[i][2] - v[j][2]) > 0.05, "chunks " + i + "/" + j + " differ");
            }
        }
        assertEquals(1, EarthLookMath.chunkVelocities(0, 0, 0).length, "at least one chunk, no division by zero");
    }

    @Test
    void skidLineLaysEvenlySpacedPointsFromEndToEnd() {
        double[][] pts = EarthLookMath.skidLine(0, 0, 3, 6, 3);
        assertEquals(4, pts.length);
        assertArrayEquals(new double[]{0, 0}, pts[0], 1e-9);
        assertArrayEquals(new double[]{1, 2}, pts[1], 1e-9);
        assertArrayEquals(new double[]{3, 6}, pts[3], 1e-9);
        assertEquals(2, EarthLookMath.skidLine(1, 1, 2, 2, 0).length, "a count below 1 still gives both ends");
    }
}
