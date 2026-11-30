package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterBulletRules.Input;
import com.avatarbending.core.water.WaterBulletRules.Shot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterBulletRulesTest {
    @Test
    void eachInputMakesItsShot() {
        assertEquals(Shot.BULLET, WaterBulletRules.shotFor(Input.L, false, false));
        assertEquals(Shot.BLAST, WaterBulletRules.shotFor(Input.L, false, true), "hold L is the blast");
        assertEquals(Shot.ICE_SLUG, WaterBulletRules.shotFor(Input.R, false, false), "R throws it frozen");
        assertEquals(Shot.ICE_SLUG, WaterBulletRules.shotFor(Input.R, false, true));
        assertEquals(Shot.SNOWBALL, WaterBulletRules.shotFor(Input.SHIFT, true, true));
    }

    @Test
    void aHeldIceBolusIsAlwaysThrownAsIce() {
        assertEquals(Shot.ICE_SLUG, WaterBulletRules.shotFor(Input.L, true, false));
        assertEquals(Shot.ICE_SLUG, WaterBulletRules.shotFor(Input.L, true, true));
        assertTrue(Shot.ICE_SLUG.ice() && Shot.SNOWBALL.ice());
        assertFalse(Shot.BULLET.ice() || Shot.BLAST.ice());
    }

    @Test
    void sizeComesFromTheHeldMassOrOneDrawnBlock() {
        assertEquals(1.25f, WaterBulletRules.size(Shot.BULLET, 1.25f, 1f), 1e-6f);
        assertEquals(WaterBulletRules.DRAWN_SIZE, WaterBulletRules.size(Shot.BULLET, Float.NaN, 1f), 1e-6f);
        assertEquals(WaterBulletRules.DRAWN_SIZE * 2f, WaterBulletRules.size(Shot.BULLET, 0f, 2f), 1e-6f,
                "the moon scales a freshly drawn bullet");
        assertEquals(1.25f * WaterBulletRules.BLAST_SCALE, WaterBulletRules.size(Shot.BLAST, 1.25f, 1f), 1e-6f);
        assertEquals(WaterBulletRules.SNOWBALL_SIZE, WaterBulletRules.size(Shot.SNOWBALL, 3f, 2f), 1e-6f);
        assertEquals(WaterBulletRules.MAX_SIZE, WaterBulletRules.size(Shot.BLAST, 3.5f, 1f), 1e-6f);
    }

    @Test
    void biggerMassesHitHarderWithinBounds() {
        assertEquals(1f, WaterBulletRules.massFactor(0.6f), 1e-6f);
        assertTrue(WaterBulletRules.massFactor(2.5f) > WaterBulletRules.massFactor(1.25f));
        assertEquals(1.6f, WaterBulletRules.massFactor(4f), 1e-6f);
        assertEquals(1f, WaterBulletRules.massFactor(Float.NaN), 1e-6f);
    }
}
