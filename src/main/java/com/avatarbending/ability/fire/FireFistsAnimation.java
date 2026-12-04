package com.avatarbending.ability.fire;

import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import com.avatarbending.primitive.Ease;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Fire Fists' pose data (Fire spec, ability 1): "Bow stance, hip rotation drives a straight
 * corkscrew punch, off-hand chambered at the ribs, sharp snap-back. Charged: both fists chamber
 * at the waist in a deep horse stance." Northern Shaolin (master spec 7.1): whole-body rotation
 * driving the arm, explosive linear attack. The Northern Shaolin pass reads it as the classic
 * horse-to-bow punch: the windup and the charge loop hold the deep horse stance with both fists at
 * the waist, the release pivots into a left-lead bow stance behind the straight corkscrew punch.
 * The double-palm thrust of a fully charged release is still not animated: Fire Fists has ONE
 * release clip for a tap and a full charge, and the client cannot yet pick a clip by charge.
 *
 * <p>Pure Java, no Minecraft or playerAnimator types. The source of truth is the generator module
 * {@code build_scripts/fire_anim/families/fire_fists.py}, which writes the three GeckoLib-format
 * clips playerAnimator loads from
 * {@code assets/avatarbending/player_animation/fire_fists_{windup,release,charge_loop}.json}; this
 * class mirrors the channels that place the fist ({@code FistAnchor}, the charge embers) and the
 * stance, and so does {@code build_scripts/anim_preview/fire_fists_pose.py}. {@code
 * FireFistsClipDriftTest} loads the JSON through playerAnimator's own parser and player and fails
 * if any mirrored number, sign, ease or time disagrees with this class. The cosmetic channels the
 * mirror does NOT model - the head (an additive offset on the look direction) and the torso's
 * pitch (lean) - do not move the fist; {@code FireFistsClipTest} pins them from the JSON. JSON
 * cannot carry comments; this javadoc is the reference for the conversion.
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
 *       elbow behind the body: pitch <b>+22</b> (the charge loop breathes 22..26, the off-hand pulls
 *       back to 28..30 as the punch goes out) and a <b>5 deg outward roll</b> so the fist clears the thigh. A forward pitch (the plan's -25..-40) puts the
 *       fist in front of the belly, which reads as a reach, not a chamber (ruling P22).</li>
 *   <li><b>torsoYaw</b>: <b>positive = right shoulder rotated forward, into the right-hand
 *       punch; negative = wound back</b>. The model's {@code body.yRot} is the NEGATIVE of this
 *       (vanilla {@code yRot > 0} swings the right shoulder, at x = -5 px, backwards: see
 *       {@code HumanoidModel.setupAttackAnimation}). The JSON therefore stores {@code -torsoYaw}.</li>
 *   <li><b>Shoulder offsets</b> ({@code right/leftShoulderX/Z}): pixels added to the arm pivots'
 *       vanilla positions (right (-5, 2, 0), left (5, 2, 0); model space: -X = the player's right,
 *       -Z = forward, +Z = back), so the hip rotation carries the arms. Vanilla's own
 *       shoulder-on-torso formula with {@code theta = body.yRot = -torsoYaw}: see
 *       {@link #shoulderOffset(float)}. Keyed at the torso's keyframe times; the generator puts them
 *       on the arm bones with the arms' ease, which this clip set always gives the torso too, so
 *       between keys they follow the formula only approximately (within 0.3 px, tested). The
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
 * {@code endTick + 3}, while {@link BoneTrack} holds forever. The {@code head} IS keyed (chin tucks
 * into the strike), but as an offset added to the look direction by {@code AdditiveHeadModifier},
 * so looking always works. Unlisted components of a keyed bone (arm/leg yaw, torso roll, arm
 * position Y, body x/z) are keyed 0; the torso's pitch (lean) is keyed but not mirrored here.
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

    public static final float WINDUP_SECONDS = 0.8f;
    public static final float RELEASE_SECONDS = FireTimings.FIRE_FISTS_RELEASE_SECONDS;
    public static final float CHARGE_LOOP_SECONDS = 1.5f;
    /** The fully charged double-palm thrust (spec: "Charged: ... then a double-palm thrust"). */
    public static final float CHARGED_RELEASE_SECONDS = FireTimings.FIRE_FISTS_CHARGED_RELEASE_SECONDS;
    /**
     * Seconds into the CHARGED_RELEASE clip at which both palms are fully out: the release opens with
     * a 0.3 s cock-back (the hips wind further, the stance sinks, the fists draw to the waist, the
     * head turns to the target), then the 2-tick thrust. The server spawns the charged blast exactly
     * this many ticks after the cast ({@code FireFists.CHARGED_LAUNCH_DELAY_TICKS}). A tap keeps the
     * snappy {@link #STRIKE_SECONDS}.
     */
    public static final float CHARGED_STRIKE_SECONDS = FireTimings.FIRE_FISTS_CHARGED_STRIKE_SECONDS;

    /**
     * Seconds into the RELEASE clip (and the CHARGED_RELEASE clip) at which the blow lands: the
     * full-extension keyframe, where the arm reaches pitch -90 and the corkscrew roll completes.
     * Two ticks: an explosive snap (easeOutExpo out of the chamber). The SERVER spawns the fireball
     * exactly this many ticks after the cast ({@code FireFists.LAUNCH_DELAY_TICKS}), and the release
     * clip starts on the phase packet broadcast in the cast tick, so the fireball appears as the
     * fist reaches full extension (in-game review: with the spawn at the cast and the strike at 4
     * ticks the fireball visibly led the fist). {@code FistAnchor} at {@code releasePoseAt(
     * STRIKE_SECONDS)} puts the fist in front of the body. Whole ticks: the clip loader truncates
     * keyframe times to ticks, so an off-tick value here would silently disagree with the JSON.
     */
    public static final float STRIKE_SECONDS = FireTimings.FIRE_FISTS_STRIKE_SECONDS;

    /** The three clips, in the order of the JSON files' animation names. */
    public enum Clip {
        WINDUP("fire_fists_windup"),
        RELEASE("fire_fists_release"),
        CHARGE_LOOP("fire_fists_charge_loop"),
        CHARGED_RELEASE("fire_fists_charged_release");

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
     * @param rightArmPitch  degrees, 0 = hanging, negative = raised forward, +22 = chambered at the waist
     * @param rightArmRoll   degrees, positive = outward; 90 at pitch -90 = the corkscrew twist
     * @param leftArmPitch   degrees, 0 = hanging, negative = raised forward, +22 = chambered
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

    /** Vanilla leg length, hip pivot to sole, in pixels (no knee). */
    public static final float LEG_PX = 12f;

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

    /**
     * The sole lift of one rigid 12 px leg at pitch p, roll r: {@code 12 (1 - cos p cos r)} px. The
     * body is lowered by the SMALLER of the two legs' lifts so the planted sole stays on the ground
     * (the generator's {@code rig.ground_drop}); see {@link #groundDrop(float, float, float, float)}.
     */
    public static float soleLift(float legPitchDegrees, float legRollDegrees) {
        double down = Math.cos(Math.toRadians(legPitchDegrees)) * Math.cos(Math.toRadians(legRollDegrees));
        return (float) (LEG_PX * (1.0 - down));
    }

    /** Body height (negative px) that keeps the lower sole on the ground, from both legs. */
    public static float groundDrop(float rightPitch, float rightRoll, float leftPitch, float leftRoll) {
        return -Math.min(soleLift(rightPitch, rightRoll), soleLift(leftPitch, leftRoll));
    }

    // Sized for the game camera: the coordinator's in-game recording showed that poses which look
    // fine in the box renderer read MILD from the recorder's rear 3/4 view, so every number is big.
    // Chamber (P22): fist drawn back to the waist, elbow well behind the body (a full chamber).
    private static final float CHAMBER_PITCH = 30f;
    private static final float CHAMBER_ROLL = 5f;          // outward: right +, left -
    // The off-hand rips back at the ribs (counter to the punch) while the strike goes out.
    private static final float OFF_HAND_PULL_PITCH = 36f;

    // Stances: the deep horse stance of the windup end and the charge loop (legs splayed by roll,
    // breathing wider), and the left-lead bow stance the release pivots into (lead leg well
    // forward, rear leg back, both with roll for width). The body drop is derived from the legs
    // (groundDrop), exactly as the clip generator derives it.
    private static final float HORSE_ROLL_DEG = 48f;
    private static final float HORSE_BREATH_ROLL_DEG = 52f;
    private static final float BOW_REAR_PITCH_DEG = 35f;
    private static final float BOW_LEAD_PITCH_DEG = -40f;
    private static final float BOW_ROLL_DEG = 15f;
    // Hips wound back in the chamber (torsoYaw negative = right shoulder drawn back).
    private static final float WOUND_YAW = -20f;

    private static final Map<Clip, Map<Channel, BoneTrack>> TRACKS = new EnumMap<>(Clip.class);

    /**
     * One keyframe of the whole mirrored pose, as the generator writes it: every bone is keyed at
     * every key time; {@code upper} is the ease of both arms, the torso and the arm pivots (one
     * ease per key in the family module), {@code lower} that of the legs and the body. Legs:
     * right = (rlPitch, 0, rlRoll), left = (llPitch, 0, llRoll).
     */
    private record Key(float t, float raPitch, float raRoll, float laPitch, float laRoll, float torsoYaw,
                       float rlPitch, float rlRoll, float llPitch, float llRoll, Ease upper, Ease lower) {}

    private static Key key(float t, float raPitch, float raRoll, float laPitch, float laRoll, float torsoYaw,
                           float[] legs, Ease upper, Ease lower) {
        return new Key(t, raPitch, raRoll, laPitch, laRoll, torsoYaw, legs[0], legs[1], legs[2], legs[3], upper, lower);
    }

    /** {rightPitch, rightRoll, leftPitch, leftRoll}. */
    private static float[] legs(float rp, float rr, float lp, float lr) { return new float[] {rp, rr, lp, lr}; }

    private static float[] horse(float roll) { return legs(0f, roll, 0f, -roll); }

    private static void build(Clip clip, Key... keys) {
        Map<Channel, List<BoneKeyframe>> m = new EnumMap<>(Channel.class);
        for (Channel c : Channel.values()) m.put(c, new ArrayList<>());
        for (Key k : keys) {
            float[] s = shoulderOffset(k.torsoYaw());
            float drop = groundDrop(k.rlPitch(), k.rlRoll(), k.llPitch(), k.llRoll());
            add(m, Channel.RIGHT_ARM_PITCH, k.t(), k.raPitch(), k.upper());
            add(m, Channel.RIGHT_ARM_ROLL, k.t(), k.raRoll(), k.upper());
            add(m, Channel.LEFT_ARM_PITCH, k.t(), k.laPitch(), k.upper());
            add(m, Channel.LEFT_ARM_ROLL, k.t(), k.laRoll(), k.upper());
            add(m, Channel.TORSO_YAW, k.t(), k.torsoYaw(), k.upper());
            add(m, Channel.RIGHT_SHOULDER_X, k.t(), s[0], k.upper());
            add(m, Channel.RIGHT_SHOULDER_Z, k.t(), s[1], k.upper());
            add(m, Channel.LEFT_SHOULDER_X, k.t(), -s[0], k.upper());
            add(m, Channel.LEFT_SHOULDER_Z, k.t(), -s[1], k.upper());
            add(m, Channel.RIGHT_LEG_PITCH, k.t(), k.rlPitch(), k.lower());
            add(m, Channel.RIGHT_LEG_ROLL, k.t(), k.rlRoll(), k.lower());
            add(m, Channel.LEFT_LEG_PITCH, k.t(), k.llPitch(), k.lower());
            add(m, Channel.LEFT_LEG_ROLL, k.t(), k.llRoll(), k.lower());
            add(m, Channel.BODY_HEIGHT, k.t(), drop, k.lower());
        }
        Map<Channel, BoneTrack> tracks = new EnumMap<>(Channel.class);
        m.forEach((c, list) -> tracks.put(c, new BoneTrack(list.toArray(new BoneKeyframe[0]))));
        TRACKS.put(clip, tracks);
    }

    private static void add(Map<Channel, List<BoneKeyframe>> m, Channel c, float t, float v, Ease e) {
        m.get(c).add(new BoneKeyframe(t, v, e));
    }

    static {
        // Eases sit on the keyframe that STARTS the motion they shape (P20: segment A->B uses A's
        // ease, like playerAnimator). Source of truth for every number below:
        // build_scripts/fire_anim/families/fire_fists.py (torsoYaw here = -its torso JSON yaw).
        final Ease sine = Ease.EASE_IN_OUT_SINE, expo = Ease.EASE_OUT_EXPO, circ = Ease.EASE_OUT_CIRC;
        final Ease back = Ease.EASE_OUT_BACK;
        final float cp = CHAMBER_PITCH, cr = CHAMBER_ROLL;
        final float[] bow = legs(BOW_REAR_PITCH_DEG, BOW_ROLL_DEG, BOW_LEAD_PITCH_DEG, -BOW_ROLL_DEG);

        // --- windup: gather (fists press down across the belly), then both fists rip back to the
        // waist (easeOutBack: they overshoot the chamber) in a deep horse stance with the hips
        // wound back; long anticipation ---
        build(Clip.WINDUP,
                key(0.0f, 0f, 0f, 0f, 0f, 0f, horse(0f), sine, sine),
                key(0.3f, -45f, -18f, -45f, 18f, 0f, horse(18f), back, Ease.EASE_OUT_CUBIC),
                key(0.55f, 34f, 6f, 34f, -6f, WOUND_YAW - 2f, horse(46f), sine, sine),
                key(0.8f, cp, cr, cp, -cr, WOUND_YAW, horse(HORSE_ROLL_DEG), Ease.LINEAR, Ease.LINEAR));

        // --- charge loop: the horse stance breathes (wider, deeper, elbows back, hips wind further) ---
        build(Clip.CHARGE_LOOP,
                key(0.0f, cp, cr, cp, -cr, WOUND_YAW, horse(HORSE_ROLL_DEG), sine, sine),
                key(0.75f, 35f, cr, 35f, -cr, WOUND_YAW - 4f, horse(HORSE_BREATH_ROLL_DEG), sine, sine),
                key(1.5f, cp, cr, cp, -cr, WOUND_YAW, horse(HORSE_ROLL_DEG), Ease.LINEAR, Ease.LINEAR));

        // --- release: horse -> left-lead bow stance, the hip peaks at 0.05 s (one tick before the
        // arm), the straight corkscrew lands on STRIKE_SECONDS, untwist at full reach, a sharp
        // easeOutBack snap-back to the chamber at 0.5 s, then a long settle to neutral ---
        // The roll (corkscrew) turns only while the pitch is within 15 deg of -90 (P21).
        build(Clip.RELEASE,
                key(0.0f, cp, cr, cp, -cr, WOUND_YAW, horse(HORSE_ROLL_DEG), Ease.EASE_OUT_CUBIC, sine),
                // the cock-back: the striking arm drawn back past the head, the other hand forward
                key(0.05f, 70f, 8f, -55f, -8f, WOUND_YAW - 18f, horse(54f), expo, expo),
                key(0.1f, -78f, 0f, OFF_HAND_PULL_PITCH, -cr, 45f, legs(30f, 12f, -34f, -12f), circ, circ),
                key(STRIKE_SECONDS, -90f, 90f, 38f, -cr, 42f, bow, sine, sine),
                key(0.3f, -88f, 90f, OFF_HAND_PULL_PITCH, -cr, 40f, bow, Ease.EASE_IN_CUBIC, sine),
                key(0.4f, -84f, 0f, 32f, -cr, 32f, bow, back, sine),
                key(RELEASE_SECONDS, 0f, 0f, 0f, 0f, 0f, horse(0f), Ease.LINEAR, Ease.LINEAR));

        // --- charged release (a full charge, picked by the server's CHARGED_RELEASE phase): from the
        // same horse-stance chamber the hips snap square and BOTH palms drive straight out on the
        // same 2-tick strike (after a 0.3 s cock-back), the stance sinks deeper; the blast kicks both arms
        // up, the push is held, both fists rip back to the waist (overshooting), then a long settle ---
        build(Clip.CHARGED_RELEASE,
                key(0.0f, cp, cr, cp, -cr, WOUND_YAW, horse(HORSE_ROLL_DEG), circ, circ),
                // anticipation: the cock-back (fists drawn to the waist, hips wound further, stance sunk)
                key(0.1f, 44f, 8f, 44f, -8f, WOUND_YAW - 18f, horse(54f), expo, expo),
                key(0.15f, -72f, 0f, -72f, 0f, -6f, horse(48f), circ, circ),
                key(CHARGED_STRIKE_SECONDS, -92f, 0f, -92f, 0f, 0f, horse(50f), back, sine),
                key(0.3f, -106f, 0f, -106f, 0f, 0f, horse(50f), sine, sine),
                key(0.5f, -94f, 0f, -94f, 0f, 0f, horse(50f), back, sine),
                key(0.7f, cp, cr, cp, -cr, -8f, horse(42f), sine, sine),
                key(CHARGED_RELEASE_SECONDS, 0f, 0f, 0f, 0f, 0f, horse(0f), Ease.LINEAR, Ease.LINEAR));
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

    public static Pose chargedReleasePoseAt(float t) {
        return poseAt(Clip.CHARGED_RELEASE, t);
    }

    /** The clip's length in seconds. */
    public static float seconds(Clip clip) {
        return switch (clip) {
            case WINDUP -> WINDUP_SECONDS;
            case RELEASE -> RELEASE_SECONDS;
            case CHARGE_LOOP -> CHARGE_LOOP_SECONDS;
            case CHARGED_RELEASE -> CHARGED_RELEASE_SECONDS;
        };
    }

    /** Wraps {@code t} into one loop period; the 1.0 s keyframe equals the 0 s one, so it is seamless. */
    public static Pose chargeLoopPoseAt(float t) {
        return poseAt(Clip.CHARGE_LOOP, t % CHARGE_LOOP_SECONDS);
    }
}
