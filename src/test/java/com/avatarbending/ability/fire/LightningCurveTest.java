package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Lightning's numbers (Fire spec ability 13): the charge curve and the cost/cooldown rules. */
class LightningCurveTest {

    @Test
    void aFullChargeReachesFurtherHitsWiderHarderAndBurnsLongerThanATap() {
        assertTrue(LightningCurve.range(1f) > LightningCurve.range(0f));
        assertTrue(LightningCurve.hitRadius(1f) > LightningCurve.hitRadius(0f));
        assertTrue(LightningCurve.damage(1f) > LightningCurve.damage(0f));
        assertTrue(LightningCurve.igniteSeconds(1f) > LightningCurve.igniteSeconds(0f));
        assertEquals(LightningCurve.TAP_RANGE, LightningCurve.range(0f), 1e-9);
        assertEquals(LightningCurve.CHARGED_RANGE, LightningCurve.range(1f), 1e-9);
        assertEquals(LightningCurve.BASE_DAMAGE, LightningCurve.damage(0f), 1e-6);
        assertEquals(LightningCurve.CHARGED_DAMAGE, LightningCurve.damage(1f), 1e-6);
    }

    @Test
    void theCurvesAreMonotoneInTheCharge() {
        double range = -1;
        float damage = -1, radius = -1;
        for (int i = 0; i <= 20; i++) {
            float c = i / 20f;
            assertTrue(LightningCurve.range(c) >= range);
            assertTrue(LightningCurve.damage(c) >= damage);
            assertTrue(LightningCurve.hitRadius(c) >= radius);
            range = LightningCurve.range(c);
            damage = LightningCurve.damage(c);
            radius = LightningCurve.hitRadius(c);
        }
    }

    @Test
    void everyCurveClampsItsChargeAndTreatsNaNAsATap() {
        for (float bad : new float[] {-5f, Float.NaN, Float.NEGATIVE_INFINITY}) {
            assertEquals(LightningCurve.damage(0f), LightningCurve.damage(bad), 0f, "charge " + bad);
            assertEquals(LightningCurve.range(0f), LightningCurve.range(bad), 0.0, "charge " + bad);
            assertEquals(LightningCurve.hitRadius(0f), LightningCurve.hitRadius(bad), 0f, "charge " + bad);
            assertEquals(LightningCurve.igniteSeconds(0f), LightningCurve.igniteSeconds(bad), "charge " + bad);
        }
        assertEquals(LightningCurve.damage(1f), LightningCurve.damage(7f), 0f);
        assertEquals(LightningCurve.range(1f), LightningCurve.range(Float.POSITIVE_INFINITY), 0.0);
    }

    @Test
    void theBlockIgniteVolumeWidensOnlyPastHalfCharge() {
        assertEquals(0, LightningCurve.blockIgniteRadius(0f));
        assertEquals(0, LightningCurve.blockIgniteRadius(0.5f));
        assertEquals(1, LightningCurve.blockIgniteRadius(0.51f));
        assertEquals(1, LightningCurve.blockIgniteRadius(1f));
    }

    @Test
    void theBoltLivesLongEnoughToFlyItsWholeRange() {
        for (float c : new float[] {0f, 0.5f, 1f}) {
            int life = LightningCurve.lifeTicks(c);
            assertTrue(life * LightningCurve.SPEED >= LightningCurve.range(c),
                    "life " + life + " ticks must cover the range at charge " + c);
            assertTrue(life <= Math.ceil(LightningCurve.range(c) / LightningCurve.SPEED) + 1,
                    "and not much more than that");
        }
    }

    @Test
    void theBoltFitsTheProjectileParamsBounds() {
        // FireProjectileConstruct.Params rejects speed > 8, range > 128, radius > 4, ignite > 60, budget > 125.
        assertTrue(LightningCurve.SPEED > 0 && LightningCurve.SPEED <= 8.0);
        assertTrue(LightningCurve.CHARGED_RANGE <= 128.0 && LightningCurve.REDIRECT_RANGE <= 128.0);
        assertTrue(LightningCurve.CHARGED_HIT_RADIUS <= 4f);
        assertTrue(LightningCurve.igniteSeconds(1f) <= 60);
        assertTrue(LightningCurve.BLOCK_BUDGET <= 125);
    }

    @Test
    void theRedirectionStanceCannotBeKeptUpPermanently() {
        assertTrue(LightningCurve.REDIRECT_COOLDOWN_TICKS >= 2 * LightningCurve.STANCE_TICKS,
                "the stance's cooldown must be at least twice its duration");
        assertTrue(LightningCurve.STANCE_ABSORBS >= 1);
    }

    @Test
    void aRedirectedBoltDealsFixedDamageNotTheIncomingBoltsSoRedirectingCannotAmplify() {
        assertTrue(LightningCurve.REDIRECT_DAMAGE <= LightningCurve.CHARGED_DAMAGE,
                "a redirect must never hit harder than a fully charged bolt");
    }
}
