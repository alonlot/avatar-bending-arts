package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Spec #4 caveat: "the shield needs compression or it fails" - and the ward geometry. */
class ShieldMathTest {
    @Test
    void onlyACompressedShieldDeflects() {
        assertFalse(ShieldMath.deflects(0f));
        assertFalse(ShieldMath.deflects(ShieldMath.MIN_COMPRESSION - 0.01f));
        assertTrue(ShieldMath.deflects(ShieldMath.MIN_COMPRESSION));
        assertTrue(ShieldMath.deflects(1f));
    }

    @Test
    void anUncompressedShieldBarelySlowsAProjectile() {
        assertTrue(ShieldMath.slowFactor(0f) >= 0.85, "a tap blocks little");
        assertTrue(ShieldMath.slowFactor(0.4f) < ShieldMath.slowFactor(0f), "more compression, more slowing");
        assertTrue(ShieldMath.slowFactor(Float.NaN) >= 0.85, "a corrupt compression is a tap");
    }

    @Test
    void theHoldSustainsAndWidensTheDisc() {
        assertEquals(ShieldMath.DISC_BASE_LIFE, ShieldMath.discLifeTicks(0f));
        assertEquals(ShieldMath.DISC_BASE_LIFE + ShieldMath.DISC_HOLD_LIFE, ShieldMath.discLifeTicks(1f));
        assertTrue(ShieldMath.discRadius(1f, 1f) > ShieldMath.discRadius(0f, 1f));
        assertTrue(ShieldMath.ringsRadius(3) > ShieldMath.ringsRadius(1));
    }

    @Test
    void ringsRadiusExactValues() {
        assertEquals(1.45, ShieldMath.ringsRadius(1), 1e-9);
        assertEquals(1.70, ShieldMath.ringsRadius(2), 1e-9);
        assertEquals(1.95, ShieldMath.ringsRadius(3), 1e-9);
        assertEquals(1.45, ShieldMath.ringsRadius(0), 1e-9, "fewer than one ring counts as one");
        assertEquals(1.45, ShieldMath.ringsRadius(-7), 1e-9);
        assertEquals(1.95, ShieldMath.ringsRadius(9), 1e-9, "more than three counts as three");
    }

    @Test
    void segmentSphereIntersection() {
        assertTrue(ShieldMath.segmentHitsSphere(0, 0, -5, 0, 0, 5, 0, 0, 0, 1));
        assertFalse(ShieldMath.segmentHitsSphere(3, 0, -5, 3, 0, 5, 0, 0, 0, 1));
        assertTrue(ShieldMath.segmentHitsSphere(0.5, 0, 0, 0.6, 0, 0, 0, 0, 0, 1), "a segment inside the sphere");
        assertFalse(ShieldMath.segmentHitsSphere(0, 0, -5, 0, 0, -3, 0, 0, 0, 1), "stops short");
    }

    @Test
    void sphereEntryIsWhereTheSegmentFirstMeetsTheShell() {
        assertEquals(0.4, ShieldMath.sphereEntry(0, 0, -5, 0, 0, 5, 0, 0, 0, 1), 1e-9);
        assertEquals(0.0, ShieldMath.sphereEntry(0, 0, 0.5, 0, 0, 5, 0, 0, 0, 1), 1e-9, "already inside");
        assertEquals(-1.0, ShieldMath.sphereEntry(3, 0, -5, 3, 0, 5, 0, 0, 0, 1), 1e-9);
    }

    @Test
    void aDiscIsADiscNotABox() {
        // Disc at the origin facing +Z, radius 1.
        assertTrue(ShieldMath.segmentCrossesDisc(0, 0, 2, 0, 0, -2, 0, 0, 0, 0, 0, 1, 1), "straight through the middle");
        assertTrue(ShieldMath.segmentCrossesDisc(0.6, 0.6, 1, 0.6, 0.6, -1, 0, 0, 0, 0, 0, 1, 1), "inside the rim");
        assertFalse(ShieldMath.segmentCrossesDisc(0.9, 0.9, 1, 0.9, 0.9, -1, 0, 0, 0, 0, 0, 1, 1),
                "the corner of the bounding square is outside a round disc");
        assertFalse(ShieldMath.segmentCrossesDisc(0, 0, 3, 0, 0, 1, 0, 0, 0, 0, 0, 1, 1), "stops short of the plane");
        assertTrue(ShieldMath.segmentCrossesDisc(0, 0, 0.3, 0, 0, 0.2, 0, 0, 0, 0, 0, 1, 1), "inside the slab");
    }

    @Test
    void theParryMirrorsAboutTheFace() {
        double[] r = ShieldMath.reflect(0, 0, -1.2, 0, 0, 1, ShieldMath.DEFLECT_RETURN);
        assertEquals(0.96, r[2], 1e-9, "head-on: sent straight back, slower");
        double[] glance = ShieldMath.reflect(1, 0, -1, 0, 0, 1, 1.0);
        assertEquals(1.0, glance[0], 1e-9, "a glancing blow keeps its sideways run");
        assertEquals(1.0, glance[2], 1e-9);
        assertTrue(ShieldMath.approaches(0, 0, -1, 0, 0, 1));
        assertFalse(ShieldMath.approaches(0, 0, 1, 0, 0, 1), "leaving the shield is not an attack");
    }
}
