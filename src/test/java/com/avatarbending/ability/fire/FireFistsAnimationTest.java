package com.avatarbending.ability.fire;

import com.avatarbending.ability.fire.FireFistsAnimation.Channel;
import com.avatarbending.ability.fire.FireFistsAnimation.Clip;
import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;

import static org.junit.jupiter.api.Assertions.*;

class FireFistsAnimationTest {

    // ---- the brief's five tests (values unchanged) ----

    @Test
    void windupStartsNeutralAndEndsInTheBowStance() {
        FireFistsAnimation.Pose start = FireFistsAnimation.windupPoseAt(0f);
        assertEquals(0f, start.rightArmPitch(), 0.01f);

        FireFistsAnimation.Pose end = FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS);
        assertEquals(-30f, end.rightArmPitch(), 0.01f);
        assertEquals(-15f, end.torsoYaw(), 0.01f, "hips wind back before the punch");
    }

    @Test
    void releasePeaksAtFullExtensionPastTheFirstFifthOfASecond() {
        FireFistsAnimation.Pose peak = FireFistsAnimation.releasePoseAt(0.2f);
        assertEquals(-90f, peak.rightArmPitch(), 0.01f, "full corkscrew extension");
        assertEquals(90f, peak.rightArmRoll(), 0.01f, "forearm rotates through the punch");
        assertEquals(20f, peak.torsoYaw(), 0.01f, "hip rotation drives the arm, at its peak here");
    }

    @Test
    void releaseHoldsTheExtensionBrieflyBeforeSnappingBack() {
        FireFistsAnimation.Pose held = FireFistsAnimation.releasePoseAt(0.3f);
        assertTrue(held.rightArmPitch() < -80f, "still extended during the held beat");

        FireFistsAnimation.Pose recovered = FireFistsAnimation.releasePoseAt(FireFistsAnimation.RELEASE_SECONDS);
        assertEquals(-20f, recovered.rightArmPitch(), 0.01f, "sharp snap-back, recover is this clip's tail");
        assertEquals(0f, recovered.rightArmRoll(), 0.01f);
    }

    @Test
    void offHandStaysChamberedAtTheRibsThroughoutTheRelease() {
        assertEquals(-25f, FireFistsAnimation.releasePoseAt(0f).leftArmPitch(), 0.01f);
        assertEquals(-25f, FireFistsAnimation.releasePoseAt(0.35f).leftArmPitch(), 0.01f);
        assertEquals(-25f, FireFistsAnimation.releasePoseAt(FireFistsAnimation.RELEASE_SECONDS).leftArmPitch(), 0.01f);
    }

    @Test
    void chargeLoopWrapsSeamlessly() {
        FireFistsAnimation.Pose atZero = FireFistsAnimation.chargeLoopPoseAt(0f);
        FireFistsAnimation.Pose atLoopEnd = FireFistsAnimation.chargeLoopPoseAt(FireFistsAnimation.CHARGE_LOOP_SECONDS);
        assertEquals(atZero.rightArmPitch(), atLoopEnd.rightArmPitch(), 0.01f);

        FireFistsAnimation.Pose deepInHorseStance = FireFistsAnimation.chargeLoopPoseAt(0.5f);
        assertTrue(deepInHorseStance.rightArmPitch() < atZero.rightArmPitch(),
                "the breathing cycle deepens the horse stance at its midpoint");
    }

    // ---- ease convention (P20): the explosive ease-out INTO full extension sits on t=0 ----

    @Test
    void releaseStrikeIsFrontLoadedEaseOutIntoFullExtension() {
        // -30 -> -90 over 0.0..0.2 with EASE_OUT_QUAD on the t=0 keyframe: at mid-segment the
        // arm is 75% of the way there (-75), not 50% (-60, linear) or 25% (-45, ease-in).
        assertEquals(-75f, FireFistsAnimation.releasePoseAt(0.1f).rightArmPitch(), 0.01f);
    }

    // ---- stance (P5): off-hand chamber, bow stance, horse stance, whole-body drop ----

    @Test
    void offHandChambersToTheRibsDuringTheWindup() {
        assertEquals(0f, FireFistsAnimation.windupPoseAt(0f).leftArmPitch(), 0.01f, "starts hanging");
        assertEquals(-25f, FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS).leftArmPitch(), 0.01f,
                "ends chambered at the ribs, where the release holds it");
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
                java.util.List<BoneKeyframe> keys = FireFistsAnimation.track(clip, channel).keyframes();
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
