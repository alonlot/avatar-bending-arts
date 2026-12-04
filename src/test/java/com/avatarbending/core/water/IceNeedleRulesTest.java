package com.avatarbending.core.water;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class IceNeedleRulesTest {
    private static final double HALF = 0.3, BODY = 1.95;

    @Test
    void sixteenToTwentyTaperedNeedlesInTheShowRanges() {
        List<IceNeedleRules.Needle> n = IceNeedleRules.needles(HALF, BODY);
        assertTrue(n.size() >= 16 && n.size() <= 20);
        for (IceNeedleRules.Needle x : n) {
            assertTrue(x.width() >= 0.15 && x.width() <= 0.30, "width " + x.width());
            assertTrue(x.height() >= 1.6 && x.height() <= 2.5 + 1e-9, "height " + x.height());
            assertTrue(x.leanDeg() >= 5 && x.leanDeg() <= 15, "lean " + x.leanDeg());
            assertEquals(0, x.widthAt(x.height()), 1e-9, "tapers to a point");
        }
    }

    @Test
    void mostNeedlesRiseAboveTheHead() {
        long above = IceNeedleRules.needles(HALF, BODY).stream().filter(x -> x.height() > BODY).count();
        assertTrue(above >= 12, "tall rank above the head: " + above);
    }

    @Test
    void theHeadIsFreeWithItsGap() {
        double clear = IceNeedleRules.minHeadClearance(IceNeedleRules.needles(HALF, BODY), BODY);
        assertTrue(clear >= IceNeedleRules.HEAD_RADIUS + IceNeedleRules.HEAD_GAP - 1e-9, "clearance " + clear);
    }

    @Test
    void sheafStandsOnTheBodyAndFansOutPastTheHead() {
        for (IceNeedleRules.Needle x : IceNeedleRules.needles(HALF, BODY)) {
            assertTrue(x.innerFaceAt(0) >= HALF - 0.05, "stands outside the body");
            double across = 2 * x.radialAt(IceNeedleRules.headBottom(BODY) + 0.25);
            assertTrue(across >= 1.2 && across <= 2.0, "across at head " + across);
        }
    }

    @Test
    void azimuthsSpreadRoundTheCircle() {
        double[] az = IceNeedleRules.needles(HALF, BODY).stream().mapToDouble(IceNeedleRules.Needle::azimuth).sorted().toArray();
        double maxGap = 0;
        for (int i = 0; i < az.length; i++) {
            double next = i + 1 < az.length ? az[i + 1] : az[0] + 2 * Math.PI;
            maxGap = Math.max(maxGap, next - az[i]);
        }
        assertTrue(maxGap < Math.PI / 3, "no wide hole in the sheaf: " + maxGap);
    }

    @Test
    void opaqueWhiteBlueColours() {
        assertEquals(0xE3F2F7, IceNeedleRules.FACE_RGB);
        assertEquals(0xB4D3E7, IceNeedleRules.LINE_RGB);
        assertTrue(IceNeedleRules.ALPHA >= 0.8f && IceNeedleRules.ALPHA <= 0.9f);
    }

    @Test
    void shellReadsSolidWithinTheFreezeBudget() {
        assertTrue(IcePrisonRules.readsAsFastFreeze(IceNeedleRules.solidTicks()));
        for (IceNeedleRules.Needle x : IceNeedleRules.needles(HALF, BODY)) {
            assertEquals(1.0, IceNeedleRules.growth(x, IcePrisonRules.FREEZE_MAX_TICKS, IcePrisonRules.ENCASE_RISE_TICKS), 1e-9);
            assertEquals(0.0, IceNeedleRules.growth(x, 0, IcePrisonRules.ENCASE_RISE_TICKS), 1e-9);
        }
    }

    @Test
    void scalesWithTheBody() {
        double tall = IceNeedleRules.needles(0.3, 2.9).stream().mapToDouble(IceNeedleRules.Needle::height).max().orElse(0);
        double small = IceNeedleRules.needles(0.3, 1.0).stream().mapToDouble(IceNeedleRules.Needle::height).max().orElse(0);
        assertTrue(tall > small);
    }
}
