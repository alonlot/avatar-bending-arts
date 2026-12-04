package com.avatarbending.core.water;

import com.avatarbending.ability.water.WaterAnimations;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fight feel 2.2 (water mass flow): whip tip travel, the snap windup, and the held mass coming back. */
class WaterMassFlowRulesTest {

    // ---- whip travel (spec 1.2: 1.5-3 blocks per tick, nothing hit-scan)

    @Test
    void tipSpeedIsInsideTheProjectileRange() {
        assertTrue(WaterWhipRules.TIP_SPEED >= 1.5 && WaterWhipRules.TIP_SPEED <= 3.0, "speed " + WaterWhipRules.TIP_SPEED);
    }

    @Test
    void arrivalTickGrowsWithDistanceAndIsNeverTheStrikeTick() {
        assertEquals(1, WaterWhipRules.arrivalTick(0.0), "even a point blank target waits one tick");
        assertEquals(1, WaterWhipRules.arrivalTick(1.0));
        assertEquals(4, WaterWhipRules.arrivalTick(WaterWhipRules.MIN_REACH), "a tapped 6 block whip: 4 ticks");
        assertEquals(7, WaterWhipRules.arrivalTick(WaterWhipRules.MAX_REACH), "a full 10 block whip: 7 ticks");
        int prev = 0;
        for (double d = 0.5; d <= 12; d += 0.5) {
            int t = WaterWhipRules.arrivalTick(d);
            assertTrue(t >= 1 && t >= prev, "monotonic, got " + t + " at " + d);
            assertTrue(WaterWhipRules.tipFraction(t, d) >= 1.0 - 1e-9, "the tip has arrived on that tick at " + d);
            assertTrue(WaterWhipRules.tipFraction(t - 1, d) < 1.0 || t == 1, "and not a tick before at " + d);
            prev = t;
        }
    }

    @Test
    void tipFractionRunsFromThePalmToTheTip() {
        assertEquals(0.0, WaterWhipRules.tipFraction(0, 8), 1e-9);
        assertEquals(WaterWhipRules.TIP_SPEED / 8.0, WaterWhipRules.tipFraction(1, 8), 1e-9);
        assertEquals(1.0, WaterWhipRules.tipFraction(100, 8), 1e-9);
        assertEquals(0.0, WaterWhipRules.tipFraction(3, 0), 1e-9);
        assertEquals(0.0, WaterWhipRules.tipFraction(Double.NaN, 8), 1e-9);
        assertEquals(1, WaterWhipRules.travelTicks(Double.NaN));
        for (int k = 1; k < 10; k++) {
            assertTrue(WaterWhipRules.tipFraction(k, 9) >= WaterWhipRules.tipFraction(k - 1, 9));
        }
    }

    // ---- the snap (spec 1.1, Light class windup 3-10 ticks)

    @Test
    void theTapWhipStrikesInsideTheLightWindup() {
        int ticks = Math.round(WaterAnimations.strikeSeconds("water_whip") * 20f);
        assertEquals(WaterWhipRules.SNAP_WINDUP_TICKS, ticks);
        assertTrue(ticks >= WaterWhipRules.MIN_LIGHT_WINDUP_TICKS && ticks <= WaterWhipRules.MAX_LIGHT_WINDUP_TICKS,
                "snap windup " + ticks);
    }

    @Test
    void theTwinWhipsSecondRopeStillComesInsideTheClip() {
        // the off hand's rope lashes TWIN_DELAY ticks after the first: both inside the full release clip
        float strike = WaterAnimations.strikeSeconds("water_whip");
        assertTrue(strike * 20 + WaterWhipRules.TWIN_DELAY_TICKS <= 1.4f * 20);
    }

    // ---- the held mass flows from move to move

    @Test
    void aLiquidMassReturnsSmallerAfterAStrike() {
        assertTrue(HeldMassReturnRules.returns(false, false, 1.0f));
        float back = HeldMassReturnRules.returnSize(1.0f);
        assertEquals(1.0f * HeldMassReturnRules.RETURN_FRACTION, back, 1e-6);
        assertTrue(back < 1.0f, "some is spilled");
        assertTrue(HeldMassReturnRules.returnSize(100f) <= HeldMassReturnRules.MAX_RETURN_SIZE, "capped");
    }

    @Test
    void frozenOrSpentWaterDoesNotReturn() {
        assertFalse(HeldMassReturnRules.returns(true, false, 2f), "set as ice");
        assertFalse(HeldMassReturnRules.returns(false, true, 2f), "spent in a big move");
        assertFalse(HeldMassReturnRules.returns(false, false, 0.1f), "too small to keep");
        assertFalse(HeldMassReturnRules.returns(false, false, Float.NaN));
        assertEquals(0f, HeldMassReturnRules.returnSize(-1f));
        assertEquals(0, HeldMassReturnRules.returnVolume(3, 0.1f));
    }

    @Test
    void aSmallestMassCanStrikeTwiceBeforeItIsUsedUp() {
        float size = 0.75f; // one block of source
        int strikes = 0;
        while (HeldMassReturnRules.returnSize(size) > 0f) {
            size = HeldMassReturnRules.returnSize(size);
            strikes++;
            assertTrue(strikes < 10);
        }
        assertTrue(strikes >= 2, "a one block mass strikes at least twice, " + strikes);
    }

    @Test
    void theVolumeComesBackWithTheMassAndStaysInRange() {
        for (int v = 1; v <= 8; v++) {
            int back = HeldMassReturnRules.returnVolume(v, 0.5f + 0.25f * v);
            assertTrue(back >= 1 && back <= v, "volume " + v + " -> " + back);
        }
    }

    @Test
    void theCoilTakesTwentyToFortyTicksAndEndsAtTheHands() {
        assertTrue(HeldMassReturnRules.COIL_TICKS >= HeldMassReturnRules.MIN_COIL_TICKS
                && HeldMassReturnRules.COIL_TICKS <= HeldMassReturnRules.MAX_COIL_TICKS);
        int n = HeldMassReturnRules.COIL_TICKS;
        assertEquals(0.0, HeldMassReturnRules.coilHead(0, n), 1e-9);
        assertEquals(1.0, HeldMassReturnRules.coilHead(n, n), 1e-9);
        assertEquals(1.0, HeldMassReturnRules.coilTail(n, n), 1e-9, "the ribbon has closed up as the mass forms");
        double prevHead = 0, prevTail = 0;
        for (int k = 0; k <= n; k++) {
            double head = HeldMassReturnRules.coilHead(k, n), tail = HeldMassReturnRules.coilTail(k, n);
            assertTrue(head >= prevHead && tail >= prevTail, "both ends move toward the hands");
            assertTrue(tail <= head + 1e-9);
            assertTrue(head - tail <= HeldMassReturnRules.COIL_BODY + 1e-9, "one short ribbon, not the whole way");
            prevHead = head;
            prevTail = tail;
        }
    }
}
