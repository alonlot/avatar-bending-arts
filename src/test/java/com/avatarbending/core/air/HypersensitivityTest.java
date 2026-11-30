package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.Hypersensitivity.*;
import static org.junit.jupiter.api.Assertions.*;

class HypersensitivityTest {

    @Test
    void aShavedHeadSensesMostAndIndoorsHalvesIt() {
        assertTrue(strength(HeadStyle.SHAVED, false) > strength(HeadStyle.FOREHEAD, false));
        assertTrue(strength(HeadStyle.FOREHEAD, false) > strength(HeadStyle.NONE, false));
        assertEquals(strength(HeadStyle.SHAVED, false) * INDOOR_FACTOR, strength(HeadStyle.SHAVED, true), 1e-6f);
        assertTrue(strength(HeadStyle.NONE, true) > 0f, "every airbender has some sense");
        assertTrue(range(strength(HeadStyle.SHAVED, false)) > range(strength(HeadStyle.NONE, false)));
    }

    @Test
    void minecraftYawConventionBearings() {
        assertEquals(0f, bearingYawDegrees(0, 1), 1e-4f, "+Z is yaw 0");
        assertEquals(90f, bearingYawDegrees(-1, 0), 1e-4f, "-X is yaw 90");
        assertEquals(-90f, bearingYawDegrees(1, 0), 1e-4f, "+X is yaw -90");
    }

    @Test
    void relativeYawIsWrappedAndBehindIsOutsideView() {
        assertEquals(0f, relativeYawDegrees(0f, 0, 5), 1e-4f, "straight ahead");
        assertEquals(180f, Math.abs(relativeYawDegrees(0f, 0, -5)), 1e-4f, "straight behind");
        assertEquals(-170f, relativeYawDegrees(350f, 0, -5), 1e-3f, "wraps across 360");
        assertFalse(outsideView(relativeYawDegrees(0f, 1, 5)), "slightly left of ahead (+X while facing +Z) is seen");
        assertTrue(outsideView(relativeYawDegrees(0f, 0, -5)), "behind is not seen");
        assertTrue(outsideView(relativeYawDegrees(0f, -5, 0)), "hard right (-X while facing +Z, 90 deg) is outside a 70-deg half cone");
    }

    @Test
    void onlyProjectilesMovingTowardUsCount() {
        assertTrue(approaching(0, 0, 1, 0, 0, 5));
        assertFalse(approaching(0, 0, -1, 0, 0, 5));
        assertFalse(approaching(0, 0, 0, 0, 0, 5), "a stuck arrow is not approaching");
    }

    @Test
    void aCreepingDriftIsNotAnIncomingThreat() {
        assertTrue(incoming(0, 0, 1.5, 0, 0, 5), "a flying arrow is incoming");
        assertFalse(incoming(0, 0, MIN_THREAT_SPEED * 0.5, 0, 0, 5), "a resting arrow's residual motion is not");
        assertFalse(incoming(0, 0, -1.5, 0, 0, 5), "receding is never incoming");
        assertFalse(incoming(Double.NaN, 0, 1, 0, 0, 5), "garbage motion is not a threat");
    }

    @Test
    void intensityFallsWithDistanceAndIsBounded() {
        assertTrue(intensity(1f, 2, 16) > intensity(1f, 12, 16));
        assertEquals(0f, intensity(1f, 20, 16), 1e-6f);
        assertEquals(0f, intensity(1f, 2, 0), 1e-6f);
        assertTrue(intensity(5f, 0, 16) <= 1f);
    }

    @Test
    void specRangesShavedOutdoorsAndHairIndoors() {
        assertEquals(16.0, range(strength(HeadStyle.SHAVED, false)), 1e-6);
        assertEquals(6.4, range(strength(HeadStyle.NONE, true)), 1e-5);
        assertEquals(BASE_RANGE, range(-3f), 1e-9, "a negative strength never shrinks below the base");
    }

    @Test
    void wrapDegreesStaysInTheHalfOpenRange() {
        assertEquals(180f, wrapDegrees(180f), 1e-6f);
        assertEquals(180f, wrapDegrees(-180f), 1e-6f);
        assertEquals(-90f, wrapDegrees(270f), 1e-6f);
        assertEquals(10f, wrapDegrees(730f), 1e-4f);
        assertEquals(-10f, wrapDegrees(-730f), 1e-4f);
    }

    @Test
    void theViewConeEdgeIsSeen() {
        assertFalse(outsideView((float) FOV_HALF_ANGLE_DEGREES), "exactly on the cone edge counts as seen");
        assertTrue(outsideView((float) -FOV_HALF_ANGLE_DEGREES - 1f));
    }

    @Test
    void intensityIgnoresNonsense() {
        assertEquals(0f, intensity(Float.NaN, 2, 16), 1e-6f);
        assertEquals(0f, intensity(1f, Double.NaN, 16), 1e-6f);
        assertEquals(0f, intensity(1f, 2, Double.NaN), 1e-6f);
        assertEquals(0f, intensity(-1f, 2, 16), 1e-6f);
    }
}
