package com.avatarbending.ability.fire;

import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import com.avatarbending.primitive.Ease;

import java.util.EnumMap;
import java.util.Map;

/**
 * Fire Fists' pose data (Fire spec, ability 1): "Bow stance, hip rotation drives a straight
 * corkscrew punch, off-hand chambered at the ribs, sharp snap-back. Charged: both fists chamber
 * at the waist in a deep horse stance." Northern Shaolin (master spec 7.1): whole-body rotation
 * driving the arm, explosive linear attack. The double-palm thrust of a fully charged release is
 * deferred to Plan 1D with the rest of Fire Fists' charge scaling.
 *
 * <p>Pure Java, no Minecraft or playerAnimator types. Written twice on purpose: here, and as the
 * three GeckoLib-format clips playerAnimator loads from
 * {@code assets/avatarbending/player_animation/fire_fists_{windup,release,charge_loop}.json}
 * (and mirrored by Task 7's Python preview). {@code FireFistsClipDriftTest} loads the JSON through
 * playerAnimator's own parser and player and fails if any number, sign, ease or time disagrees
 * with this class. JSON cannot carry comments; this javadoc is the reference for the conversion.
 *
 * <h2>Units and signs (every channel)</h2>
 * Rotation channels are degrees in the <b>vanilla {@code ModelPart} convention</b>, i.e. exactly
 * the {@code xRot/yRot/zRot} playerAnimator writes into the player model, except {@link
 * Pose#torsoYaw()} which keeps the brief's "positive = into the punch" meaning (see below).
 * <ul>
 *   <li><b>Pitch</b> (arms and legs, {@code xRot}): 0 = hanging straight down; <b>negative =
 *       swung forward</b> (vanilla zombie arms are -90), positive = swung back.</li>
 *   <li><b>Roll</b> ({@code zRot}): right arm: twist of the forearm about its own long axis once
 *       the arm points forward (the corkscrew). Legs: <b>right leg positive / left leg negative =
 *       splayed outward</b> (foot away from the body's centre line; vanilla's riding pose uses the
 *       same signs).</li>
 *   <li><b>torsoYaw</b>: <b>positive = right shoulder rotated forward, into the right-hand
 *       punch; negative = wound back</b>. The model's {@code body.yRot} is the NEGATIVE of this
 *       (vanilla {@code yRot > 0} swings the right shoulder, at x = -5 px, backwards: see
 *       {@code HumanoidModel.setupAttackAnimation}). The JSON therefore stores {@code -torsoYaw}.</li>
 *   <li><b>bodyHeight</b>: pixels (1/16 block) of whole-player vertical offset via the {@code body}
 *       bone; <b>negative = lowered</b>. Used to keep the soles on the ground when the legs swing
 *       (vanilla legs are 12 px and have no knee: a leg at angle a lifts its sole 12(1-cos a) px).
 *       Task 5B's fist anchor must add it to every limb's pivot height.</li>
 * </ul>
 * Every clip keys every channel (constant channels too) from t = 0, so the pose here is exactly
 * what the game renders; the {@code head} is never keyed, so looking always works. Unlisted
 * components of a keyed bone (arm/leg yaw, left-arm roll, torso pitch/roll, body x/z) are keyed 0.
 *
 * <h2>Verified against the shipped playerAnimator jar (javap -c -p, 1.0.2-rc1+1.20, patched)</h2>
 * <ul>
 *   <li><b>Rotation sign</b> - {@code core.data.gson.GeckoLibSerializer.readCollection}: for a
 *       {@code "rotation"} vector it negates components 0 and 1 (X, Y) <b>only when the bone is
 *       {@code body}</b> ({@code a[0] == builder.body.pitch && i != 2 -> fneg}); every other bone's
 *       rotation is stored as written. The brief's "X and Y are negated for every bone" is wrong for
 *       this jar. So for arms, legs and torso: JSON X = pitch, Y = yaw, Z = roll in the model
 *       convention above (JSON torso Y = -torsoYaw).</li>
 *   <li><b>Degrees to radians</b> - {@code StateCollection$State.addKeyFrame(int, float, Ease, int,
 *       boolean degrees)}: {@code if (degrees && isAngle) value *= 0.017453292f}; the loader passes
 *       {@code degrees = true}. Positions are not angles and are not scaled here.</li>
 *   <li><b>Rendering</b> - {@code impl.animation.AnimationApplier.updatePart} calls
 *       {@code ModelPart.setRotation(pitch, yaw, roll)} with the sampled radians directly (no sign
 *       change); {@code mixin.PlayerModelMixin.setEmote} maps parts {@code head, leftArm, rightArm,
 *       leftLeg, rightLeg} to the same-named vanilla parts and {@code torso} to vanilla
 *       {@code body}. The {@code body} bone instead moves the whole player in
 *       {@code mixin.PlayerRendererMixin.applyBodyTransforms}: {@code translate(x, y + 0.7, z)},
 *       rotate Z, Y, X, {@code translate(0, -0.7, 0)}, in entity space (+Y up).</li>
 *   <li><b>Position</b> - {@code readCollection} for {@code "position"} on {@code body}: divide by
 *       16 (pixels to blocks) and negate X only; on any other bone negate Y. So JSON body
 *       {@code "position": [0, bodyHeight, 0]} renders as {@code bodyHeight/16} blocks up.</li>
 *   <li><b>Easing</b> - {@code readDataAtTick}: a keyframe's {@code "easing"} string goes through
 *       {@code core.util.Easing.easeFromString}: {@code "step"} = CONSTANT; otherwise strip a
 *       leading "ease" (case-insensitive), upper-case, {@code Ease.valueOf}; <b>any unknown name
 *       silently becomes LINEAR</b> (exception caught). {@code "easeOutQuad"} -> OUTQUAD,
 *       {@code "easeInQuad"} -> INQUAD, {@code "easeInOutQuad"} -> INOUTQUAD. No {@code "easing"}
 *       = LINEAR. A bare-array keyframe ({@code "0.3": [x,y,z]}) is CONSTANT - always use
 *       {@code {"vector": [...]}}. The ease on keyframe A shapes the segment A -> next
 *       ({@code KeyframeAnimationPlayer$Axis.getValueFromKeyframes}, {@code isEasingBefore}
 *       false and never set by this loader): the ease LEAVING a keyframe, as in {@link BoneTrack}.</li>
 *   <li><b>Time</b> - keyframe tick = {@code (int)(Float.parseFloat(key) * 20f)}, so every time
 *       here is a whole tick. {@code endTick = ceil(animation_length * 20) - 1};
 *       {@code KeyframeAnimation}'s constructor sets {@code stopTick = endTick + 3} when unset.</li>
 *   <li><b>Loop</b> - {@code "loop": true} (JSON boolean) sets {@code isLooped}, which becomes
 *       {@code KeyframeAnimation.isInfinite}; {@code returnToTick} stays 0, so the player wraps from
 *       {@code endTick} (19 for a 1.0 s clip) back to tick 0 and interpolates 19 -> 20 toward the
 *       1.0 s keyframe, which equals the t = 0 keyframe: seamless.</li>
 *   <li><b>Bone names</b> - {@code snake2Camel} on each {@code "bones"} key ({@code right_arm} ->
 *       {@code rightArm}), then {@code AnimationBuilder.getOrCreatePart}. The animation's key under
 *       {@code "animations"} becomes {@code AnimationBuilder.name}.</li>
 * </ul>
 */
public final class FireFistsAnimation {
    private FireFistsAnimation() {}

    public static final float WINDUP_SECONDS = 0.5f;
    public static final float RELEASE_SECONDS = 0.7f;
    public static final float CHARGE_LOOP_SECONDS = 1.0f;

    /** The three clips, in the order of the JSON files' animation names. */
    public enum Clip {
        WINDUP("fire_fists_windup"),
        RELEASE("fire_fists_release"),
        CHARGE_LOOP("fire_fists_charge_loop");

        private final String animationName;

        Clip(String animationName) { this.animationName = animationName; }

        /** The key under {@code "animations"} in the JSON (and the JSON file's base name). */
        public String animationName() { return animationName; }
    }

    /** One animated number of the {@link Pose}, in Pose component order. */
    public enum Channel {
        RIGHT_ARM_PITCH("rightArmPitch"),
        RIGHT_ARM_ROLL("rightArmRoll"),
        LEFT_ARM_PITCH("leftArmPitch"),
        TORSO_YAW("torsoYaw"),
        RIGHT_LEG_PITCH("rightLegPitch"),
        RIGHT_LEG_ROLL("rightLegRoll"),
        LEFT_LEG_PITCH("leftLegPitch"),
        LEFT_LEG_ROLL("leftLegRoll"),
        BODY_HEIGHT("bodyHeight");

        private final String poseComponent;

        Channel(String poseComponent) { this.poseComponent = poseComponent; }

        public String poseComponent() { return poseComponent; }
    }

    /**
     * A sampled pose. Units and signs: see the class javadoc. The first four components are the
     * brief's, in its order; the stance components (P5) follow.
     *
     * @param rightArmPitch degrees, 0 = hanging, negative = raised forward
     * @param rightArmRoll  degrees of forearm corkscrew, 0 = neutral
     * @param leftArmPitch  degrees, 0 = hanging, negative = raised forward (-25 = chambered at the ribs)
     * @param torsoYaw      degrees, negative = wound back, positive = rotated into the punch
     * @param rightLegPitch degrees, negative = forward, positive = back (rear leg of the bow stance)
     * @param rightLegRoll  degrees, positive = splayed outward
     * @param leftLegPitch  degrees, negative = forward (lead leg of the bow stance), positive = back
     * @param leftLegRoll   degrees, negative = splayed outward
     * @param bodyHeight    pixels (1/16 block) of whole-player offset, negative = lowered
     */
    public record Pose(float rightArmPitch, float rightArmRoll, float leftArmPitch, float torsoYaw,
                       float rightLegPitch, float rightLegRoll, float leftLegPitch, float leftLegRoll,
                       float bodyHeight) {}

    // Stance numbers. Rationale: vanilla legs are 12 px with no knee, so "deep" can only come from
    // spreading the legs and dropping the body by exactly the sole lift 12*(1-cos a):
    //   24 deg -> 1.04 px, 26 deg -> 1.21 px. Bow and horse stance both use 24 deg with a 1.0 px drop;
    // the horse stance "breathes" to 26 deg / 1.2 px. Wider legs would need a larger drop than a
    // clean pixel count and start to read as a split rather than a stance.
    private static final float STANCE_LEG_DEG = 24f;
    private static final float STANCE_DROP_PX = -1.0f;
    private static final float HORSE_BREATH_LEG_DEG = 26f;
    private static final float HORSE_BREATH_DROP_PX = -1.2f;

    private static final Map<Clip, Map<Channel, BoneTrack>> TRACKS = new EnumMap<>(Clip.class);

    private static BoneKeyframe k(float t, float v, Ease ease) { return new BoneKeyframe(t, v, ease); }

    /** A held value, keyed at both ends of the clip exactly as the JSON keys it. */
    private static BoneTrack constant(float v, float clipSeconds) {
        return new BoneTrack(k(0f, v, Ease.LINEAR), k(clipSeconds, v, Ease.LINEAR));
    }

    static {
        // Eases sit on the keyframe that STARTS the motion they shape (P20: segment A->B uses A's
        // ease, like playerAnimator). The JSON puts the same "easing" on the same keyframe.

        // --- windup: chamber to the ribs, hips wind back, step into a left-lead bow stance ---
        Map<Channel, BoneTrack> windup = new EnumMap<>(Channel.class);
        windup.put(Channel.RIGHT_ARM_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, -35f, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, -30f, Ease.LINEAR)));
        windup.put(Channel.RIGHT_ARM_ROLL, constant(0f, WINDUP_SECONDS));
        windup.put(Channel.LEFT_ARM_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, -25f, Ease.LINEAR),
                k(0.5f, -25f, Ease.LINEAR)));
        windup.put(Channel.TORSO_YAW, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, -15f, Ease.LINEAR)));
        windup.put(Channel.RIGHT_LEG_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, STANCE_LEG_DEG, Ease.LINEAR),
                k(0.5f, STANCE_LEG_DEG, Ease.LINEAR)));
        windup.put(Channel.RIGHT_LEG_ROLL, constant(0f, WINDUP_SECONDS));
        windup.put(Channel.LEFT_LEG_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, -STANCE_LEG_DEG, Ease.LINEAR),
                k(0.5f, -STANCE_LEG_DEG, Ease.LINEAR)));
        windup.put(Channel.LEFT_LEG_ROLL, constant(0f, WINDUP_SECONDS));
        windup.put(Channel.BODY_HEIGHT, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, STANCE_DROP_PX, Ease.LINEAR),
                k(0.5f, STANCE_DROP_PX, Ease.LINEAR)));
        TRACKS.put(Clip.WINDUP, windup);

        // --- release: corkscrew punch, held beat at full extension, sharp snap-back (= recover) ---
        Map<Channel, BoneTrack> release = new EnumMap<>(Channel.class);
        release.put(Channel.RIGHT_ARM_PITCH, new BoneTrack(
                k(0.0f, -30f, Ease.EASE_OUT_QUAD),   // explosive ease-out INTO full extension
                k(0.2f, -90f, Ease.EASE_IN_QUAD),
                k(0.35f, -85f, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, -20f, Ease.LINEAR)));
        release.put(Channel.RIGHT_ARM_ROLL, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                // flat 0.2 -> 0.35, so this ease changes nothing; it equals the pitch's because a
                // JSON keyframe's "easing" applies to the whole [pitch, yaw, roll] vector
                k(0.2f, 90f, Ease.EASE_IN_QUAD),
                k(0.35f, 90f, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.LEFT_ARM_PITCH, new BoneTrack(
                k(0.0f, -25f, Ease.LINEAR),
                k(0.7f, -25f, Ease.LINEAR)));
        release.put(Channel.TORSO_YAW, new BoneTrack(
                k(0.0f, -15f, Ease.EASE_OUT_QUAD),
                k(0.2f, 20f, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.RIGHT_LEG_PITCH, new BoneTrack(
                k(0.0f, STANCE_LEG_DEG, Ease.LINEAR),
                k(0.35f, STANCE_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.RIGHT_LEG_ROLL, constant(0f, RELEASE_SECONDS));
        release.put(Channel.LEFT_LEG_PITCH, new BoneTrack(
                k(0.0f, -STANCE_LEG_DEG, Ease.LINEAR),
                k(0.35f, -STANCE_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.LEFT_LEG_ROLL, constant(0f, RELEASE_SECONDS));
        release.put(Channel.BODY_HEIGHT, new BoneTrack(
                k(0.0f, STANCE_DROP_PX, Ease.LINEAR),
                k(0.35f, STANCE_DROP_PX, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        TRACKS.put(Clip.RELEASE, release);

        // --- charge loop: deep horse stance, both fists at the waist, subtle breathing ---
        Map<Channel, BoneTrack> charge = new EnumMap<>(Channel.class);
        BoneTrack chargeArmPitch = new BoneTrack(
                k(0.0f, -40f, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, -44f, Ease.EASE_IN_OUT_QUAD),
                k(1.0f, -40f, Ease.LINEAR));
        charge.put(Channel.RIGHT_ARM_PITCH, chargeArmPitch);
        charge.put(Channel.RIGHT_ARM_ROLL, constant(0f, CHARGE_LOOP_SECONDS));
        charge.put(Channel.LEFT_ARM_PITCH, chargeArmPitch);
        charge.put(Channel.TORSO_YAW, constant(0f, CHARGE_LOOP_SECONDS));
        charge.put(Channel.RIGHT_LEG_PITCH, constant(0f, CHARGE_LOOP_SECONDS));
        charge.put(Channel.RIGHT_LEG_ROLL, new BoneTrack(
                k(0.0f, STANCE_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, HORSE_BREATH_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(1.0f, STANCE_LEG_DEG, Ease.LINEAR)));
        charge.put(Channel.LEFT_LEG_PITCH, constant(0f, CHARGE_LOOP_SECONDS));
        charge.put(Channel.LEFT_LEG_ROLL, new BoneTrack(
                k(0.0f, -STANCE_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, -HORSE_BREATH_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(1.0f, -STANCE_LEG_DEG, Ease.LINEAR)));
        charge.put(Channel.BODY_HEIGHT, new BoneTrack(
                k(0.0f, STANCE_DROP_PX, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, HORSE_BREATH_DROP_PX, Ease.EASE_IN_OUT_QUAD),
                k(1.0f, STANCE_DROP_PX, Ease.LINEAR)));
        TRACKS.put(Clip.CHARGE_LOOP, charge);
    }

    /** The authored track for one channel of one clip (every clip keys every channel from t=0). */
    public static BoneTrack track(Clip clip, Channel channel) {
        return TRACKS.get(clip).get(channel);
    }

    /** The pose of {@code clip} at {@code t} seconds from its start (no loop wrapping). */
    public static Pose poseAt(Clip clip, float t) {
        Map<Channel, BoneTrack> m = TRACKS.get(clip);
        return new Pose(
                m.get(Channel.RIGHT_ARM_PITCH).sample(t),
                m.get(Channel.RIGHT_ARM_ROLL).sample(t),
                m.get(Channel.LEFT_ARM_PITCH).sample(t),
                m.get(Channel.TORSO_YAW).sample(t),
                m.get(Channel.RIGHT_LEG_PITCH).sample(t),
                m.get(Channel.RIGHT_LEG_ROLL).sample(t),
                m.get(Channel.LEFT_LEG_PITCH).sample(t),
                m.get(Channel.LEFT_LEG_ROLL).sample(t),
                m.get(Channel.BODY_HEIGHT).sample(t));
    }

    public static Pose windupPoseAt(float t) {
        return poseAt(Clip.WINDUP, t);
    }

    public static Pose releasePoseAt(float t) {
        return poseAt(Clip.RELEASE, t);
    }

    /** Wraps {@code t} into one loop period; the 1.0 s keyframe equals the 0 s one, so it is seamless. */
    public static Pose chargeLoopPoseAt(float t) {
        return poseAt(Clip.CHARGE_LOOP, t % CHARGE_LOOP_SECONDS);
    }
}
