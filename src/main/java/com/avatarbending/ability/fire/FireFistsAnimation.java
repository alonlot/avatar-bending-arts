package com.avatarbending.ability.fire;

import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import com.avatarbending.primitive.Ease;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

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
 * {@code ModelPart} composes them as {@code rotationZYX(zRot, yRot, xRot)}: a limb vector is
 * pitched first, then yawed, then rolled about the PARENT's Z axis.
 * <ul>
 *   <li><b>Pitch</b> (arms and legs, {@code xRot}): 0 = hanging straight down; <b>negative =
 *       swung forward</b> (vanilla zombie arms are -90), positive = swung back.</li>
 *   <li><b>Roll</b> ({@code zRot}): right limbs positive / left limbs negative = <b>swung
 *       outward</b> (away from the body's centre line; vanilla's riding pose uses the same signs).
 *       Because roll is applied about the parent's Z axis after the pitch, it is a <b>twist about the
 *       arm's own long axis only when the arm points straight forward (pitch -90)</b>; at any other
 *       pitch it swings a 10 px arm's end sideways by {@code 10 * cos(pitch) * sin(roll)} px. The
 *       corkscrew therefore turns only while the pitch is within 15 deg of -90 (0.1-0.2 s on the
 *       way out, 0.35-0.45 s on the way back), which keeps the fist within 1 px of a straight line
 *       through the whole release (tested).</li>
 *   <li><b>Chamber</b> ("off-hand chambered at the ribs", "both fists chamber at the waist"): the
 *       vanilla arm is rigid, so a chamber is approximated as the fist drawn back to the hip with the
 *       elbow behind the body: pitch <b>+20</b> (the charge loop breathes 18..24) and a <b>5 deg
 *       outward roll</b> so the fist clears the thigh. A forward pitch (the plan's -25..-40) puts the
 *       fist in front of the belly, which reads as a reach, not a chamber (ruling P22).</li>
 *   <li><b>torsoYaw</b>: <b>positive = right shoulder rotated forward, into the right-hand
 *       punch; negative = wound back</b>. The model's {@code body.yRot} is the NEGATIVE of this
 *       (vanilla {@code yRot > 0} swings the right shoulder, at x = -5 px, backwards: see
 *       {@code HumanoidModel.setupAttackAnimation}). The JSON therefore stores {@code -torsoYaw}.</li>
 *   <li><b>Shoulder offsets</b> ({@code right/leftShoulderX/Z}): pixels added to the arm pivots'
 *       vanilla positions (right (-5, 2, 0), left (5, 2, 0); model space: -X = the player's right,
 *       -Z = forward, +Z = back), so the hip rotation carries the arms. Vanilla's own
 *       shoulder-on-torso formula with {@code theta = body.yRot = -torsoYaw}: see
 *       {@link #shoulderOffset(float)}. Keyed at the torso's keyframe times with the torso's eases,
 *       so between keys they follow the formula only approximately (within 0.3 px, tested). The
 *       arms' yRot is deliberately NOT turned with the torso: under ZYX with a 90 deg roll that
 *       would tilt the fist (ruling P21).</li>
 *   <li><b>bodyHeight</b>: pixels (1/16 block) of whole-player vertical offset via the {@code body}
 *       bone; <b>negative = lowered</b>. Used to keep the soles on the ground when the legs swing
 *       (vanilla legs are 12 px and have no knee: a leg at angle a lifts its sole 12(1-cos a) px).
 *       Task 5B's fist anchor must add it to every limb's pivot height.</li>
 * </ul>
 * Every clip keys every channel (constant channels too) from t = 0, and channels that share one
 * JSON vector share keyframe times and eases, so <b>up to each clip's last keyframe</b> the pose
 * here is what the game renders. <b>After the last keyframe it is not</b>: a non-looping clip holds
 * that pose for one tick (to {@code endTick}) and then fades to the vanilla pose by
 * {@code endTick + 3}, while {@link BoneTrack} holds forever. The {@code head} is never keyed, so
 * looking always works. Unlisted components of a keyed bone (arm/leg yaw, torso pitch/roll, arm
 * position Y, body x/z) are keyed 0.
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
 *       change) and writes the sampled position into {@code ModelPart.x/y/z};
 *       {@code mixin.PlayerModelMixin.setEmote} maps parts {@code head, leftArm, rightArm,
 *       leftLeg, rightLeg} to the same-named vanilla parts and {@code torso} to vanilla
 *       {@code body}. The {@code body} bone instead moves the whole player in
 *       {@code mixin.PlayerRendererMixin.applyBodyTransforms}: {@code translate(x, y + 0.7, z)},
 *       rotate Z, Y, X, {@code translate(0, -0.7, 0)}, in entity space (+Y up).</li>
 *   <li><b>Position</b> - {@code readCollection} for {@code "position"} on {@code body}: divide by
 *       16 (pixels to blocks) and negate X only; on any other bone negate Y; then add the part's
 *       default ({@code AnimationBuilder}: rightArm (-5, 2, 0), leftArm (5, 2, 0)). So JSON body
 *       {@code "position": [0, bodyHeight, 0]} renders as {@code bodyHeight/16} blocks up, and JSON
 *       arm {@code "position": [dx, 0, dz]} puts the pivot at (default.x + dx, 2, dz) pixels
 *       (both confirmed by the drift test).</li>
 *   <li><b>Easing</b> - {@code readDataAtTick}: a keyframe's {@code "easing"} string goes through
 *       {@code core.util.Easing.easeFromString}: {@code "step"} = CONSTANT; otherwise strip a
 *       leading "ease" (case-insensitive), upper-case, {@code Ease.valueOf}; <b>any unknown name
 *       silently becomes LINEAR</b> (exception caught). {@code "easeOutQuad"} -> OUTQUAD,
 *       {@code "easeInQuad"} -> INQUAD, {@code "easeInOutQuad"} -> INOUTQUAD. No {@code "easing"}
 *       = LINEAR. One {@code "easing"} applies to all three components of that keyframe's vector.
 *       A bare-array keyframe ({@code "0.3": [x,y,z]}) is CONSTANT - always use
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

    /**
     * Seconds into the RELEASE clip at which the blow lands: the full-extension keyframe, where
     * the arm reaches pitch -90 and the corkscrew roll completes. Plan amendment B / ruling P14
     * delays the cast's {@code VfxSpec} on the CLIENT by exactly this much (4 ticks), and
     * {@code FistAnchor} is evaluated against {@code releasePoseAt(STRIKE_SECONDS)}, so the flame
     * leaves the fist on the beat the punch lands instead of on packet arrival. Whole ticks: the
     * clip loader truncates keyframe times to ticks, so an off-tick value here would silently
     * disagree with the JSON.
     */
    public static final float STRIKE_SECONDS = 0.2f;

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
        BODY_HEIGHT("bodyHeight"),
        LEFT_ARM_ROLL("leftArmRoll"),
        RIGHT_SHOULDER_X("rightShoulderX"),
        RIGHT_SHOULDER_Z("rightShoulderZ"),
        LEFT_SHOULDER_X("leftShoulderX"),
        LEFT_SHOULDER_Z("leftShoulderZ");

        private final String poseComponent;

        Channel(String poseComponent) { this.poseComponent = poseComponent; }

        public String poseComponent() { return poseComponent; }
    }

    /**
     * A sampled pose. Units and signs: see the class javadoc. The first four components are the
     * brief's, in its order; the stance components (P5) and the fix-round channels (P21/P22)
     * follow, appended so earlier indices never move.
     *
     * @param rightArmPitch  degrees, 0 = hanging, negative = raised forward, +20 = chambered at the hip
     * @param rightArmRoll   degrees, positive = outward; 90 at pitch -90 = the corkscrew twist
     * @param leftArmPitch   degrees, 0 = hanging, negative = raised forward, +20 = chambered
     * @param torsoYaw       degrees, negative = wound back, positive = rotated into the punch
     * @param rightLegPitch  degrees, negative = forward, positive = back (rear leg of the bow stance)
     * @param rightLegRoll   degrees, positive = splayed outward
     * @param leftLegPitch   degrees, negative = forward (lead leg of the bow stance), positive = back
     * @param leftLegRoll    degrees, negative = splayed outward
     * @param bodyHeight     pixels (1/16 block) of whole-player offset, negative = lowered
     * @param leftArmRoll    degrees, negative = outward
     * @param rightShoulderX pixels added to the right arm pivot's x (-5); see {@link #shoulderOffset}
     * @param rightShoulderZ pixels added to the right arm pivot's z (0); positive = back
     * @param leftShoulderX  pixels added to the left arm pivot's x (5)
     * @param leftShoulderZ  pixels added to the left arm pivot's z (0); positive = back
     */
    public record Pose(float rightArmPitch, float rightArmRoll, float leftArmPitch, float torsoYaw,
                       float rightLegPitch, float rightLegRoll, float leftLegPitch, float leftLegRoll,
                       float bodyHeight, float leftArmRoll,
                       float rightShoulderX, float rightShoulderZ, float leftShoulderX, float leftShoulderZ) {}

    /** Distance from the torso's yaw axis to each arm pivot in the vanilla model, in pixels. */
    public static final float SHOULDER_RADIUS_PX = 5f;

    /**
     * Where the torso's yaw carries the RIGHT arm pivot, as {@code {dx, dz}} pixels added to its
     * vanilla position (-5, 2, 0). Vanilla's formula ({@code HumanoidModel.setupAttackAnimation}:
     * {@code rightArm.x = -cos(body.yRot) * 5; rightArm.z = sin(body.yRot) * 5}) with
     * {@code body.yRot = -torsoYaw}. The left arm is the mirror image: {@code {-dx, -dz}}.
     */
    public static float[] shoulderOffset(float torsoYawDegrees) {
        double theta = Math.toRadians(-torsoYawDegrees);
        return new float[] {
                (float) (SHOULDER_RADIUS_PX - SHOULDER_RADIUS_PX * Math.cos(theta)),
                (float) (SHOULDER_RADIUS_PX * Math.sin(theta))};
    }

    // Chamber (P22): fist drawn back to the hip, elbow behind the body, rigid-arm approximation.
    private static final float CHAMBER_PITCH = 20f;
    private static final float CHAMBER_ROLL = 5f;          // outward: right +, left -
    // Snap-back end (P22): past hanging and back toward the chamber, so the retraction reads as the
    // fist returning to the hip; it stops 10 deg short of the chamber so the post-clip fade to the
    // vanilla pose (about 0) is a small settle, not a second forward swing.
    private static final float RECOVER_PITCH = 10f;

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

    /** A track with {@code template}'s keyframe times and eases, every value mapped by {@code f}. */
    private static BoneTrack mapped(BoneTrack template, DoubleUnaryOperator f) {
        List<BoneKeyframe> out = new ArrayList<>();
        for (BoneKeyframe key : template.keyframes()) {
            out.add(k(key.timeSeconds(), (float) f.applyAsDouble(key.valueDegrees()), key.ease()));
        }
        return new BoneTrack(out.toArray(new BoneKeyframe[0]));
    }

    /** A held value keyed at exactly the times (and with the eases) of its JSON vector partner. */
    private static BoneTrack flat(BoneTrack partner, float v) {
        return mapped(partner, x -> v);
    }

    /** Torso yaw plus the four shoulder channels it drives (P21), keyed at the torso's keys. */
    private static void putTorso(Map<Channel, BoneTrack> clip, BoneTrack torsoYaw) {
        clip.put(Channel.TORSO_YAW, torsoYaw);
        clip.put(Channel.RIGHT_SHOULDER_X, mapped(torsoYaw, y -> shoulderOffset((float) y)[0]));
        clip.put(Channel.RIGHT_SHOULDER_Z, mapped(torsoYaw, y -> shoulderOffset((float) y)[1]));
        clip.put(Channel.LEFT_SHOULDER_X, mapped(torsoYaw, y -> -shoulderOffset((float) y)[0]));
        clip.put(Channel.LEFT_SHOULDER_Z, mapped(torsoYaw, y -> -shoulderOffset((float) y)[1]));
    }

    static {
        // Eases sit on the keyframe that STARTS the motion they shape (P20: segment A->B uses A's
        // ease, like playerAnimator). The JSON puts the same "easing" on the same keyframe, and one
        // "easing" covers a whole [x, y, z] vector, so vector partners share times and eases.

        // --- windup: both fists chamber at the hip, hips wind back, step into a left-lead bow stance ---
        Map<Channel, BoneTrack> windup = new EnumMap<>(Channel.class);
        windup.put(Channel.RIGHT_ARM_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, CHAMBER_PITCH + 5f, Ease.EASE_IN_OUT_QUAD),   // draw back past the chamber, settle
                k(0.5f, CHAMBER_PITCH, Ease.LINEAR)));
        windup.put(Channel.RIGHT_ARM_ROLL, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, CHAMBER_ROLL, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, CHAMBER_ROLL, Ease.LINEAR)));
        windup.put(Channel.LEFT_ARM_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, CHAMBER_PITCH, Ease.LINEAR),
                k(0.5f, CHAMBER_PITCH, Ease.LINEAR)));
        windup.put(Channel.LEFT_ARM_ROLL, mapped(windup.get(Channel.LEFT_ARM_PITCH),
                v -> v == 0 ? 0f : -CHAMBER_ROLL));
        putTorso(windup, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, -15f, Ease.LINEAR)));
        windup.put(Channel.RIGHT_LEG_PITCH, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, STANCE_LEG_DEG, Ease.LINEAR),
                k(0.5f, STANCE_LEG_DEG, Ease.LINEAR)));
        windup.put(Channel.RIGHT_LEG_ROLL, flat(windup.get(Channel.RIGHT_LEG_PITCH), 0f));
        windup.put(Channel.LEFT_LEG_PITCH, mapped(windup.get(Channel.RIGHT_LEG_PITCH), v -> -v));
        windup.put(Channel.LEFT_LEG_ROLL, flat(windup.get(Channel.LEFT_LEG_PITCH), 0f));
        windup.put(Channel.BODY_HEIGHT, new BoneTrack(
                k(0.0f, 0f, Ease.EASE_OUT_QUAD),
                k(0.3f, STANCE_DROP_PX, Ease.LINEAR),
                k(0.5f, STANCE_DROP_PX, Ease.LINEAR)));
        TRACKS.put(Clip.WINDUP, windup);

        // --- release: straight corkscrew punch, held beat at full extension, snap-back (= recover) ---
        // The roll (corkscrew) turns only while the pitch is within 15 deg of -90 (P21).
        Map<Channel, BoneTrack> release = new EnumMap<>(Channel.class);
        release.put(Channel.RIGHT_ARM_PITCH, new BoneTrack(
                k(0.0f, CHAMBER_PITCH, Ease.EASE_OUT_QUAD),   // explosive out of the chamber
                k(0.1f, -75f, Ease.EASE_OUT_QUAD),            // ease-out INTO full extension
                k(STRIKE_SECONDS, -90f, Ease.EASE_IN_QUAD),   // held beat: the strike
                k(0.35f, -85f, Ease.LINEAR),                  // untwist before dropping below -75
                k(0.45f, -82f, Ease.EASE_IN_OUT_QUAD),        // sharp snap-back toward the chamber
                k(0.7f, RECOVER_PITCH, Ease.LINEAR)));
        release.put(Channel.RIGHT_ARM_ROLL, new BoneTrack(
                k(0.0f, CHAMBER_ROLL, Ease.EASE_OUT_QUAD),
                k(0.1f, 0f, Ease.EASE_OUT_QUAD),
                k(STRIKE_SECONDS, 90f, Ease.EASE_IN_QUAD),
                k(0.35f, 90f, Ease.LINEAR),
                k(0.45f, 0f, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.LEFT_ARM_PITCH, new BoneTrack(
                k(0.0f, CHAMBER_PITCH, Ease.LINEAR),
                k(0.7f, CHAMBER_PITCH, Ease.LINEAR)));
        release.put(Channel.LEFT_ARM_ROLL, flat(release.get(Channel.LEFT_ARM_PITCH), -CHAMBER_ROLL));
        putTorso(release, new BoneTrack(
                k(0.0f, -15f, Ease.EASE_OUT_QUAD),
                k(0.15f, 20f, Ease.EASE_IN_OUT_QUAD),         // hip leads the arm by one tick (P23)
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.RIGHT_LEG_PITCH, new BoneTrack(
                k(0.0f, STANCE_LEG_DEG, Ease.LINEAR),
                k(0.35f, STANCE_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        release.put(Channel.RIGHT_LEG_ROLL, flat(release.get(Channel.RIGHT_LEG_PITCH), 0f));
        release.put(Channel.LEFT_LEG_PITCH, mapped(release.get(Channel.RIGHT_LEG_PITCH), v -> -v));
        release.put(Channel.LEFT_LEG_ROLL, flat(release.get(Channel.LEFT_LEG_PITCH), 0f));
        release.put(Channel.BODY_HEIGHT, new BoneTrack(
                k(0.0f, STANCE_DROP_PX, Ease.LINEAR),
                k(0.35f, STANCE_DROP_PX, Ease.EASE_IN_OUT_QUAD),
                k(0.7f, 0f, Ease.LINEAR)));
        TRACKS.put(Clip.RELEASE, release);

        // --- charge loop: deep horse stance, both fists chambered at the waist, subtle breathing ---
        Map<Channel, BoneTrack> charge = new EnumMap<>(Channel.class);
        BoneTrack chargeArmPitch = new BoneTrack(
                k(0.0f, CHAMBER_PITCH - 2f, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, CHAMBER_PITCH + 4f, Ease.EASE_IN_OUT_QUAD),   // elbows draw back on the in-breath
                k(1.0f, CHAMBER_PITCH - 2f, Ease.LINEAR));
        charge.put(Channel.RIGHT_ARM_PITCH, chargeArmPitch);
        charge.put(Channel.RIGHT_ARM_ROLL, flat(chargeArmPitch, CHAMBER_ROLL));
        charge.put(Channel.LEFT_ARM_PITCH, chargeArmPitch);
        charge.put(Channel.LEFT_ARM_ROLL, flat(chargeArmPitch, -CHAMBER_ROLL));
        putTorso(charge, new BoneTrack(
                k(0.0f, 0f, Ease.LINEAR),
                k(1.0f, 0f, Ease.LINEAR)));
        BoneTrack horseRightRoll = new BoneTrack(
                k(0.0f, STANCE_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(0.5f, HORSE_BREATH_LEG_DEG, Ease.EASE_IN_OUT_QUAD),
                k(1.0f, STANCE_LEG_DEG, Ease.LINEAR));
        charge.put(Channel.RIGHT_LEG_ROLL, horseRightRoll);
        charge.put(Channel.RIGHT_LEG_PITCH, flat(horseRightRoll, 0f));
        charge.put(Channel.LEFT_LEG_ROLL, mapped(horseRightRoll, v -> -v));
        charge.put(Channel.LEFT_LEG_PITCH, flat(horseRightRoll, 0f));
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
                m.get(Channel.BODY_HEIGHT).sample(t),
                m.get(Channel.LEFT_ARM_ROLL).sample(t),
                m.get(Channel.RIGHT_SHOULDER_X).sample(t),
                m.get(Channel.RIGHT_SHOULDER_Z).sample(t),
                m.get(Channel.LEFT_SHOULDER_X).sample(t),
                m.get(Channel.LEFT_SHOULDER_Z).sample(t));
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
