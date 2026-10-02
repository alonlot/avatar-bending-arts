package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * F3 review minors, fixed in F4: ribbon colour ignored the ramp's alpha, and colour was sampled
 * (allocating a float[]) per vertex per frame. The table is now precomputed with alpha included.
 */
class RibbonShadingTest {

    @Test
    void tableCarriesTheRampAlphaSoLightningsShortEnvelopeReachesRibbons() {
        int segments = 24;
        float[] lightning = RibbonShading.colorTable(VfxRamp.LIGHTNING.ramp(), 1f, segments, null);
        float tailAlpha = lightning[3];                       // t=0: caster end / oldest
        float tipAlpha = lightning[segments * 4 + 3];         // t=1: tip / newest
        assertTrue(tailAlpha < 0.3f, "lightning is mostly gone by its tail: " + tailAlpha);
        assertTrue(tipAlpha > 0.85f, "and bright at the head: " + tipAlpha);

        float[] fire = RibbonShading.colorTable(VfxRamp.FIRE.ramp(), 1f, segments, null);
        for (int i = 0; i <= segments; i++) assertTrue(fire[i * 4 + 3] >= 0.8f, "fire stays opaque-ish");
    }

    @Test
    void rgbIsTheRampTimesBrightnessClamped() {
        float[] t = RibbonShading.colorTable(VfxRamp.FIRE.ramp(), 1.5f, 4, null);
        for (int i = 0; i <= 4; i++) {
            float rampT = RibbonShading.rampT(i / 4f);
            float[] rgba = VfxRamp.FIRE.ramp().sample(rampT);
            for (int k = 0; k < 3; k++) assertEquals(Math.min(1f, rgba[k] * 1.5f), t[i * 4 + k], 1e-6f);
            assertEquals(rgba[3], t[i * 4 + 3], 1e-6f, "alpha is not brightened");
        }
        assertEquals(0.55f, RibbonShading.rampT(0f), 1e-6f);
        assertEquals(0.10f, RibbonShading.rampT(1f), 1e-6f);
    }

    @Test
    void reusesAnArrayThatIsLargeEnough() {
        float[] buf = new float[100];
        assertSame(buf, RibbonShading.colorTable(VfxRamp.FIRE.ramp(), 1f, 8, buf));
        float[] small = new float[4];
        assertNotSame(small, RibbonShading.colorTable(VfxRamp.FIRE.ramp(), 1f, 8, small));
    }
}
