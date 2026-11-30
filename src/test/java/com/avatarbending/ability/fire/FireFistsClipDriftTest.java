package com.avatarbending.ability.fire;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.fire.FireFistsAnimation.Clip;
import com.avatarbending.ability.fire.FireFistsAnimation.Pose;
import com.avatarbending.primitive.AnimationClipSet;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Vec3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Ruling P6: the three Fire Fists clips, loaded through playerAnimator's OWN parser
 * ({@code AnimationSerializing -> AnimationJson -> GeckoLibSerializer}) and played by its OWN
 * {@code KeyframeAnimationPlayer}, must match {@link FireFistsAnimation} on every channel at a dense
 * time grid (every quarter tick). Any drift in a JSON number, sign, ease or keyframe time fails here.
 * Scope (Northern Shaolin pass): the mirror models every channel that places the fist or the stance
 * (arms incl. yaw 0, torso yaw and roll, legs incl. yaw 0, shoulders, body); the cosmetic head offset
 * and torso lean are only checked to be keyed and small here and are pinned from JSON by
 * {@code FireFistsClipTest}.
 * The game is the ground truth; the Java (and Task 7's mirror of it) must show what the game plays.
 */
class FireFistsClipDriftTest {

    private static final float[] TICK_FRACTIONS = {0f, 0.25f, 0.5f, 0.75f};
    private static final float ROT_TOLERANCE = 1e-4f;   // radians (~0.006 deg)
    private static final float POS_TOLERANCE = 1e-4f;   // blocks (~0.002 px)

    private static KeyframeAnimation load(Clip clip) throws IOException {
        String path = "/assets/avatarbending/player_animation/" + clip.animationName() + ".json";
        try (InputStream in = FireFistsClipDriftTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing clip resource " + path);
            List<KeyframeAnimation> animations = AnimationSerializing.deserializeAnimation(in);
            assertEquals(1, animations.size(), path + " must hold exactly one animation");
            return animations.get(0);
        }
    }

    private static float seconds(Clip clip) {
        return FireFistsAnimation.seconds(clip);
    }

    @Test
    void windupPlaysExactlyLikeTheJava() throws IOException {
        assertClipMatches(Clip.WINDUP);
    }

    @Test
    void releasePlaysExactlyLikeTheJava() throws IOException {
        assertClipMatches(Clip.RELEASE);
    }

    @Test
    void chargedReleasePlaysExactlyLikeTheJava() throws IOException {
        assertClipMatches(Clip.CHARGED_RELEASE);
    }

    @Test
    void chargeLoopPlaysExactlyLikeTheJavaAcrossTwoPeriodsIncludingTheWrap() throws IOException {
        assertClipMatches(Clip.CHARGE_LOOP);
    }

    private static void assertClipMatches(Clip clip) throws IOException {
        KeyframeAnimation anim = load(clip);
        float length = seconds(clip);
        boolean loop = clip == Clip.CHARGE_LOOP;

        assertEquals(clip.animationName(), anim.extraData.get("name"), "animation key must be the clip name");
        assertEquals(loop, anim.isInfinite(), clip + " loop flag");
        assertEquals(Math.round(length * 20f), anim.endTick + 1, clip + " animation_length must match the Java seconds");
        assertFalse(anim.isEasingBefore, "the loader must keep the leaving-keyframe ease convention (P20)");

        KeyframeAnimationPlayer player = new KeyframeAnimationPlayer(anim);
        int lastTick = loop ? 2 * Math.round(length * 20f) : Math.round(length * 20f);
        for (int tick = 0; tick <= lastTick; tick++) {
            for (float fraction : TICK_FRACTIONS) {
                float t = (tick + fraction) / 20f;
                if (!loop && t > length + 1e-6f) break;
                player.setupAnim(fraction);
                Pose expected = loop ? FireFistsAnimation.chargeLoopPoseAt(t) : FireFistsAnimation.poseAt(clip, t);
                String at = clip + " t=" + t + " (tick " + tick + " + " + fraction + ")";
                assertPlayerMatches(player, fraction, expected, at);
            }
            player.tick();
        }
    }

    private static void assertPlayerMatches(KeyframeAnimationPlayer player, float delta, Pose p, String at) {
        assertRot(player, delta, "rightArm", p.rightArmPitch(), 0f, p.rightArmRoll(), at);
        assertRot(player, delta, "leftArm", p.leftArmPitch(), 0f, p.leftArmRoll(), at);
        // Arm pivots carried by the hip (P21). Absolute pixels: the loader adds the part defaults
        // right (-5, 2, 0) / left (5, 2, 0) to the JSON offsets (and negates Y for non-body parts,
        // which is 0 here) - this asserts both.
        assertPos(player, delta, "rightArm", -5f + p.rightShoulderX(), 2f, p.rightShoulderZ(), at);
        assertPos(player, delta, "leftArm", 5f + p.leftShoulderX(), 2f, p.leftShoulderZ(), at);
        // torsoYaw is "positive = into the punch"; the model's body.yRot is its negative. The
        // torso's pitch (a forward lean) is keyed but cosmetic - it does not carry the arm pivots in
        // the vanilla model - so the mirror does not model it; FireFistsClipTest pins it from JSON.
        Vec3f torso = player.get3DTransform("torso", TransformType.ROTATION, delta, new Vec3f(9f, 9f, 9f));
        assertEquals(Math.toRadians(-p.torsoYaw()), torso.getY().floatValue(), ROT_TOLERANCE, at + " torso yaw");
        assertEquals(0f, torso.getZ().floatValue(), ROT_TOLERANCE, at + " torso roll");
        assertNotEquals(9f, torso.getX().floatValue(), at + " torso pitch must be keyed");
        assertRot(player, delta, "rightLeg", p.rightLegPitch(), 0f, p.rightLegRoll(), at);
        assertRot(player, delta, "leftLeg", p.leftLegPitch(), 0f, p.leftLegRoll(), at);

        Vec3f body = player.get3DTransform("body", TransformType.POSITION, delta, Vec3f.ZERO);
        assertEquals(0f, body.getX().floatValue(), POS_TOLERANCE, at + " body x");
        assertEquals(p.bodyHeight() / 16f, body.getY().floatValue(), POS_TOLERANCE, at + " body y (blocks)");
        assertEquals(0f, body.getZ().floatValue(), POS_TOLERANCE, at + " body z");

        // The head IS keyed (an offset AdditiveHeadModifier adds to the look direction); it does not
        // move the fist, so the mirror does not model it and FireFistsClipTest pins it from JSON.
        // Here: it is keyed on every frame (a missing key would hand back the sentinel), and only
        // as a small offset, never a pose that could fight the player's mouse look.
        Vec3f sentinel = new Vec3f(9f, 9f, 9f);
        Vec3f head = player.get3DTransform("head", TransformType.ROTATION, delta, sentinel);
        for (float c : new float[] {head.getX().floatValue(), head.getY().floatValue(), head.getZ().floatValue()}) {
            assertTrue(Math.abs(c) <= Math.toRadians(25), at + " head offset must stay an offset (<= 25 deg), got " + c + " rad");
        }
    }

    private static void assertRot(KeyframeAnimationPlayer player, float delta, String part,
                                  float pitchDeg, float yawDeg, float rollDeg, String at) {
        // A sentinel "vanilla" value: a channel the clip failed to key would return it and fail.
        Vec3f vanilla = new Vec3f(9f, 9f, 9f);
        Vec3f r = player.get3DTransform(part, TransformType.ROTATION, delta, vanilla);
        assertEquals(Math.toRadians(pitchDeg), r.getX().floatValue(), ROT_TOLERANCE, at + " " + part + " pitch");
        assertEquals(Math.toRadians(yawDeg), r.getY().floatValue(), ROT_TOLERANCE, at + " " + part + " yaw");
        assertEquals(Math.toRadians(rollDeg), r.getZ().floatValue(), ROT_TOLERANCE, at + " " + part + " roll");
    }

    private static void assertPos(KeyframeAnimationPlayer player, float delta, String part,
                                  float x, float y, float z, String at) {
        Vec3f vanilla = new Vec3f(99f, 99f, 99f);   // sentinel: an unkeyed component would return it
        Vec3f v = player.get3DTransform(part, TransformType.POSITION, delta, vanilla);
        assertEquals(x, v.getX().floatValue(), 1e-3f, at + " " + part + " pivot x (px)");
        assertEquals(y, v.getY().floatValue(), 1e-3f, at + " " + part + " pivot y (px)");
        assertEquals(z, v.getZ().floatValue(), 1e-3f, at + " " + part + " pivot z (px)");
    }

    @Test
    void theAbilityBindingNamesExactlyTheseThreeClips() {
        Abilities.bootstrap();
        AnimationClipSet clips = Abilities.ANIMATIONS.get(Abilities.FIRE_FISTS.id()).orElseThrow();
        assertEquals("avatarbending:" + Clip.WINDUP.animationName(), clips.windup());
        assertEquals("avatarbending:" + Clip.CHARGE_LOOP.animationName(), clips.loop());
        assertEquals("avatarbending:" + Clip.RELEASE.animationName(), clips.release());
        assertNull(clips.modifier(), "Fire Fists has no modifier clip yet");
        assertEquals("avatarbending:" + Clip.CHARGED_RELEASE.animationName(),
                Abilities.ANIMATIONS.clipFor(Abilities.FIRE_FISTS.id(),
                        com.avatarbending.primitive.AnimationPhase.CHARGED_RELEASE).orElseThrow(),
                "a full charge plays the double-palm thrust");
    }
}
