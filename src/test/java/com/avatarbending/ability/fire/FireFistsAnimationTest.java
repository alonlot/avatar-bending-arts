package com.avatarbending.ability.fire;

import com.avatarbending.ability.fire.FireFistsAnimation.Channel;
import com.avatarbending.ability.fire.FireFistsAnimation.Clip;
import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import com.avatarbending.primitive.Ease;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FireFistsAnimationTest {

    // ---- Northern Shaolin pass: the horse-to-bow corkscrew punch. Values from
    // build_scripts/fire_anim/families/fire_fists.py; rulings P21 (straight corkscrew), P22
    // (chambers at the waist, not in front of the belly) and P23 (hip leads the arm by one tick) ----

    @Test
    void windupStartsNeutralAndEndsWithBothFistsChamberedAtTheWaistHipsWoundBack() {
        FireFistsAnimation.Pose start = FireFistsAnimation.windupPoseAt(0f);
        for (float c : channels(start)) assertEquals(0f, c, 0.01f, "the windup starts from the vanilla pose");

        FireFistsAnimation.Pose end = FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS);
        assertEquals(30f, end.rightArmPitch(), 0.01f, "striking fist drawn back to the waist, elbow behind the body");
        assertEquals(5f, end.rightArmRoll(), 0.01f, "slightly outward, clear of the thigh");
        assertEquals(30f, end.leftArmPitch(), 0.01f, "the off-hand chambers too (charged: both fists at the waist)");
        assertEquals(-5f, end.leftArmRoll(), 0.01f);
        assertEquals(-20f, end.torsoYaw(), 0.01f, "hips wind back before the punch");
    }

    @Test
    void theWindupIsALongAnticipationGatherThenASnapIntoTheChamber() {
        assertTrue(FireFistsAnimation.WINDUP_SECONDS >= 0.75f, "long anticipation lives in the windup");
        FireFistsAnimation.Pose gather = FireFistsAnimation.windupPoseAt(0.3f);
        assertTrue(gather.rightArmPitch() <= -35f && gather.leftArmPitch() <= -35f,
                "first both fists press forward and down in front of the belly");
        assertTrue(gather.rightArmRoll() < 0f && gather.leftArmRoll() > 0f, "crossing inward");
        // then the snap back to the waist: easeOutBack, past the chamber after 2 of 5 ticks (overshoot)
        assertEquals(Ease.EASE_OUT_BACK, keyAt(Clip.WINDUP, Channel.RIGHT_ARM_PITCH, 0.3f).ease());
        float snapped = FireFistsAnimation.windupPoseAt(0.4f).rightArmPitch();
        assertTrue(snapped >= 34f, "the chamber snap is explosive and overshoots the chamber, at 0.4 s pitch " + snapped);
    }

    @Test
    void theTapReleaseOpensWithACockBackDrawnPastTheHeadWithTheOtherHandForward() {
        FireFistsAnimation.Pose hold = FireFistsAnimation.releasePoseAt(0f);
        FireFistsAnimation.Pose cock = FireFistsAnimation.releasePoseAt(0.2f);
        assertTrue(FireFistsAnimation.STRIKE_SECONDS >= 0.3f - 1e-6f, "the show's cock-back is about 0.3 s");
        assertTrue(cock.rightArmPitch() >= 60f, "the striking arm is drawn well back, pitch " + cock.rightArmPitch());
        assertTrue(cock.rightArmPitch() > hold.rightArmPitch() + 25f, "further back than the chamber");
        assertTrue(cock.leftArmPitch() <= -45f, "the other hand is forward, pitch " + cock.leftArmPitch());
        assertTrue(Math.abs(cock.torsoYaw()) > Math.abs(hold.torsoYaw()) + 10f, "the hips wind further");
    }

    @Test
    void releasePeaksAtFullExtensionOnTheSixthTick() {
        assertEquals(0.3f, FireFistsAnimation.STRIKE_SECONDS, 0f, "a 0.2 s cock-back, then the snap");
        FireFistsAnimation.Pose peak = FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS);
        assertEquals(-90f, peak.rightArmPitch(), 0.01f, "full corkscrew extension");
        assertEquals(90f, peak.rightArmRoll(), 0.01f, "forearm rotates through the punch");
        for (float t = 0f; t <= FireFistsAnimation.RELEASE_SECONDS + 1e-6f; t += 0.01f) {
            assertTrue(FireFistsAnimation.releasePoseAt(t).rightArmPitch() >= -90f - 1e-4f, "t=" + t + " overextends");
        }
    }

    @Test
    void hipRotationPeaksOneTickBeforeTheArmExtends() {
        assertEquals(45f, FireFistsAnimation.releasePoseAt(0.25f).torsoYaw(), 0.01f, "hip fully rotated at 0.25 s");
        float bestT = -1f;
        float best = -Float.MAX_VALUE;
        for (int tick = 0; tick <= 20; tick++) {
            float yaw = FireFistsAnimation.releasePoseAt(tick / 20f).torsoYaw();
            if (yaw > best) { best = yaw; bestT = tick / 20f; }
        }
        assertEquals(0.25f, bestT, 1e-6f, "the hip leads: its peak is one tick before the arm's 0.3 s extension");
        assertTrue(FireFistsAnimation.releasePoseAt(0.25f).rightArmPitch() > -90f + 1f,
                "the arm is still extending when the hip peaks");
        assertTrue(best - FireFistsAnimation.releasePoseAt(0f).torsoYaw() >= 60f,
                "a 65 deg hip turn from wound back to into the punch (pose doc 2.3 item 3)");
    }

    @Test
    void releaseHoldsTheExtensionThenSnapsSharplyBackToTheChamberThenSettlesToNeutral() {
        assertTrue(FireFistsAnimation.releasePoseAt(0.4f).rightArmPitch() < -80f, "still extended during the held beat");
        assertTrue(FireFistsAnimation.releasePoseAt(0.55f).rightArmPitch() < -80f, "untwisted at full reach");
        assertEquals(0f, FireFistsAnimation.releasePoseAt(0.55f).rightArmRoll(), 0.01f, "untwisted at full reach");

        // the snap-back: easeOutBack (overshooting the chamber) from 0.45 s, back at the chamber at 0.6 s
        assertEquals(Ease.EASE_OUT_BACK, keyAt(Clip.RELEASE, Channel.RIGHT_ARM_PITCH, 0.55f).ease());
        assertTrue(FireFistsAnimation.releasePoseAt(0.6f).rightArmPitch() > 0f,
                "one tick after the snap starts the fist is already past hanging: " + FireFistsAnimation.releasePoseAt(0.6f).rightArmPitch());
        FireFistsAnimation.Pose home = FireFistsAnimation.releasePoseAt(0.7f);
        assertEquals(30f, home.rightArmPitch(), 0.01f, "the fist is back at the waist");
        assertEquals(5f, home.rightArmRoll(), 0.01f);

        // long follow-through: the stance is held to 0.6 s, the clip ends at the vanilla pose
        assertTrue(FireFistsAnimation.RELEASE_SECONDS >= 0.9f, "a long settle after the snap");
        for (float c : channels(FireFistsAnimation.releasePoseAt(FireFistsAnimation.RELEASE_SECONDS))) {
            assertEquals(0f, c, 1e-4f, "the release ends at the vanilla pose");
        }
    }

    @Test
    void offHandStaysChamberedAtTheRibsAndPullsBackAsThePunchGoesOut() {
        for (float t = 0.25f; t <= 0.7f + 1e-6f; t += 0.05f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.releasePoseAt(t);
            assertTrue(p.leftArmPitch() >= 28f && p.leftArmPitch() <= 40f, "t=" + t + " chambered, got " + p.leftArmPitch());
            assertEquals(-5f, p.leftArmRoll(), 0.01f, "t=" + t);
        }
        assertEquals(38f, FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS).leftArmPitch(), 0.01f,
                "the counter-pull peaks on the strike");
        assertTrue(FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS).leftArmPitch()
                > FireFistsAnimation.releasePoseAt(0f).leftArmPitch() + 5f, "the off-hand pulls back against the punch");
    }

    @Test
    void chargeLoopWrapsSeamlessly() {
        FireFistsAnimation.Pose atZero = FireFistsAnimation.chargeLoopPoseAt(0f);
        FireFistsAnimation.Pose atLoopEnd = FireFistsAnimation.chargeLoopPoseAt(FireFistsAnimation.CHARGE_LOOP_SECONDS);
        float[] a = channels(atZero);
        float[] b = channels(atLoopEnd);
        for (int i = 0; i < a.length; i++) assertEquals(a[i], b[i], 0.01f, channelNames()[i]);
        float[] end = channels(FireFistsAnimation.poseAt(Clip.CHARGE_LOOP, FireFistsAnimation.CHARGE_LOOP_SECONDS));
        for (int i = 0; i < a.length; i++) assertEquals(a[i], end[i], 1e-5f, "loop end == loop start: " + channelNames()[i]);

        FireFistsAnimation.Pose inBreath = FireFistsAnimation.chargeLoopPoseAt(FireFistsAnimation.CHARGE_LOOP_SECONDS / 2f);
        assertTrue(inBreath.rightArmPitch() > atZero.rightArmPitch(),
                "the breathing cycle draws the chambered elbows further back at its midpoint");
        assertTrue(inBreath.torsoYaw() < atZero.torsoYaw(), "and winds the hips a little further");
        assertEquals(Ease.EASE_IN_OUT_SINE, keyAt(Clip.CHARGE_LOOP, Channel.RIGHT_ARM_PITCH, 0f).ease(), "a breath, not a bob");
    }

    // ---- ease convention (P20): the explosive ease-out out of the chamber sits on t=0 ----

    @Test
    void releaseStrikeIsAnExplosiveEaseOutExpoOutOfTheChamber() {
        assertEquals(Ease.EASE_OUT_EXPO, keyAt(Clip.RELEASE, Channel.RIGHT_ARM_PITCH, 0.2f).ease());
        // 70 -> -78 over 0.2..0.25 (ONE tick) with EASE_OUT_EXPO: half a tick in, 1 - 2^-5 = 96.9% there.
        assertEquals(70f - 148f * (1f - (float) Math.pow(2, -5)), FireFistsAnimation.releasePoseAt(0.225f).rightArmPitch(), 0.01f);
        assertEquals(-78f, FireFistsAnimation.releasePoseAt(0.25f).rightArmPitch(), 0.01f);
        assertEquals(-90f, FireFistsAnimation.releasePoseAt(0.3f).rightArmPitch(), 0.01f);
    }

    private static BoneKeyframe keyAt(Clip clip, Channel channel, float t) {
        for (BoneKeyframe k : FireFistsAnimation.track(clip, channel).keyframes()) {
            if (Math.abs(k.timeSeconds() - t) < 1e-6f) return k;
        }
        throw new AssertionError(clip + "/" + channel + " has no key at " + t);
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
        int steps = Math.round(FireFistsAnimation.RELEASE_SECONDS / 0.005f);
        for (int i = 0; i <= steps; i++) {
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
        for (float t = 0.25f; t <= 0.7f + 1e-6f; t += 0.05f) {   // after the cock-back, to the snap-back; then it settles to neutral
            FireFistsAnimation.Pose p = FireFistsAnimation.releasePoseAt(t);
            assertChambered(p.leftArmPitch(), p.leftArmRoll(), false, "release off-hand t=" + t);
        }
        FireFistsAnimation.Pose snappedBack = FireFistsAnimation.releasePoseAt(0.7f);
        assertChambered(snappedBack.rightArmPitch(), snappedBack.rightArmRoll(), true, "release snap-back");
        for (float t = 0f; t <= FireFistsAnimation.CHARGE_LOOP_SECONDS + 1e-6f; t += 0.05f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.chargeLoopPoseAt(t);
            assertChambered(p.rightArmPitch(), p.rightArmRoll(), true, "charge right t=" + t);
            assertChambered(p.leftArmPitch(), p.leftArmRoll(), false, "charge left t=" + t);
        }
    }

    private static void assertChambered(float pitch, float roll, boolean right, String what) {
        assertTrue(pitch >= 20f && pitch <= 42f, what + ": elbow back, fist at the hip (pitch +20..+42, a full chamber), got " + pitch);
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
            float length = FireFistsAnimation.seconds(clip);
            for (float t = 0f; t <= length + 1e-6f; t += 0.01f) {
                FireFistsAnimation.Pose p = FireFistsAnimation.poseAt(clip, t);
                float[] o = FireFistsAnimation.shoulderOffset(p.torsoYaw());
                String at = clip + " t=" + t;
                // The pivots are linear between whole-tick keys. The one exception is the 2-tick strike's
                // first tick, where the hip whips 65 deg (wound -20 -> 45) inside one tick: there the
                // chord of the shoulder circle is up to 0.6 px off the arc, for one tick only.
                float tol = clip == Clip.RELEASE && t > 0.2f && t < 0.25f ? 1.2f : 0.3f;
                assertEquals(o[0], p.rightShoulderX(), tol, at + " right shoulder x between keys");
                assertEquals(o[1], p.rightShoulderZ(), tol, at + " right shoulder z between keys");
                assertEquals(-p.rightShoulderX(), p.leftShoulderX(), 1e-5f, at + " left mirrors right");
                assertEquals(-p.rightShoulderZ(), p.leftShoulderZ(), 1e-5f, at + " left mirrors right");
            }
        }
        assertTrue(FireFistsAnimation.releasePoseAt(0.25f).rightShoulderZ() < -1.5f,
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
        assertEquals(30f, FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS).leftArmPitch(), 0.01f,
                "ends chambered at the ribs/waist, where the release holds it");
    }

    @Test
    void windupEndsExactlyWhereTheReleaseAndTheChargeLoopStartOnEveryChannel() {
        float[] windupEnd = channels(FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS));
        float[] releaseStart = channels(FireFistsAnimation.releasePoseAt(0f));
        float[] loopStart = channels(FireFistsAnimation.chargeLoopPoseAt(0f));
        String[] names = channelNames();
        for (int i = 0; i < windupEnd.length; i++) {
            assertEquals(windupEnd[i], releaseStart[i], 1e-4f, "windup end != release start on " + names[i]);
            assertEquals(windupEnd[i], loopStart[i], 1e-4f, "windup end != charge loop start on " + names[i]);
        }
    }

    @Test
    void theWindupEndsInADeepHorseStanceAndTheReleasePivotsIntoABowStance() {
        FireFistsAnimation.Pose standing = FireFistsAnimation.windupPoseAt(0f);
        assertEquals(0f, standing.leftLegPitch(), 0.01f, "windup starts from standing");
        assertEquals(0f, standing.rightLegPitch(), 0.01f, "windup starts from standing");
        assertEquals(0f, standing.bodyHeight(), 0.01f, "windup starts from standing");

        assertHorseStance(FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS), "windup end");
        assertHorseStance(FireFistsAnimation.releasePoseAt(0f), "release start");
        // the pivot: from the horse to the bow stance in 2 ticks (with the strike), held through the snap-back
        for (float t = 0.3f; t <= 0.7f + 1e-6f; t += 0.05f) {
            assertBowStance(FireFistsAnimation.releasePoseAt(t), "release t=" + t);
        }
        assertEquals(Ease.EASE_OUT_EXPO, keyAt(Clip.RELEASE, Channel.LEFT_LEG_PITCH, 0.2f).ease(), "the stance switch snaps");
    }

    // ---- the charged release: the spec's double-palm thrust from the deep horse stance ----

    @Test
    void theChargedReleaseIsADoublePalmThrustFromTheHorseStanceAfterAThreeTenthsSecondCockBack() {
        float[] hold = channels(FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS));
        float[] start = channels(FireFistsAnimation.chargedReleasePoseAt(0f));
        for (int i = 0; i < hold.length; i++) {
            assertEquals(hold[i], start[i], 1e-4f, "windup end == charged release start on " + channelNames()[i]);
        }
        FireFistsAnimation.Pose strike = FireFistsAnimation.chargedReleasePoseAt(FireFistsAnimation.CHARGED_STRIKE_SECONDS);
        assertTrue(strike.rightArmPitch() <= -88f && strike.leftArmPitch() <= -88f,
                "BOTH palms fully extended on the strike beat: " + strike.rightArmPitch() + "/" + strike.leftArmPitch());
        assertEquals(0f, strike.rightArmRoll(), 0.01f, "palms, not a corkscrew");
        assertEquals(0f, strike.leftArmRoll(), 0.01f);
        assertEquals(0f, strike.torsoYaw(), 0.01f, "the hips snap square behind both palms");
        assertHorseStance(strike, "charged strike");
        assertTrue(strike.rightLegRoll() > FireFistsAnimation.chargedReleasePoseAt(0f).rightLegRoll(),
                "the horse stance sinks deeper into the thrust");
        assertEquals(Ease.EASE_OUT_EXPO, keyAt(Clip.CHARGED_RELEASE, Channel.RIGHT_ARM_PITCH, 0.3f).ease(), "explosive out of the cock");
        assertEquals(0.4f, FireFistsAnimation.CHARGED_STRIKE_SECONDS, 0f, "0.3 s cock-back + a 2-tick thrust");
        FireFistsAnimation.Pose cock = FireFistsAnimation.chargedReleasePoseAt(0.3f), hold0 = FireFistsAnimation.chargedReleasePoseAt(0f);
        assertTrue(cock.rightArmPitch() > hold0.rightArmPitch() + 8f, "the fists draw further back at the cock");
        assertTrue(Math.abs(cock.torsoYaw()) > Math.abs(hold0.torsoYaw()) + 10f, "the hips wind further at the cock");
        assertTrue(cock.rightLegRoll() > hold0.rightLegRoll(), "the stance sinks deeper at the cock");
        // both arms move as one through the whole thrust and its recoil
        for (float t = 0f; t <= 0.75f + 1e-6f; t += 0.01f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.chargedReleasePoseAt(t);
            assertEquals(p.rightArmPitch(), p.leftArmPitch(), 0.01f, "t=" + t + ": a DOUBLE-palm thrust");
        }
        assertTrue(FireFistsAnimation.chargedReleasePoseAt(0.5f).rightArmPitch() < strike.rightArmPitch() - 10f,
                "the blast kicks both arms up");
        FireFistsAnimation.Pose home = FireFistsAnimation.chargedReleasePoseAt(0.95f);
        assertChambered(home.rightArmPitch(), home.rightArmRoll(), true, "charged snap-back right");
        assertChambered(home.leftArmPitch(), home.leftArmRoll(), false, "charged snap-back left");
        for (float c : channels(FireFistsAnimation.chargedReleasePoseAt(FireFistsAnimation.CHARGED_RELEASE_SECONDS))) {
            assertEquals(0f, c, 1e-4f, "the charged release ends at the vanilla pose");
        }
        assertTrue(FireFistsAnimation.CHARGED_RELEASE_SECONDS >= 1.0f, "a long follow-through");
    }

    private static void assertHorseStance(FireFistsAnimation.Pose p, String when) {
        assertTrue(p.rightLegRoll() >= 30f && p.leftLegRoll() <= -30f, when + ": legs splayed wide, got "
                + p.rightLegRoll() + "/" + p.leftLegRoll());
        assertEquals(0f, p.rightLegPitch(), 0.01f, when + ": horse stance feet level");
        assertEquals(0f, p.leftLegPitch(), 0.01f, when + ": horse stance feet level");
        assertTrue(p.bodyHeight() < -1.5f, when + ": deep, got " + p.bodyHeight());
    }

    private static void assertBowStance(FireFistsAnimation.Pose p, String when) {
        assertTrue(p.leftLegPitch() <= -35f, when + ": lead (left) leg well forward, got " + p.leftLegPitch());
        assertTrue(p.rightLegPitch() >= 30f, when + ": rear (right) leg well back, got " + p.rightLegPitch());
        assertTrue(p.rightLegRoll() >= 12f && p.rightLegRoll() <= 18f, when + ": roll for width, got " + p.rightLegRoll());
        assertEquals(-p.rightLegRoll(), p.leftLegRoll(), 0.01f, when + ": symmetric width");
        assertTrue(p.bodyHeight() < -1.5f, when + ": body sinks into the stance, got " + p.bodyHeight());
    }

    @Test
    void chargeLoopHoldsAWideDeepHorseStance() {
        for (float t = 0f; t <= FireFistsAnimation.CHARGE_LOOP_SECONDS + 1e-6f; t += 0.05f) {
            FireFistsAnimation.Pose p = FireFistsAnimation.chargeLoopPoseAt(t);
            String when = "charge t=" + t;
            assertHorseStance(p, when);
            assertEquals(p.rightLegRoll(), -p.leftLegRoll(), 0.01f, when + ": horse stance is symmetric");
            assertEquals(p.rightArmPitch(), p.leftArmPitch(), 0.01f, when + ": both fists chambered at the waist");
        }
        FireFistsAnimation.Pose start = FireFistsAnimation.chargeLoopPoseAt(0f);
        FireFistsAnimation.Pose mid = FireFistsAnimation.chargeLoopPoseAt(FireFistsAnimation.CHARGE_LOOP_SECONDS / 2f);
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
                FireFistsAnimation.releasePoseAt(0.05f),
                FireFistsAnimation.releasePoseAt(FireFistsAnimation.STRIKE_SECONDS),
                FireFistsAnimation.releasePoseAt(0.35f),
                FireFistsAnimation.chargeLoopPoseAt(0f),
                FireFistsAnimation.chargeLoopPoseAt(0.75f),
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
        float[] lengths = new float[Clip.values().length];
        for (Clip clip : Clip.values()) lengths[clip.ordinal()] = FireFistsAnimation.seconds(clip);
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
