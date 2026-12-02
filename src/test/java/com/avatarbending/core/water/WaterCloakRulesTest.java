package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterCloakRulesTest {
    @Test
    void cloakHasTwoArmsOctopusSix() {
        assertEquals(2, WaterCloakRules.tendrils(false));
        assertEquals(6, WaterCloakRules.tendrils(true));
    }

    @Test
    void tendrilsRootOnTheBackInPairsAndTrackTheShouldersNotTheHands() {
        Set<String> roots = new HashSet<>();
        for (int i = 0; i < WaterCloakRules.OCTOPUS_TENDRILS; i++) {
            WaterCloakRules.Point r = WaterCloakRules.root(i);
            assertTrue(r.forward() < 0, "tendril " + i + " roots behind the body (on the back)");
            assertTrue(r.up() > 0.9 && r.up() < 1.6, "tendril " + i + " roots between the lower back and the shoulders");
            assertEquals(WaterCloakRules.side(i), Math.signum(r.right()), 1e-9, "alternate sides");
            roots.add(r.toString());
        }
        assertEquals(6, roots.size(), "six distinct roots");
    }

    @Test
    void idleTipsArchOutOverTheShouldersAndNeverMoveInStep() {
        for (int i = 0; i < 6; i++) {
            WaterCloakRules.Point tip = WaterCloakRules.idleTip(i, 0, true);
            assertTrue(Math.abs(tip.right()) > 0.7, "tip " + i + " reaches out to the side");
            assertTrue(tip.forward() > 0, "tip " + i + " is in front of the shoulders");
        }
        WaterCloakRules.Point a0 = WaterCloakRules.idleTip(0, 10, true), a1 = WaterCloakRules.idleTip(0, 11, true);
        WaterCloakRules.Point b0 = WaterCloakRules.idleTip(2, 10, true), b1 = WaterCloakRules.idleTip(2, 11, true);
        assertFalse(Math.abs((a1.up() - a0.up()) - (b1.up() - b0.up())) < 1e-6, "two tendrils weave on different phases");
    }

    @Test
    void aStrikeShootsOutFastLandsOnceAndRecoils() {
        assertEquals(0, WaterCloakRules.extension(0), 1e-9);
        assertEquals(1, WaterCloakRules.extension(WaterCloakRules.STRIKE_OUT_TICKS), 1e-9);
        assertEquals(0, WaterCloakRules.extension(WaterCloakRules.STRIKE_TICKS), 1e-9);
        double prev = 0;
        for (int t = 1; t <= WaterCloakRules.STRIKE_OUT_TICKS; t++) {
            assertTrue(WaterCloakRules.extension(t) > prev, "monotonic out");
            prev = WaterCloakRules.extension(t);
        }
        int lands = 0;
        for (int t = 0; t <= WaterCloakRules.STRIKE_TICKS; t++) if (WaterCloakRules.landsAt(t)) lands++;
        assertEquals(1, lands);
    }

    @Test
    void octopusStrikesFasterIceReachesFartherAndOnlyTheLiquidCloakGrabs() {
        assertTrue(WaterCloakRules.period(true) < WaterCloakRules.period(false));
        assertTrue(WaterCloakRules.reach(true, true) > WaterCloakRules.reach(true, false));
        assertTrue(WaterCloakRules.damage(false, true) > WaterCloakRules.damage(false, false));
        assertTrue(WaterCloakRules.grabs(false, false));
        assertFalse(WaterCloakRules.grabs(true, false));
        assertFalse(WaterCloakRules.grabs(false, true));
        assertFalse(WaterCloakRules.ready(WaterCloakRules.STRIKE_TICKS - 1, true), "never mid-strike");
        assertTrue(WaterCloakRules.ready(WaterCloakRules.period(true), true));
    }

    @Test
    void theSixFirstStrikesAreStaggered() {
        Set<Integer> starts = new HashSet<>();
        for (int i = 0; i < 6; i++) starts.add(WaterCloakRules.stagger(i, true));
        assertEquals(6, starts.size());
    }

    @Test
    void armsReachOutFromTheShouldersAndLeaveTheHeadClear() {
        for (boolean octopus : new boolean[] {false, true}) {
            for (int i = 0; i < WaterCloakRules.tendrils(octopus); i++) {
                for (int age = 0; age < 200; age += 7) {
                    WaterCloakRules.Point root = WaterCloakRules.root(i);
                    WaterCloakRules.Point tip = WaterCloakRules.idleTip(i, age, octopus);
                    WaterCloakRules.Point ctrl = WaterCloakRules.control(root, tip);
                    for (int k = 0; k <= 8; k++) {
                        double t = k / 8.0;
                        WaterCloakRules.Point a = root.lerp(ctrl, t), b = ctrl.lerp(tip, t), p = a.lerp(b, t);
                        boolean overHead = Math.abs(p.right()) < 0.35 && p.up() > 1.5;
                        assertFalse(overHead, "arm " + i + " passes over the head at t=" + t);
                    }
                }
            }
        }
    }

    @Test
    void octopusTendrilsReachThreeBlocksOutAtThreeHeights() {
        double minReach = Double.MAX_VALUE;
        java.util.Set<Long> heights = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            WaterCloakRules.Point root = WaterCloakRules.root(i), tip = WaterCloakRules.idleTip(i, 0, true);
            double d = Math.sqrt(Math.pow(tip.right() - root.right(), 2) + Math.pow(tip.up() - root.up(), 2)
                    + Math.pow(tip.forward() - root.forward(), 2));
            minReach = Math.min(minReach, d);
            heights.add(Math.round(tip.up() * 2));
        }
        assertTrue(minReach > 2.7, "every tendril reaches out at least 2.7 blocks, got " + minReach);
        assertTrue(heights.size() >= 3, "tendrils are spread over several heights");
    }
}
