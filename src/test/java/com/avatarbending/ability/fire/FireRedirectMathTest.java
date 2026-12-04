package com.avatarbending.ability.fire;

import com.avatarbending.primitive.VfxRamp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Numbers of the flame-shield parry (show p6 7:21.50-7:22.75: catch, swing about 2 body lengths, punch back 1.3x). */
class FireRedirectMathTest {

    @Test
    void theSwingIsAboutTwoBodyLengthsAndHalfASecond() {
        double bodyLengths = FireRedirectMath.arcLength() / 1.8;
        assertTrue(bodyLengths >= 2.0 && bodyLengths <= 3.0, "ribbon length in body lengths: " + bodyLengths);
        assertEquals(0.5, FireRedirectMath.SWING_TICKS / 20.0, 1e-9);
    }

    @Test
    void theSwingStartsAtTheCatchingHandAndWrapsRoundTheBody() {
        double[] start = FireRedirectMath.arcPoint(0);
        assertTrue(start[0] > 0.5 && start[2] > 0.3, "starts front right, at hand height");
        double[] mid = FireRedirectMath.arcPoint(0.5);
        assertTrue(mid[2] < -0.5, "passes behind the body: " + mid[2]);
        double[] end = FireRedirectMath.arcPoint(1);
        assertTrue(end[0] < -0.5 && end[2] > 0.3, "ends front left, ready to punch");
        for (int i = 0; i <= 20; i++) {
            double[] p = FireRedirectMath.arcPoint(i / 20.0);
            assertEquals(FireRedirectMath.ARC_RADIUS, Math.hypot(p[0], p[2]), 1e-9, "stays at one radius round the body");
            assertTrue(p[1] >= 1.0 && p[1] <= 1.8, "stays at chest to head height: " + p[1]);
        }
    }

    @Test
    void theHeadTravelsMonotonicallyAndFinishesOnTheThrowTick() {
        double prev = 0;
        for (int t = 0; t < FireRedirectMath.SWING_TICKS; t++) {
            double h = FireRedirectMath.headFraction(t);
            assertTrue(h > prev, "head advances every tick");
            prev = h;
        }
        assertEquals(1.0, FireRedirectMath.headFraction(FireRedirectMath.SWING_TICKS - 1), 1e-9);
    }

    @Test
    void theReturnedBlastIsLargerAndHarderButBounded() {
        assertEquals(5.2f, FireRedirectMath.blastDamage(4f), 1e-4f);
        assertEquals(0.65f, FireRedirectMath.blastHitRadius(0.5f), 1e-4f);
        assertEquals(FireRedirectMath.MAX_HIT_RADIUS, FireRedirectMath.blastHitRadius(9f), 0f);
        assertEquals(1f, FireRedirectMath.blastPower(1f), 0f);
        assertTrue(FireRedirectMath.blastPower(0f) >= 0.7f);
    }

    @Test
    void theParryWindowIsTheFirstTicksOfTheShieldOnly() {
        assertTrue(FireRedirectMath.inParryWindow(0));
        assertTrue(FireRedirectMath.inParryWindow(FireRedirectMath.PARRY_WINDOW_TICKS - 1));
        assertFalse(FireRedirectMath.inParryWindow(FireRedirectMath.PARRY_WINDOW_TICKS));
        assertFalse(FireRedirectMath.inParryWindow(-1));
    }

    @Test
    void theSwingFrameIsAValidRibbonThatFollowsTheHeadAndTheBlastFlightBuilds() {
        for (int t = 0; t < FireRedirectMath.SWING_TICKS; t++) {
            var spec = FireRedirectVfx.swing(t, VfxRamp.FIRE, p -> new net.minecraft.world.phys.Vec3(p[0], p[1], p[2]));
            assertEquals(2, spec.ribbons().size());
            assertEquals(FireRedirectMath.ARC_SAMPLES, spec.ribbons().get(0).points().size());
        }
        assertFalse(FireRedirectVfx.blastFlight(VfxRamp.BLUE_FIRE).ribbons().isEmpty());
        assertTrue(FireRedirectVfx.BLAST_RADIUS >= 0.85f * FireRedirectMath.SIZE_MULT, "blast heart is 1.3x the fireball's");
    }
}
