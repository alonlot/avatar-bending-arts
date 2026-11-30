package com.avatarbending.primitive.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VfxMathTest {

    @Test
    void boltIsDeterministicPerSeedAndEndsExactlyOnItsTarget() {
        List<BoltPaths.Channel> a = BoltPaths.generate(0, 0, 0, 0, 10, 0, 42L, 4, 0.3, 0.3);
        List<BoltPaths.Channel> b = BoltPaths.generate(0, 0, 0, 0, 10, 0, 42L, 4, 0.3, 0.3);
        List<BoltPaths.Channel> c = BoltPaths.generate(0, 0, 0, 0, 10, 0, 43L, 4, 0.3, 0.3);
        assertEquals(a.size(), b.size());
        assertArrayEquals(a.get(0).points(), b.get(0).points());
        assertFalse(java.util.Arrays.equals(a.get(0).points(), c.get(0).points()), "a new seed crackles into a new shape");
        BoltPaths.Channel main = a.get(0);
        assertEquals(17, main.n(), "2^4 + 1 points");
        assertEquals(1f, main.width());
        double[] p = main.points();
        assertEquals(0, p[0], 1e-12);
        assertEquals(10, p[(main.n() - 1) * 3 + 1], 1e-12);
        boolean jagged = false;
        for (int i = 1; i < main.n() - 1; i++) if (Math.abs(p[i * 3]) > 1e-6 || Math.abs(p[i * 3 + 2]) > 1e-6) jagged = true;
        assertTrue(jagged, "the inner points are displaced sideways");
    }

    @Test
    void boltForksAreThinnerThanTheMainChannel() {
        List<BoltPaths.Channel> bolt = BoltPaths.generate(0, 0, 0, 20, 0, 0, 7L, 5, 0.25, 1.0);
        assertTrue(bolt.size() > 1, "fork chance 1 forks");
        for (int i = 1; i < bolt.size(); i++) {
            assertTrue(bolt.get(i).width() < 1f);
            assertTrue(bolt.get(i).depth() >= 1 && bolt.get(i).depth() <= 2);
        }
    }

    @Test
    void shakeDecaysToRestAndSquaresTrauma() {
        CameraShake shake = new CameraShake(1L);
        shake.add(0.5f);
        assertEquals(0.25f, shake.intensity(), 1e-6);
        shake.add(5f);
        assertEquals(1f, shake.trauma(), "trauma is capped");
        float prev = shake.trauma();
        int ticks = 0;
        while (shake.active() && ticks < 100) {
            shake.tick();
            assertTrue(shake.trauma() <= prev);
            prev = shake.trauma();
            ticks++;
        }
        assertFalse(shake.active());
        assertTrue(ticks <= 20, "a full impact settles within a second, took " + ticks);
        assertEquals(0f, shake.yaw(1.234), 1e-9, "no trauma, no shake");
        shake.add(Float.NaN);
        shake.add(-1f);
        assertFalse(shake.active(), "NaN and negative impulses are ignored");
    }

    @Test
    void shakeAnglesStayWithinTheirLimitsAndAreSmooth() {
        CameraShake shake = new CameraShake(9L);
        shake.add(1f);
        double prev = shake.yaw(0);
        for (int i = 1; i < 200; i++) {
            double t = i / 240.0;
            float y = shake.yaw(t);
            assertTrue(Math.abs(y) <= CameraShake.MAX_YAW_DEGREES + 1e-6);
            assertTrue(Math.abs(shake.pitch(t)) <= CameraShake.MAX_PITCH_DEGREES + 1e-6);
            assertTrue(Math.abs(shake.roll(t)) <= CameraShake.MAX_ROLL_DEGREES + 1e-6);
            assertTrue(Math.abs(y - prev) < 0.6, "no frame-to-frame jump at 240 fps");
            prev = y;
        }
    }

    @Test
    void shakeAttenuatesWithDistance() {
        assertEquals(1f, CameraShake.attenuate(1f, 0, 16), 1e-6);
        assertEquals(0.25f, CameraShake.attenuate(1f, 8, 16), 1e-6);
        assertEquals(0f, CameraShake.attenuate(1f, 16, 16));
        assertEquals(0f, CameraShake.attenuate(1f, 40, 16), "a far cast does not shake the viewer");
        assertEquals(0f, CameraShake.attenuate(1f, 1, 0));
    }

    @Test
    void gaussianAndLinearTapsSumToOne() {
        double[] g = BloomMath.gaussian(4, 1.6);
        double sum = g[0];
        for (int i = 1; i < g.length; i++) sum += 2 * g[i];
        assertEquals(1, sum, 1e-9);
        for (int i = 1; i < g.length; i++) assertTrue(g[i] < g[i - 1], "weights fall off");
        double[][] taps = BloomMath.linearTaps(g);
        assertEquals(3, taps[0].length);
        double tsum = taps[1][0];
        for (int i = 1; i < taps[1].length; i++) tsum += 2 * taps[1][i];
        assertEquals(1, tsum, 1e-9);
        assertTrue(taps[0][1] > 1 && taps[0][1] < 2, "first folded tap lies between texels 1 and 2");
        assertTrue(taps[0][2] > 3 && taps[0][2] < 4);
        assertThrows(IllegalArgumentException.class, () -> BloomMath.linearTaps(BloomMath.gaussian(3, 1)));
    }

    @Test
    void bloomLevelsAndWeights() {
        assertEquals(640, BloomMath.levelSize(1280, 1));
        assertEquals(1, BloomMath.levelSize(3, 4), "never zero");
        for (int n = 1; n <= BloomMath.MAX_LEVELS; n++) {
            float[] w = BloomMath.levelWeights(n);
            assertEquals(n, w.length);
            float s = 0;
            for (float f : w) s += f;
            assertEquals(1f, s, 1e-5);
        }
        assertEquals(BloomMath.MAX_LEVELS, BloomMath.levelWeights(99).length);
    }

    @Test
    void brightPassIsZeroBelowTheKneeAndLinearAbove() {
        assertEquals(0, BloomMath.brightPass(0.1, 0.6, 0.2), 1e-9);
        assertEquals(0.3, BloomMath.brightPass(0.9, 0.6, 0.2), 1e-9);
        double mid = BloomMath.brightPass(0.6, 0.6, 0.2);
        assertTrue(mid > 0 && mid < 0.1, "smooth through the knee");
        assertEquals(0, BloomMath.brightPass(0, 0, 0), 1e-9);
    }

    @Test
    void decalFadesInHoldsAndFadesOut() {
        assertEquals(0f, DecalMath.alpha(-1, 100));
        assertTrue(DecalMath.alpha(0, 100) < 1f);
        assertEquals(1f, DecalMath.alpha(10, 100), 1e-6);
        assertEquals(1f, DecalMath.alpha(65, 100), 1e-6);
        assertTrue(DecalMath.alpha(90, 100) < 0.5f);
        assertEquals(0f, DecalMath.alpha(100, 100));
        assertEquals(1f, DecalMath.glow(0), 1e-6);
        assertEquals(0f, DecalMath.glow(DecalMath.GLOW_TICKS));
        assertTrue(DecalMath.glow(10) > DecalMath.glow(20));
    }

    @Test
    void decalCornersLieOnTheLiftedFace() {
        double[] out = new double[12];
        DecalMath.corners(0.5, 1.0, 0.5, 0, 1, 0, 0.4, 0.7, out);
        for (int i = 0; i < 4; i++) {
            assertEquals(1.0 + DecalMath.LIFT, out[i * 3 + 1], 1e-9);
            double d = Math.hypot(out[i * 3] - 0.5, out[i * 3 + 2] - 0.5);
            assertEquals(0.4 * Math.sqrt(2), d, 1e-9);
        }
    }

    @Test
    void decalTilesClipToBlockCells() {
        List<DecalMath.Tile> one = DecalMath.tiles(0.5, 0.5, 0.3);
        assertEquals(1, one.size(), "a small decal in the middle of a face is one tile");
        List<DecalMath.Tile> four = DecalMath.tiles(1.0, 1.0, 0.6);
        assertEquals(4, four.size(), "a decal on a block corner spans four faces");
        double area = 0;
        for (DecalMath.Tile t : four) area += (t.a1() - t.a0()) * (t.b1() - t.b0());
        assertEquals(1.44, area, 1e-9, "tiles cover the decal exactly once");
        assertTrue(DecalMath.tiles(0, 0, 0).isEmpty());
        float[] uv = new float[2];
        DecalMath.uv(1.0, 1.0, 1.0, 1.0, 0.6, 0.3, uv);
        assertEquals(0.5f, uv[0], 1e-6);
        assertEquals(0.5f, uv[1], 1e-6);
        assertEquals(Math.sqrt(2), DecalMath.coverHalf(1, Math.PI / 4), 1e-9);
    }

    @Test
    void flickerIsBoundedSmoothAndSeeded() {
        double prev = Flicker.noise(0, 5);
        for (int i = 1; i < 1000; i++) {
            double t = i * 0.01;
            double v = Flicker.noise(t, 5);
            assertTrue(v >= -1 && v <= 1);
            assertTrue(Math.abs(v - prev) < 0.1);
            prev = v;
            assertTrue(Math.abs(Flicker.flicker(t, 5)) <= 1.0);
        }
        assertEquals(Flicker.noise(3.3, 1), Flicker.noise(3.3, 1));
        assertNotEquals(Flicker.noise(3.3, 1), Flicker.noise(3.3, 2));
    }
}
