package com.avatarbending.ability.fire;

import com.avatarbending.ability.fire.FireFistsAnimation.Channel;
import com.avatarbending.ability.fire.FireFistsAnimation.Clip;
import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FireFistsAnimationTest {

    // ---- the brief's five tests; values updated by rulings P21 (straight corkscrew), P22 (chambers
    // at the hip, not in front of the belly) and P23 (hip leads the arm by one tick) ----

    @Test
    void windupStartsNeutralAndEndsWithTheStrikingFistChamberedAtTheHip() {
        FireFistsAnimation.Pose start = FireFistsAnimation.windupPoseAt(0f);
        assertEquals(0f, start.rightArmPitch(), 0.01f);

        FireFistsAnimation.Pose end = FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS);
        assertEquals(20f, end.rightArmPitch(), 0.01f, "fist drawn back to the hip, elbow behind the body");
        assertEquals(5f, end.rightArmRoll(), 0.01f, "slightly outward, clear of the thigh");
        assertEquals(-15f, end.torsoYaw(), 0.01f, "hips wind back before the punch");
    }

    @Test
    void releasePeaksAtFullExtensionAtTheFirstFifthOfASecond() {
        FireFistsAnimation.Pose peak = FireFistsAnimation.releasePoseAt(0.2f);
        assertEquals(-90f, peak.rightArmPitch(), 0.01f, "full corkscrew extension");
        assertEquals(90f, peak.rightArmRoll(), 0.01f, "forearm rotates through the punch");
        for (float t = 0f; t <= FireFistsAnimation.RELEASE_SECONDS + 1e-6f; t += 0.01f) {
            assertTrue(FireFistsAnimation.releasePoseAt(t).rightArmPitch() >= -90f - 1e-4f, "t=" + t + " overextends");
        }
    }

    @Test
    void hipRotationPeaksOneTickBeforeTheArmExtends() {
        assertEquals(20f, FireFistsAnimation.releasePoseAt(0.15f).torsoYaw(), 0.01f, "hip fully rotated at 0.15 s");
        float bestT = -1f;
        float best = -Float.MAX_VALUE;
        for (int tick = 0; tick <= 14; tick++) {
            float yaw = FireFistsAnimation.releasePoseAt(tick / 20f).torsoYaw();
            if (yaw > best) { best = yaw; bestT = tick / 20f; }
        }
        assertEquals(0.15f, bestT, 1e-6f, "the hip leads: its peak is one tick before the arm's 0.2 s extension");
        assertTrue(FireFistsAnimation.releasePoseAt(0.15f).rightArmPitch() > -90f + 1f,
                "the arm is still extending when the hip peaks");
    }

    @Test
    void releaseHoldsTheExtensionBrieflyBeforeSnappingBackTowardTheChamber() {
        FireFistsAnimation.Pose held = FireFistsAnimation.releasePoseAt(0.3f);
        assertTrue(held.rightArmPitch() < -80f, "still extended during the held beat");

        FireFistsAnimation.Pose recovered = FireFistsAnimation.releasePoseAt(FireFistsAnimation.RELEASE_SECONDS);
        assertEquals(10f, recovered.rightArmPitch(), 0.01f,
                "snap-back passes hanging, back toward the +20 chamber; recover is this clip's tail");
        assertTrue(recovered.rightArmPitch() > 0f && recovered.rightArmPitch() < 20f,
                "between hanging and the chamber, so the post-clip fade to vanilla is a small settle");
        assertEquals(0f, recovered.rightArmRoll(), 0.01f);
    }

    @Test
    void offHandStaysChamberedAtTheRibsThroughoutTheRelease() {
        for (float t : new float[] {0f, 0.2f, 0.35f, FireFistsAnimation.RELEASE_SECONDS}) {
            FireFistsAnimation.Pose p = FireFistsAnimation.releasePoseAt(t);
            assertEquals(20f, p.leftArmPitch(), 0.01f, "t=" + t);
            assertEquals(-5f, p.leftArmRoll(), 0.01f, "t=" + t);
        }
    }

    @Test
    void chargeLoopWrapsSeamlessly() {
        FireFistsAnimation.Pose atZero = FireFistsAnimation.chargeLoopPoseAt(0f);
        FireFistsAnimation.Pose atLoopEnd = FireFistsAnimation.chargeLoopPoseAt(FireFistsAnimation.CHARGE_LOOP_SECONDS);
        float[] a = channels(atZero);
        float[] b = channels(atLoopEnd);
        for (int i = 0; i < a.length; i++) assertEquals(a[i], b[i], 0.01f, channelNames()[i]);

        FireFistsAnimation.Pose deepInHorseStance = FireFistsAnimation.chargeLoopPoseAt(0.5f);
        assertTrue(deepInHorseStance.rightArmPitch() > atZero.rightArmPitch(),
                "the breathing cycle draws the chambered elbows further back at its midpoint");
    }

    // ---- ease convention (P20): the explosive ease-out out of the chamber sits on t=0 ----

    @Test
    void releaseStrikeIsFrontLoadedEaseOutIntoFullExtension() {
        // 20 -> -75 over 0.0..0.1 with EASE_OUT_QUAD on the t=0 keyframe: 75% of the way at 0.05 s.
        assertEquals(-51.25f, FireFistsAnimation.releasePoseAt(0.05f).rightArmPitch(), 0.01f);
        assertEquals(-75f, FireFistsAnimation.releasePoseAt(0.1f).rightArmPitch(), 0.01f);
        // then ease-out into full extension: -75 -> -90 is 75% done by 0.15 s
        assertEquals(-86.25f, FireFistsAnimation.releasePoseAt(0.15f).rightArmPitch(), 0.01f);
    }

    // ---- P21: a straight punch. ModelPart applies rotationZYX(zRot, yRot, xRot) = Rz*Ry*Rx ----

    /** Rz(roll) * Ry(yaw) * Rx(pitch) applied to the hanging arm (0, 10, 0); model space, Y down. */
    static double[] armTip(float pitchDeg, float yawDeg, float rollDeg) {
        double p = Math.toRadians(pitchDeg);
        double y = Math.toRadians(yawDeg);
        double r = Math.toRadians(rollDeg);
        double x0 = 0, y0 = 10, z0 = 0;
        double x1 = x0;
        double y1 = y0 * Math.cos(p) - z0 * Math.sin(p);
        double z1 = y0 * Math.sin(p) + z0 * Math.cos(p);
        double x2 = x1 * Math.cos(y) + z1 * Math.sin(y);
        double y2 = y1;
        double z2 = -x1 * Math.sin(y) + z1 * Math.cos(y);
        double x3 = x2 * Math.cos(r) - y2 * Math.sin(r);
        double y3 = x2 * Math.sin(r) + y2 * Math.cos(r);
        return new double[] {x3, y3, z2};
    }

    @Test
    void armTipGeometryMatchesVanillaSigns() {
        assertEquals(-10.0, armTip(-90f, 0f, 0f)[2], 1e-6, "pitch -90 points the arm forward (-Z)");
        assertTrue(armTip(0f, 0f, 20f)[0] < 0, "right-arm roll + swings the hand toward -X, the player's right (outward)");
        assertEquals(0.0, armTip(-90f, 0f, 90f)[0], 1e-6, "at pitch -90 a 90 deg roll is a pure twist");
    }

    @Test
    void theCorkscrewPunchStaysStraightThroughTheWholeRelease() {
        for (int i = 0; i <= 140; i++) {
            float t = i * 0.005f;
            FireFistsAnimation.Pose p = FireFistsAnimation.releasePoseAt(t);
            double x = armTip(p.rightArmPitch(), 0f, p.rightArmRoll())[0];
            assertTrue(Math.abs(x) <= 1.0, "t=" + t + ": fist " + x + " px sideways (pitch "
                    + p.rightArmPitch() + ", roll " + p.rightArmRoll() + ") - a hook, not a straight punch");
        }
    }

    // ---- P22: chambers are fists at the hip/ribs with the elbow back ----

    @Test
    void everyChamberHoldsTheFistAtTheHipNotInFront() {
        FireFistsAnimation.Pose windupEnd = FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS);
        assertChambered(windupEnd.rightArmPitch(), windupEnd.rightArmRoll(), true, "windup striking arm");
        assertChambered(windupEnd.leftArmPitch(), windupEnd.leftArmRoll(), false, "windup off-hand");
        for (float t = 0f; t <= FireFistsAnimation.RELEASE_SECONDS + 1e-6f; t += 0.05f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.releasePoseAt(t);
            assertChambered(p.leftArmPitch(), p.leftArmRoll(), false, "release off-hand t=" + t);
        }
        for (float t = 0f; t <= FireFistsAnimation.CHARGE_LOOP_SECONDS + 1e-6f; t += 0.05f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.chargeLoopPoseAt(t);
            assertChambered(p.rightArmPitch(), p.rightArmRoll(), true, "charge right t=" + t);
            assertChambered(p.leftArmPitch(), p.leftArmRoll(), false, "charge left t=" + t);
        }
    }

    private static void assertChambered(float pitch, float roll, boolean right, String what) {
        assertTrue(pitch >= 10f && pitch <= 30f, what + ": elbow back, fist at the hip (pitch +10..+30), got " + pitch);
        float outward = right ? roll : -roll;
        assertTrue(outward > 0f && outward <= 10f, what + ": slightly outward roll, got " + roll);
    }

    // ---- P21: the hip rotation carries the shoulders (vanilla's shoulder-on-torso formula) ----

    @Test
    void shoulderOffsetIsVanillasFormula() {
        float[] still = FireFistsAnimation.shoulderOffset(0f);
        assertEquals(0f, still[0], 1e-6f);
        assertEquals(0f, still[1], 1e-6f);
        float[] woundBack = FireFistsAnimation.shoulderOffset(-15f);
        assertEquals(5f - 5f * (float) Math.cos(Math.toRadians(15)), woundBack[0], 1e-5f);
        assertEquals(5f * (float) Math.sin(Math.toRadians(15)), woundBack[1], 1e-5f);
        assertTrue(woundBack[1] > 1f, "wound back: the right shoulder moves back (+Z)");
        assertTrue(FireFistsAnimation.shoulderOffset(20f)[1] < -1f, "into the punch: the right shoulder moves forward (-Z)");
    }

    @Test
    void theShouldersFollowTheTorsoInEveryClip() {
        for (Clip clip : Clip.values()) {
            BoneTrack torso = FireFistsAnimation.track(clip, Channel.TORSO_YAW);
            for (BoneKeyframe key : torso.keyframes()) {
                FireFistsAnimation.Pose p = FireFistsAnimation.poseAt(clip, key.timeSeconds());
                float[] o = FireFistsAnimation.shoulderOffset(p.torsoYaw());
                String at = clip + " key t=" + key.timeSeconds();
                assertEquals(o[0], p.rightShoulderX(), 1e-5f, at);
                assertEquals(o[1], p.rightShoulderZ(), 1e-5f, at);
                assertEquals(-o[0], p.leftShoulderX(), 1e-5f, at);
                assertEquals(-o[1], p.leftShoulderZ(), 1e-5f, at);
            }
            float length = clip == Clip.WINDUP ? FireFistsAnimation.WINDUP_SECONDS
                    : clip == Clip.RELEASE ? FireFistsAnimation.RELEASE_SECONDS : FireFistsAnimation.CHARGE_LOOP_SECONDS;
            for (float t = 0f; t <= length + 1e-6f; t += 0.01f) {
                FireFistsAnimation.Pose p = FireFistsAnimation.poseAt(clip, t);
                float[] o = FireFistsAnimation.shoulderOffset(p.torsoYaw());
                String at = clip + " t=" + t;
                assertEquals(o[0], p.rightShoulderX(), 0.3f, at + " right shoulder x between keys");
                assertEquals(o[1], p.rightShoulderZ(), 0.3f, at + " right shoulder z between keys");
                assertEquals(-p.rightShoulderX(), p.leftShoulderX(), 1e-5f, at + " left mirrors right");
                assertEquals(-p.rightShoulderZ(), p.leftShoulderZ(), 1e-5f, at + " left mirrors right");
            }
        }
        assertTrue(FireFistsAnimation.releasePoseAt(0.15f).rightShoulderZ() < -1.5f,
                "at the hip peak the right shoulder has been carried forward into the punch");
    }

    @Test
    void channelsSharingAJsonVectorShareKeyTimesAndEases() {
        // One JSON keyframe = one time and one "easing" for a whole [x, y, z] vector.
        Channel[][] partners = {
                {Channel.RIGHT_ARM_PITCH, Channel.RIGHT_ARM_ROLL},
                {Channel.LEFT_ARM_PITCH, Channel.LEFT_ARM_ROLL},
                {Channel.RIGHT_LEG_PITCH, Channel.RIGHT_LEG_ROLL},
                {Channel.LEFT_LEG_PITCH, Channel.LEFT_LEG_ROLL},
                {Channel.RIGHT_SHOULDER_X, Channel.RIGHT_SHOULDER_Z},
                {Channel.LEFT_SHOULDER_X, Channel.LEFT_SHOULDER_Z},
        };
        for (Clip clip : Clip.values()) {
            for (Channel[] pair : partners) {
                List<BoneKeyframe> a = FireFistsAnimation.track(clip, pair[0]).keyframes();
                List<BoneKeyframe> b = FireFistsAnimation.track(clip, pair[1]).keyframes();
                assertEquals(a.size(), b.size(), clip + " " + pair[0] + "/" + pair[1] + " key count");
                for (int i = 0; i < a.size(); i++) {
                    assertEquals(a.get(i).timeSeconds(), b.get(i).timeSeconds(), 0f, clip + " " + pair[0] + " key " + i);
                    assertEquals(a.get(i).ease(), b.get(i).ease(), clip + " " + pair[0] + "/" + pair[1] + " key " + i + " ease");
                }
            }
        }
    }

    // ---- stance (P5): off-hand chamber, bow stance, horse stance, whole-body drop ----

    @Test
    void offHandChambersToTheRibsDuringTheWindup() {
        assertEquals(0f, FireFistsAnimation.windupPoseAt(0f).leftArmPitch(), 0.01f, "starts hanging");
        assertEquals(20f, FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS).leftArmPitch(), 0.01f,
                "ends chambered at the ribs/hip, where the release holds it");
    }

    @Test
    void windupEndsExactlyWhereTheReleaseStartsOnEveryChannel() {
        float[] windupEnd = channels(FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS));
        float[] releaseStart = channels(FireFistsAnimation.releasePoseAt(0f));
        String[] names = channelNames();
        for (int i = 0; i < windupEnd.length; i++) {
            assertEquals(windupEnd[i], releaseStart[i], 1e-4f, "windup end != release start on " + names[i]);
        }
    }

    @Test
    void windupAndReleaseStandInABowStanceLeadLegForwardRearLegBack() {
        float[] times = {FireFistsAnimation.WINDUP_SECONDS};
        for (float t : times) {
            FireFistsAnimation.Pose p = FireFistsAnimation.windupPoseAt(t);
            assertBowStance(p, "windup t=" + t);
        }
        for (float t = 0f; t <= 0.35f + 1e-6f; t += 0.05f) {
            assertBowStance(FireFistsAnimation.releasePoseAt(t), "release t=" + t);
        }
        FireFistsAnimation.Pose standing = FireFistsAnimation.windupPoseAt(0f);
        assertEquals(0f, standing.leftLegPitch(), 0.01f, "windup starts from standing");
        assertEquals(0f, standing.rightLegPitch(), 0.01f, "windup starts from standing");
        assertEquals(0f, standing.bodyHeight(), 0.01f, "windup starts from standing");
    }

    private static void assertBowStance(FireFistsAnimation.Pose p, String when) {
        assertTrue(p.leftLegPitch() <= -20f, when + ": lead (left) leg forward, got " + p.leftLegPitch());
        assertTrue(p.rightLegPitch() >= 20f, when + ": rear (right) leg back, got " + p.rightLegPitch());
        assertEquals(0f, p.leftLegRoll(), 0.01f, when + ": bow stance legs are not splayed");
        assertEquals(0f, p.rightLegRoll(), 0.01f, when + ": bow stance legs are not splayed");
        assertTrue(p.bodyHeight() < -0.5f, when + ": body sinks into the stance, got " + p.bodyHeight());
    }

    @Test
    void chargeLoopHoldsAWideDeepHorseStance() {
        for (float t = 0f; t <= FireFistsAnimation.CHARGE_LOOP_SECONDS + 1e-6f; t += 0.05f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.chargeLoopPoseAt(t);
            String when = "charge t=" + t;
            assertTrue(p.rightLegRoll() >= 20f, when + ": right leg splayed outward, got " + p.rightLegRoll());
            assertTrue(p.leftLegRoll() <= -20f, when + ": left leg splayed outward, got " + p.leftLegRoll());
            assertEquals(p.rightLegRoll(), -p.leftLegRoll(), 0.01f, when + ": horse stance is symmetric");
            assertEquals(0f, p.rightLegPitch(), 0.01f, when + ": horse stance feet stay level");
            assertEquals(0f, p.leftLegPitch(), 0.01f, when + ": horse stance feet stay level");
            assertTrue(p.bodyHeight() < -0.5f, when + ": body lowered, got " + p.bodyHeight());
            assertEquals(p.rightArmPitch(), p.leftArmPitch(), 0.01f, when + ": both fists chambered at the waist");
        }
        FireFistsAnimation.Pose start = FireFistsAnimation.chargeLoopPoseAt(0f);
        FireFistsAnimation.Pose mid = FireFistsAnimation.chargeLoopPoseAt(0.5f);
        assertTrue(mid.bodyHeight() < start.bodyHeight(), "breathing sinks the body at the midpoint");
        assertTrue(mid.rightLegRoll() > start.rightLegRoll(), "and widens the stance to match");
    }

    @Test
    void bodyDropMatchesTheLegSpreadSoTheFeetStayOnTheGround() {
        // Vanilla legs are 12 px from hip pivot to sole and cannot bend at the knee. Swinging a leg
        // by angle a lifts its sole by 12*(1-cos a) px; the body drop must cancel that lift, or the
        // player floats (too little drop) or sinks into the floor (too much). Centre-line model of
        // the leg, 0.1 px tolerance - a documented approximation (the leg box has 4 px of depth).
        FireFistsAnimation.Pose[] stances = {
                FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS),
                FireFistsAnimation.releasePoseAt(0.35f),
                FireFistsAnimation.chargeLoopPoseAt(0f),
                FireFistsAnimation.chargeLoopPoseAt(0.5f),
        };
        for (FireFistsAnimation.Pose p : stances) {
            float rightLift = soleLift(p.rightLegPitch(), p.rightLegRoll());
            float leftLift = soleLift(p.leftLegPitch(), p.leftLegRoll());
            float lowestSole = p.bodyHeight() + Math.min(rightLift, leftLift);
            assertEquals(0f, lowestSole, 0.1f, "planted sole height (px) for " + p);
        }
    }

    private static float soleLift(float pitchDeg, float rollDeg) {
        double down = Math.cos(Math.toRadians(pitchDeg)) * Math.cos(Math.toRadians(rollDeg));
        return (float) (12.0 * (1.0 - down));
    }

    // ---- runtime facts (Task 1-2 minors) ----

    @Test
    void everyTrackKeysTimeZero() {
        for (Clip clip : Clip.values()) {
            for (Channel channel : Channel.values()) {
                BoneKeyframe first = FireFistsAnimation.track(clip, channel).keyframes().get(0);
                assertEquals(0f, first.timeSeconds(), 0f, clip + "/" + channel + " must key t=0");
            }
        }
    }

    @Test
    void everyKeyframeTimeIsAWholeTickAfterPlayerAnimatorsTruncation() {
        for (Clip clip : Clip.values()) {
            for (Channel channel : Channel.values()) {
                for (BoneKeyframe k : FireFistsAnimation.track(clip, channel).keyframes()) {
                    // GeckoLibSerializer: (int) (Float.parseFloat(key) * 20f)
                    int loaderTick = (int) (k.timeSeconds() * 20f);
                    assertEquals(Math.round(k.timeSeconds() * 20.0), loaderTick,
                            clip + "/" + channel + " keyframe at " + k.timeSeconds() + " s is not a whole tick");
                    assertEquals(loaderTick / 20f, k.timeSeconds(), 1e-6f,
                            clip + "/" + channel + " keyframe at " + k.timeSeconds() + " s is not a whole tick");
                }
            }
        }
    }

    @Test
    void noTrackOutlivesItsClip() {
        float[] lengths = {FireFistsAnimation.WINDUP_SECONDS, FireFistsAnimation.RELEASE_SECONDS,
                FireFistsAnimation.CHARGE_LOOP_SECONDS};
        for (Clip clip : Clip.values()) {
            for (Channel channel : Channel.values()) {
                List<BoneKeyframe> keys = FireFistsAnimation.track(clip, channel).keyframes();
                float last = keys.get(keys.size() - 1).timeSeconds();
                assertTrue(last <= lengths[clip.ordinal()] + 1e-6f, clip + "/" + channel + " keys past the clip end");
            }
        }
    }

    @Test
    void poseComponentsAreTheChannelsInOrder() {
        String[] names = channelNames();
        assertEquals(Channel.values().length, names.length);
        assertEquals("rightArmPitch", names[0]);
        assertEquals("rightArmRoll", names[1]);
        assertEquals("leftArmPitch", names[2]);
        assertEquals("torsoYaw", names[3]);
        for (Channel c : Channel.values()) {
            assertEquals(c.poseComponent(), names[c.ordinal()], "Channel " + c + " must be Pose component " + c.ordinal());
        }
        // and sampling agrees with the per-channel tracks
        for (Clip clip : Clip.values()) {
            float[] pose = channels(FireFistsAnimation.poseAt(clip, 0.15f));
            for (Channel c : Channel.values()) {
                BoneTrack track = FireFistsAnimation.track(clip, c);
                assertEquals(track.sample(0.15f), pose[c.ordinal()], 0f, clip + "/" + c);
            }
        }
    }

    static float[] channels(FireFistsAnimation.Pose pose) {
        RecordComponent[] comps = FireFistsAnimation.Pose.class.getRecordComponents();
        float[] out = new float[comps.length];
        try {
            for (int i = 0; i < comps.length; i++) out[i] = (float) comps[i].getAccessor().invoke(pose);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        return out;
    }

    static String[] channelNames() {
        RecordComponent[] comps = FireFistsAnimation.Pose.class.getRecordComponents();
        String[] out = new String[comps.length];
        for (int i = 0; i < comps.length; i++) out[i] = comps[i].getName();
        return out;
    }
}
