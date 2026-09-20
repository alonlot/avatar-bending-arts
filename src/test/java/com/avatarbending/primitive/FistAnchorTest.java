package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins {@link FistAnchor} to the transform chain verified by javap against the real jars (see that
 * class's javadoc). Every expected number below is derived by hand from those constants, never by
 * calling the code under test, so breaking any step of the chain - the pivot, the arm length, the
 * ZYX order, the 0.9375 scale, the 1.501 root height, the {@code 180 - yBodyRot} yaw, or the
 * body-bone height - turns one of these red.
 *
 * <p>Derivations, feet at the origin, no shoulder offset, no body height:
 * <pre>
 *   right arm pivot  = (-5, 2, 0) px model space (+Y down)
 *   -&gt; local x       = -0.9375 * (-5/16)            =  0.29296875
 *   -&gt; local y       =  0.9375 * (1.501 - 2/16)     =  1.29
 *   -&gt; local z       =  0.9375 * (0/16)             =  0
 *   body yaw 0 rotates by 180 deg about +Y: (x, y, z) -&gt; (-x, y, -z)
 *   -&gt; shoulder      = (-0.29296875, 1.29, 0)
 *   arm length       =  0.9375 * (10/16)            =  0.5859375 blocks
 * </pre>
 */
class FistAnchorTest {

    /**
     * 1e-6 blocks = 1.6e-5 model pixels. Not 0: the game's constants are floats, so {@code 1.501f}
     * widens to 1.5010000467..., which moves every height here by 4.4e-8 blocks. Anything the
     * transform chain could actually get wrong (a pivot, an axis, an order, a scale) is off by
     * whole pixels, four orders of magnitude above this.
     */
    private static final double EPS = 1.0e-6;

    /** The right shoulder in world space for a player at the origin with body yaw 0. */
    private static final double SHOULDER_X = -0.29296875;
    private static final double SHOULDER_Y = 1.29;
    private static final double SHOULDER_Z = 0.0;

    /** How far the fist is from the shoulder along the arm, in blocks. */
    private static final double ARM_BLOCKS = 0.5859375;

    private static FistAnchor.ArmPose pose(float pitch, float roll) {
        return new FistAnchor.ArmPose(pitch, 0f, roll, 0f, 0f, 0f);
    }

    @Test
    void aHangingArmPutsTheFistDirectlyBelowTheShoulder() {
        double[] fist = FistAnchor.rightFist(0, 0, 0, 0f, pose(0f, 0f));

        assertEquals(SHOULDER_X, fist[0], EPS, "a hanging arm must not move the fist sideways");
        assertEquals(SHOULDER_Y - ARM_BLOCKS, fist[1], EPS,
                "pitch 0 hangs the fist one arm length below the shoulder");
        assertEquals(SHOULDER_Z, fist[2], EPS, "a hanging arm must not move the fist forward");
    }

    @Test
    void pitchMinus90PutsTheFistInFrontOfTheShoulderFacingSouth() {
        // Minecraft yaw 0 = facing +Z (south); the right hand is then at -X (west).
        double[] fist = FistAnchor.rightFist(0, 0, 0, 0f, pose(-90f, 0f));

        assertEquals(SHOULDER_X, fist[0], EPS, "a straight punch must stay in the shoulder's lane");
        assertEquals(SHOULDER_Y, fist[1], EPS, "a level punch keeps the fist at shoulder height");
        assertEquals(SHOULDER_Z + ARM_BLOCKS, fist[2], EPS,
                "facing south (+Z), the extended fist must be one arm length south of the shoulder");
    }

    @Test
    void pitchMinus90PutsTheFistInFrontOfTheShoulderFacingWest() {
        // Yaw 90 = facing -X (west); the right hand is then at -Z (north).
        double[] fist = FistAnchor.rightFist(0, 0, 0, 90f, pose(-90f, 0f));

        // The shoulder itself rotates with the body: local (0.29296875, 1.29, 0) under a
        // 180 - 90 = 90 deg rotation about +Y becomes (0, 1.29, -0.29296875).
        assertEquals(0.0 - ARM_BLOCKS, fist[0], EPS,
                "facing west (-X), the extended fist must be one arm length west of the shoulder");
        assertEquals(SHOULDER_Y, fist[1], EPS);
        assertEquals(-0.29296875, fist[2], EPS,
                "facing west, the right shoulder (and so the fist) sits to the north");
    }

    @Test
    void theExtendedFistTracksTheBodysFacingAtEveryYaw() {
        for (float yaw : new float[] {0f, 45f, 90f, 180f, 270f, -137f}) {
            double[] extended = FistAnchor.rightFist(0, 0, 0, yaw, pose(-90f, 0f));
            double[] hanging = FistAnchor.rightFist(0, 0, 0, yaw, pose(0f, 0f));
            // Hanging and extended share the same shoulder, so their difference is the punch.
            double dx = extended[0] - hanging[0];
            double dz = extended[2] - hanging[2];
            double[] facing = FistAnchor.facing(yaw);
            assertEquals(ARM_BLOCKS, dx * facing[0] + dz * facing[2], 1.0e-6,
                    "the punch must go one arm length along the facing at yaw " + yaw);
            assertEquals(0.0, dx * facing[2] - dz * facing[0], 1.0e-6,
                    "the punch must have no sideways component at yaw " + yaw);
        }
    }

    @Test
    void rollAtFullExtensionIsATwistAndDoesNotMoveTheFist() {
        // The corkscrew (FireFistsAnimation's right-arm roll reaching 90 deg at the strike beat)
        // must not drag the flame's origin off the punch line. Under ZYX this only holds at
        // pitch -90, which is exactly why ruling P21 rolls only near full extension.
        double[] reference = FistAnchor.rightFist(0, 0, 0, 0f, pose(-90f, 0f));
        for (float roll : new float[] {-180f, -90f, -45f, 0f, 30f, 45f, 90f, 180f}) {
            double[] rolled = FistAnchor.rightFist(0, 0, 0, 0f, pose(-90f, roll));
            assertEquals(reference[0], rolled[0], 1.0e-6, "roll " + roll + " moved the fist in x");
            assertEquals(reference[1], rolled[1], 1.0e-6, "roll " + roll + " moved the fist in y");
            assertEquals(reference[2], rolled[2], 1.0e-6, "roll " + roll + " moved the fist in z");
        }
    }

    @Test
    void rollAwayFromFullExtensionDoesMoveTheFist() {
        // The mirror of the test above: proves the roll channel is actually wired in, so
        // "roll does not move the fist" cannot pass by the roll being ignored altogether.
        double[] straight = FistAnchor.rightFist(0, 0, 0, 0f, pose(0f, 0f));
        double[] rolled = FistAnchor.rightFist(0, 0, 0, 0f, pose(0f, 90f));
        assertTrue(Math.abs(straight[0] - rolled[0]) > 0.5,
                "a 90 deg roll on a hanging arm must swing the fist out to the side");
    }

    @Test
    void theShoulderOffsetMovesThePivotInModelAxes() {
        // FireFistsAnimation keys these so the hip rotation carries the shoulder (P21): +x px in
        // model space is the player's LEFT, so it must come out as +z (north/right-of-facing...)
        // no - with yaw 0 the model x axis maps to world -x, so +1 px of shoulderDx is -0.9375/16
        // = -0.05859375 blocks of world x, negated again by the 180 deg yaw: +0.05859375.
        double[] plain = FistAnchor.rightFist(0, 0, 0, 0f, pose(0f, 0f));
        double[] shifted = FistAnchor.rightFist(0, 0, 0, 0f,
                new FistAnchor.ArmPose(0f, 0f, 0f, 1f, 2f, 0f));
        assertEquals(plain[0] + 0.05859375, shifted[0], EPS);
        assertEquals(plain[1], shifted[1], EPS);
        assertEquals(plain[2] - 2 * 0.05859375, shifted[2], EPS,
                "+z px in model space is BEHIND the player, which at yaw 0 (facing +z) is -z world");
    }

    @Test
    void theBodyBoneHeightLowersTheFistUnscaled() {
        // playerAnimator translates the whole player in unscaled entity space, so a -1 px body
        // height is exactly 1/16 block down - NOT 0.9375/16.
        double[] level = FistAnchor.rightFist(0, 0, 0, 0f, pose(0f, 0f));
        double[] lowered = FistAnchor.rightFist(0, 0, 0, 0f,
                new FistAnchor.ArmPose(0f, 0f, 0f, 0f, 0f, -1f));
        assertEquals(level[1] - 1.0 / 16.0, lowered[1], EPS);
        assertEquals(level[0], lowered[0], EPS);
        assertEquals(level[2], lowered[2], EPS);
    }

    @Test
    void theAnchorIsRelativeToTheCastersFeet() {
        double[] atOrigin = FistAnchor.rightFist(0, 0, 0, 0f, pose(-90f, 0f));
        double[] moved = FistAnchor.rightFist(123.5, 64.0, -7.25, 0f, pose(-90f, 0f));
        assertEquals(atOrigin[0] + 123.5, moved[0], EPS);
        assertEquals(atOrigin[1] + 64.0, moved[1], EPS);
        assertEquals(atOrigin[2] - 7.25, moved[2], EPS);
    }

    @Test
    void facingMatchesMinecraftsYawConvention() {
        assertEquals(0.0, FistAnchor.facing(0f)[0], EPS);
        assertEquals(1.0, FistAnchor.facing(0f)[2], EPS, "yaw 0 faces +Z (south)");
        assertEquals(-1.0, FistAnchor.facing(90f)[0], EPS, "yaw 90 faces -X (west)");
        assertEquals(0.0, FistAnchor.facing(90f)[2], EPS);
    }
}
