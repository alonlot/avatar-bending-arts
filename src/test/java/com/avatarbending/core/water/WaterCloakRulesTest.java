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
    void tendrilsRootAtTheSidesTwoOnTheForearmsNeverAcrossTheChest() {
        Set<String> roots = new HashSet<>();
        for (int i = 0; i < WaterCloakRules.OCTOPUS_TENDRILS; i++) {
            WaterCloakRules.Point r = WaterCloakRules.root(i);
            assertTrue(Math.abs(r.right()) >= 0.4, "tendril " + i + " roots at the side of the body");
            assertEquals(WaterCloakRules.side(i), Math.signum(r.right()), 1e-9, "alternate sides");
            assertEquals(i < 2, WaterCloakRules.onForearm(i), "only the first two root on the forearms");
            roots.add(r.toString());
        }
        assertEquals(6, roots.size(), "six distinct roots");
        // forearm roots are at the wrist end of the forearm; shoulder and hip roots are clear of the head
        assertEquals(WaterCloakRules.wrist(-1), WaterCloakRules.root(0));
        assertEquals(WaterCloakRules.wrist(1), WaterCloakRules.root(1));
        assertTrue(WaterCloakRules.root(2).up() > WaterCloakRules.root(4).up(), "shoulders above hips");
    }

    @Test
    void tubesTaperFromPointOneSevenToPointZeroEightWithARoundedEnd() {
        for (int i = 0; i < 6; i++) {
            WaterCloakRules.Path p = WaterCloakRules.tendrilPath(i, WaterCloakRules.idleTip(i, 5, true), true);
            assertEquals(p.points().size(), p.radii().length);
            assertEquals(0.17, p.radii()[0], 1e-9);
            double last = p.radii()[p.radii().length - 2];
            assertEquals(0.08, last, 1e-9, "tip radius before the cap");
            assertTrue(p.radii()[p.radii().length - 1] < 0.04, "rounded cap");
            for (int k = 1; k < p.radii().length - 1; k++) assertTrue(p.radii()[k] <= p.radii()[k - 1] + 1e-12, "tapers");
        }
    }

    @Test
    void liquidTipsCurlInAHalfLoopOfQuarterBlockRadiusIceTipsStayStraight() {
        WaterCloakRules.Point tip = WaterCloakRules.idleTip(3, 0, true);
        WaterCloakRules.Path liquid = WaterCloakRules.tendrilPath(3, tip, true);
        WaterCloakRules.Path ice = WaterCloakRules.tendrilPath(3, tip, false);
        assertTrue(liquid.points().size() > ice.points().size() + 6, "the curl adds points");
        // the curl ends a full diameter (0.5) off the line where it began, having turned back
        java.util.List<WaterCloakRules.Point> pts = liquid.points();
        WaterCloakRules.Point end = pts.get(pts.size() - 2), start = pts.get(pts.size() - 10);
        double d = Math.sqrt(Math.pow(end.right() - start.right(), 2) + Math.pow(end.up() - start.up(), 2)
                + Math.pow(end.forward() - start.forward(), 2));
        assertEquals(2 * WaterCloakRules.CURL_RADIUS, d, 0.08);
        WaterCloakRules.Point iceEnd = ice.points().get(ice.points().size() - 1);
        assertEquals(tip.right(), iceEnd.right(), 1e-9);
        assertEquals(tip.up(), iceEnd.up(), 1e-9);
    }

    @Test
    void forearmTendrilsWindOneAndAHalfTurnsRoundTheForearm() {
        for (int side : new int[] {-1, 1}) {
            int i = side < 0 ? 0 : 1;
            java.util.List<WaterCloakRules.Point> pts =
                    WaterCloakRules.tendrilPath(i, WaterCloakRules.idleTip(i, 0, true), true).points();
            WaterCloakRules.Point e = WaterCloakRules.elbow(side), w = WaterCloakRules.wrist(side);
            double ax = w.right() - e.right(), ay = w.up() - e.up(), az = w.forward() - e.forward();
            double al = Math.sqrt(ax * ax + ay * ay + az * az);
            for (int k = 0; k < 14; k++) {
                WaterCloakRules.Point p = pts.get(k);
                double dx = p.right() - e.right(), dy = p.up() - e.up(), dz = p.forward() - e.forward();
                double along = (dx * ax + dy * ay + dz * az) / al;
                double px = dx - along * ax / al, py = dy - along * ay / al, pz = dz - along * az / al;
                assertEquals(WaterCloakRules.WRAP_RADIUS, Math.sqrt(px * px + py * py + pz * pz), 1e-6, "hugs the forearm");
            }
            // total turning angle between the first and last wrapped points, by accumulated small angles
            WaterCloakRules.Point p0 = pts.get(0);
            double sum = 0;
            double[] last = perp(p0, e, ax / al, ay / al, az / al);
            for (int k = 1; k < 14; k++) {
                double[] cur = perp(pts.get(k), e, ax / al, ay / al, az / al);
                double dot = last[0] * cur[0] + last[1] * cur[1] + last[2] * cur[2];
                sum += Math.acos(Math.max(-1, Math.min(1, dot)));
                last = cur;
            }
            assertEquals(WaterCloakRules.FOREARM_TURNS * 2 * Math.PI, sum, 0.5);
        }
    }

    private static double[] perp(WaterCloakRules.Point p, WaterCloakRules.Point e, double ax, double ay, double az) {
        double dx = p.right() - e.right(), dy = p.up() - e.up(), dz = p.forward() - e.forward();
        double along = dx * ax + dy * ay + dz * az;
        double x = dx - along * ax, y = dy - along * ay, z = dz - along * az;
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / l, y / l, z / l};
    }

    @Test
    void shoulderAndHipArmsNeverSweepAcrossTheFrontOfTheTorso() {
        for (int i = 2; i < 6; i++) {
            for (int age = 0; age < 80; age += 7) {
                java.util.List<WaterCloakRules.Point> pts =
                        WaterCloakRules.tendrilPath(i, WaterCloakRules.idleTip(i, age, true), true).points();
                for (int k = 3; k < pts.size(); k++) {
                    WaterCloakRules.Point p = pts.get(k);
                    boolean beside = Math.abs(p.right()) < 0.9 && p.forward() > -0.35 && p.forward() < 0.6;
                    assertFalse(beside && p.up() > 0.6 && p.up() < 1.7,
                            "tendril " + i + " passes in front of the torso at " + p);
                }
            }
        }
    }

    @Test
    void anArmNeverStrikesAFoeOnTheOtherSide() {
        assertFalse(WaterCloakRules.reaches(0, new WaterCloakRules.Point(1.5, 1, 2)), "left arm, foe on the right");
        assertTrue(WaterCloakRules.reaches(0, new WaterCloakRules.Point(-1.5, 1, 2)));
        assertTrue(WaterCloakRules.reaches(1, new WaterCloakRules.Point(0, 1, 3)), "straight ahead is shared");
    }

    @Test
    void noTendrilPassesThroughTheChestIdleOrStriking() {
        WaterCloakRules.Point[] aims = {new WaterCloakRules.Point(0, 1.2, 3), new WaterCloakRules.Point(1, 1.2, 4),
                new WaterCloakRules.Point(-2, 1.0, 2), new WaterCloakRules.Point(0, 0.6, 3.5)};
        for (int i = 0; i < 6; i++) {
            java.util.List<WaterCloakRules.Point> tips = new java.util.ArrayList<>();
            for (int age = 0; age < 80; age += 7) tips.add(WaterCloakRules.idleTip(i, age, true));
            for (WaterCloakRules.Point a : aims) {
                if (!WaterCloakRules.reaches(i, a)) continue;
                for (double e : new double[] {0.5, 1}) tips.add(WaterCloakRules.idleTip(i, 3, true).lerp(a, e));
            }
            for (WaterCloakRules.Point tip : tips) {
                for (WaterCloakRules.Point p : WaterCloakRules.tendrilPath(i, tip, true).points()) {
                    assertFalse(WaterCloakRules.inChest(p), "tendril " + i + " crosses the chest at " + p + " (tip " + tip + ")");
                }
            }
        }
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
