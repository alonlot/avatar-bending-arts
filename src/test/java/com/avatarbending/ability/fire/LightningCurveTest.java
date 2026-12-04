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

    // ---- the body path: in through one arm, through the stomach, out the other ----------------

    @Test
    void theBodyPathEntersAtOneHandRunsThroughTheStomachAndLeavesAtTheOtherHand() {
        double[][] path = LightningCurve.bodyPath();
        assertTrue(path.length >= 7, "an arm, the stomach and the other arm need points");
        double[] in = path[0];
        double[] out = path[path.length - 1];
        assertTrue(in[0] < -0.1 && out[0] > 0.1, "in on the right side, out on the left");
        assertEquals(in[1], out[1], 1e-9, "both fingertips at the same height");
        assertEquals(in[2], out[2], 1e-9, "and the same reach in front");
        assertTrue(in[2] > 0.4, "the fingertips are held out in front of the body");
        int lowest = 0;
        for (int i = 0; i < path.length; i++) if (path[i][1] < path[lowest][1]) lowest = i;
        assertEquals(path.length / 2, lowest, "the stomach is the middle and the lowest point");
        assertEquals(0.0, path[lowest][0], 1e-9, "on the centre line");
        assertTrue(path[lowest][1] > 0.6 && path[lowest][1] < 1.1, "at stomach height");
    }

    @Test
    void theBodyPathIsLeftRightSymmetricAndMovesDownThenUp() {
        double[][] path = LightningCurve.bodyPath();
        int n = path.length;
        for (int i = 0; i < n; i++) {
            double[] a = path[i];
            double[] b = path[n - 1 - i];
            assertEquals(-a[0], b[0], 1e-9, "mirrored sideways at " + i);
            assertEquals(a[1], b[1], 1e-9, "same height at " + i);
            assertEquals(a[2], b[2], 1e-9, "same depth at " + i);
        }
        // From the elbow in, the charge heads down to the stomach and then back up.
        for (int i = 2; i < n / 2; i++) assertTrue(path[i + 1][1] < path[i][1], "descending at " + i);
        for (int i = n / 2; i < n - 3; i++) assertTrue(path[i + 1][1] > path[i][1], "ascending at " + i);
    }

    @Test
    void theBodyPathTurnsWithTheBendersYaw() {
        double[] in = LightningCurve.bodyPath()[0];
        double[] facingSouth = LightningCurve.toWorld(in, 10, 64, 20, 0f);   // +Z; the left is +X
        assertEquals(10 + in[0], facingSouth[0], 1e-9);
        assertEquals(64 + in[1], facingSouth[1], 1e-9);
        assertEquals(20 + in[2], facingSouth[2], 1e-9);
        double[] facingWest = LightningCurve.toWorld(in, 10, 64, 20, 90f);  // -X; the left is +Z
        assertEquals(10 - in[2], facingWest[0], 1e-9);
        assertEquals(20 + in[0], facingWest[2], 1e-9);
    }

    @Test
    void theArcLastsLongEnoughToBeSeen() {
        assertTrue(LightningCurve.ARC_TICKS >= 10, "at least half a second");
        assertTrue(LightningCurve.ARC_TICKS <= LightningCurve.STANCE_TICKS);
    }

    @Test
    void theOutBoltIsDelayedTwelveToSixteenTicksAndTheArcFillsTheDelay() {
        assertTrue(LightningCurve.REDIRECT_DELAY_TICKS >= 12 && LightningCurve.REDIRECT_DELAY_TICKS <= 16);
        assertEquals(LightningCurve.REDIRECT_DELAY_TICKS, LightningCurve.ARC_TICKS);
        assertTrue(LightningCurve.ARC_TRAVEL_TICKS < LightningCurve.ARC_TICKS, "the arc is complete before the bolt leaves");
        assertTrue(LightningCurve.LUNGE_START_TICKS > LightningCurve.FOLD_TICKS && LightningCurve.LUNGE_START_TICKS < LightningCurve.LUNGE_TICKS);
        assertTrue(LightningCurve.REDIRECT_DELAY_TICKS < LightningCurve.STANCE_TICKS);
    }

    @Test
    void theRedirectPathFollowsTheMovingArmsFromTheCatchToTheLunge() {
        double[][] start = LightningCurve.redirectPath(0), end = LightningCurve.redirectPath(LightningCurve.LUNGE_TICKS);
        assertEquals(9, start.length);
        assertTrue(start[0][0] < -0.9, "the catch hand is out to the right side at the catch: " + start[0][0]);
        assertTrue(end[0][0] > -0.5 && end[0][2] > 0.3, "folded to the stomach in front by the lunge");
        assertTrue(end[8][2] > 0.65 && Math.abs(end[8][1] - 1.38) < 0.1, "the out hand reaches straight forward at shoulder height");
        assertTrue(start[8][2] < 0.3 || start[8][1] < 1.0, "the out hand starts back and low");
        for (int t = 0; t <= LightningCurve.LUNGE_TICKS; t++) {
            double[][] p = LightningCurve.redirectPath(t);
            assertEquals(0.9, p[4][1], 1e-9, "the stomach is fixed");
            for (int i = 0; i + 1 < p.length; i++) {
                double d = Math.sqrt(Math.pow(p[i][0] - p[i + 1][0], 2) + Math.pow(p[i][1] - p[i + 1][1], 2) + Math.pow(p[i][2] - p[i + 1][2], 2));
                assertTrue(d < 1.0, "no segment longer than an arm, t=" + t + " i=" + i + " d=" + d);
            }
        }
        double[] tip = LightningCurve.armTip(true, new LightningCurve.ArmAngles(-90, 0));
        assertEquals(0.8, tip[2], 1e-9, "an arm at pitch -90 points straight forward");
        assertEquals(1.38, tip[1], 1e-9);
    }
}
