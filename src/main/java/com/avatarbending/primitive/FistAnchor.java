package com.avatarbending.primitive;

/**
 * Where a bender's RIGHT fist is in the world, from the animated pose (Plan 1C Task 5B, ruling
 * P15 / plan amendment A: "emit from the hand, not the eye"). Pure: no {@code net.minecraft.*},
 * {@code net.minecraftforge.*} or {@code dev.kosmx.*} types, so {@code ClientBoundaryTest} passes
 * and the whole transform chain is unit-testable without a game. The client hook
 * ({@code client/anim/CastAnimations}) feeds it the caster's feet position, body yaw and the
 * ability's pose at the strike beat, and substitutes the result for a
 * {@code VfxSpec.FlameTrail}'s {@code start}.
 *
 * <h2>The transform chain, in the order the game applies it</h2>
 * Model space is the vanilla player model's: pixels (1/16 block), <b>+Y points DOWN</b> from the
 * root at the player's eye-less "hat" origin, <b>-Z is the direction the body faces</b>, and -X is
 * the player's right. The right arm is a ROOT part (not a child of {@code body}), so the torso's
 * yaw does not carry it - that is why {@code FireFistsAnimation} keys explicit shoulder offsets
 * (ruling P21) and why this class takes them as inputs rather than deriving them from a torso angle.
 * <ol>
 *   <li>Arm pivot at {@code (-5 + shoulderDx, 2, 0 + shoulderDz)} px.</li>
 *   <li>The fist sits {@code FIST_DOWN_ARM_PX} px down the arm's own axis, i.e. at part-local
 *       {@code (0, +10, 0)} px before rotation.</li>
 *   <li>Rotation about the pivot, {@code Quaternionf.rotationZYX(zRot, yRot, xRot)} = Rz*Ry*Rx:
 *       the limb is <b>pitched about +X first, then yawed about +Y, then rolled about the parent's
 *       +Z</b>. This is why a roll at pitch -90 is a twist about the arm's own long axis and moves
 *       the fist not at all (tested), while at any other pitch it swings the fist sideways.</li>
 *   <li>Whole-model: {@code scale(-1, -1, 1)}, then {@code scale(0.9375)}, then
 *       {@code translate(0, -1.501, 0)} - so a model point {@code p} px lands, before the body
 *       yaw, at {@code (-0.9375*px/16, 0.9375*(1.501 - py/16), 0.9375*pz/16)} blocks above the
 *       feet. Check: {@code py = 24} px (the soles) gives {@code y = 0.00075} blocks.</li>
 *   <li>playerAnimator's {@code body} bone: a whole-player {@code translate} in UNSCALED entity
 *       space (+Y up), added straight to the height. {@code bodyHeightPx} is the JSON value:
 *       negative = lowered.</li>
 *   <li>Body yaw: {@code mulPose(Axis.YP.rotationDegrees(180 - yBodyRot))}, a right-handed
 *       rotation about +Y. Check: {@code yBodyRot = 0} faces +Z (south) and puts the right hand at
 *       -X (west); {@code yBodyRot = 90} faces -X (west) and puts the right hand at -Z (north).</li>
 * </ol>
 *
 * <h2>Verified against the real jars (javap -c -p), not from memory</h2>
 * <ul>
 *   <li><b>Arm pivot and length</b> - {@code net.minecraft.client.model.HumanoidModel.createMesh}
 *       in forge-1.20.1-47.4.23_mapped_official_1.20.1: {@code right_arm} is
 *       {@code addBox(-3, -2, -2, 4, 12, 4)} at {@code PartPose.offset(-5.0F, 2.0F + yOffset, 0.0F)}.
 *       The box spans local y = -2..+10, so the far (hand) end of a 12 px arm is at local
 *       {@code y = +10}: {@link #FIST_DOWN_ARM_PX}.</li>
 *   <li><b>Rotation order</b> - {@code ModelPart.translateAndRotate}:
 *       {@code translate(x/16, y/16, z/16)} then
 *       {@code new Quaternionf().rotationZYX(zRot, yRot, xRot)}.</li>
 *   <li><b>Rotation values</b> - playerAnimator 1.0.2-rc1+1.20 (patched, the jar we ship)
 *       {@code impl.animation.AnimationApplier.updatePart} writes the sampled POSITION into
 *       {@code ModelPart.x/y/z} and calls {@code ModelPart.setRotation(x, y, z)} with the sampled
 *       ROTATION radians directly - no sign change, no reordering.</li>
 *   <li><b>Model scale and root height</b> -
 *       {@code LivingEntityRenderer.render}: {@code setupRotations(...)},
 *       {@code scale(-1.0F, -1.0F, 1.0F)}, {@code scale(entity, ...)},
 *       {@code translate(0.0F, -1.501F, 0.0F)}; {@code PlayerRenderer.scale} is
 *       {@code scale(0.9375F, 0.9375F, 0.9375F)}.</li>
 *   <li><b>Body yaw</b> - {@code LivingEntityRenderer.setupRotations}:
 *       {@code mulPose(Axis.YP.rotationDegrees(180.0F - rotationYaw))}, where {@code rotationYaw}
 *       is the body yaw {@code render} passed in.</li>
 *   <li><b>body bone</b> - playerAnimator {@code mixin.PlayerRendererMixin.applyBodyTransforms},
 *       injected at the RETURN of {@code PlayerRenderer.setupRotations} (constant-pool target
 *       {@code setupRotations(...)V} / {@code RETURN}), i.e. AFTER the yaw rotation and BEFORE
 *       {@code scale(-1,-1,1)}: {@code translate(bx, by + 0.7, bz)}, rotate Z, Y, X,
 *       {@code translate(0, -0.7, 0)}. So a pure height offset is unscaled, and the +/-0.7 pair
 *       cancels exactly while the body bone's rotation is zero (it is, in every 1C clip).</li>
 * </ul>
 *
 * <h2>Approximated (stated honestly, per the brief)</h2>
 * <ul>
 *   <li><b>Fist centre vs. hand end.</b> {@link #FIST_DOWN_ARM_PX} is the far end of the arm box,
 *       not the centroid of the bottom cube; the true fist centre is 1-2 px (0.06-0.12 block)
 *       shorter. Taking the end keeps the flame leaving the knuckles rather than the wrist.</li>
 *   <li><b>Slim ("Alex") arms.</b> {@code PlayerModel.createMesh} offsets slim arms at
 *       {@code (-5.0, 2.5, 0.0)} with a 3 px wide box; this class always uses the classic
 *       {@code y = 2.0}. Worst case 0.5 px = 0.03 block too high.</li>
 *   <li><b>No interpolation.</b> The caller passes the caster's current (not partial-tick) feet
 *       position and {@code yBodyRot}; the brief says interpolation is not needed.</li>
 *   <li><b>No bends.</b> playerAnimator's separate "bend" channel (applied by
 *       {@code IBendHelper} inside {@code updatePart}) is never keyed by 1C's clips, so it is
 *       treated as absent.</li>
 *   <li><b>Crouching is deliberately not an input.</b> Vanilla's crouch pose is
 *       {@code HumanoidModel.setupAnim} moving {@code rightArm.y} to 5.2 and adding 0.4 rad of
 *       pitch, all written into the same {@code ModelPart} fields that
 *       {@code AnimationApplier.updatePart} then OVERWRITES from the clip. Every 1C clip keys the
 *       right arm's position and rotation, so while a bending clip plays the crouch offsets are
 *       gone and a crouch flag would have to be ignored. (Task 3 already carried this as a
 *       deferred minor: "keyed arm positions override vanilla sneak arm offsets".)</li>
 *   <li><b>Right hand only.</b> Left-handed players / a left-fist variant are ruling P15's
 *       deferred minor.</li>
 * </ul>
 */
public final class FistAnchor {

    /** Vanilla classic right-arm pivot, model pixels (HumanoidModel.createMesh). */
    public static final float RIGHT_ARM_PIVOT_X_PX = -5f;
    public static final float RIGHT_ARM_PIVOT_Y_PX = 2f;
    public static final float RIGHT_ARM_PIVOT_Z_PX = 0f;

    /** Far (hand) end of the 12 px arm box in part-local space, model +Y = down the arm. */
    public static final float FIST_DOWN_ARM_PX = 10f;

    /** {@code PlayerRenderer.scale}. */
    public static final float MODEL_SCALE = 0.9375f;

    /** {@code LivingEntityRenderer.render}'s {@code translate(0, -1.501, 0)}, in blocks. */
    public static final float MODEL_ROOT_HEIGHT_BLOCKS = 1.501f;

    /** Model pixels per block. */
    public static final float PX_PER_BLOCK = 16f;

    private FistAnchor() {}

    /**
     * One ability's right-arm channels at one instant, in exactly the units
     * {@code FireFistsAnimation.Pose} uses (see that class's "Units and signs").
     *
     * @param armPitchDeg   {@code ModelPart.xRot} in degrees: 0 = hanging, -90 = straight forward
     * @param armYawDeg     {@code ModelPart.yRot} in degrees (0 for every 1C clip, ruling P21)
     * @param armRollDeg    {@code ModelPart.zRot} in degrees: positive = the right arm swung out
     * @param shoulderDxPx  pixels added to the pivot's x (the torso carrying the shoulder, P21)
     * @param shoulderDzPx  pixels added to the pivot's z; positive = back
     * @param bodyHeightPx  playerAnimator {@code body}-bone height in pixels; negative = lowered
     */
    public record ArmPose(float armPitchDeg, float armYawDeg, float armRollDeg,
                          float shoulderDxPx, float shoulderDzPx, float bodyHeightPx) {}

    /**
     * World position of the right fist.
     *
     * @param feetX     the caster's position (entity position = the feet)
     * @param feetY     "
     * @param feetZ     "
     * @param bodyYawDeg the caster's {@code yBodyRot} in degrees, Minecraft convention
     *                   (0 = facing +Z/south, 90 = facing -X/west)
     * @param pose      the arm channels at the instant wanted
     * @return {@code {x, y, z}} in world space. Finite whenever every input is finite.
     */
    public static double[] rightFist(double feetX, double feetY, double feetZ,
                                     float bodyYawDeg, ArmPose pose) {
        double[] local = rightFistLocalOffset(bodyYawDeg, pose);
        return new double[] {feetX + local[0], feetY + local[1], feetZ + local[2]};
    }

    /**
     * The fist's offset from the caster's feet, in world axes (already body-yawed). Split out so
     * tests can talk about the offset without picking an arbitrary world origin.
     */
    public static double[] rightFistLocalOffset(float bodyYawDeg, ArmPose pose) {
        double pitch = Math.toRadians(pose.armPitchDeg());
        double yaw = Math.toRadians(pose.armYawDeg());
        double roll = Math.toRadians(pose.armRollDeg());
        double sp = Math.sin(pitch), cp = Math.cos(pitch);
        double sy = Math.sin(yaw), cy = Math.cos(yaw);
        double sr = Math.sin(roll), cr = Math.cos(roll);
        double len = FIST_DOWN_ARM_PX;

        // Rz(roll) * Ry(yaw) * Rx(pitch) applied to the part-local fist offset (0, len, 0).
        double ex = len * (sp * sy * cr - cp * sr);
        double ey = len * (sp * sy * sr + cp * cr);
        double ez = len * (sp * cy);

        double modelX = RIGHT_ARM_PIVOT_X_PX + pose.shoulderDxPx() + ex;
        double modelY = RIGHT_ARM_PIVOT_Y_PX + ey;
        double modelZ = RIGHT_ARM_PIVOT_Z_PX + pose.shoulderDzPx() + ez;

        // Model space -> entity space, before the body yaw. +Y up from here on.
        double localX = -MODEL_SCALE * modelX / PX_PER_BLOCK;
        double localY = MODEL_SCALE * (MODEL_ROOT_HEIGHT_BLOCKS - modelY / PX_PER_BLOCK)
                + pose.bodyHeightPx() / PX_PER_BLOCK;
        double localZ = MODEL_SCALE * modelZ / PX_PER_BLOCK;

        double theta = Math.toRadians(180.0 - bodyYawDeg);
        double ct = Math.cos(theta), st = Math.sin(theta);
        return new double[] {localX * ct + localZ * st, localY, -localX * st + localZ * ct};
    }

    /**
     * The unit vector the body faces, in world axes, for the same yaw convention as
     * {@link #rightFist}. {@code yBodyRot = 0} is +Z (south). Used by the tests to say "in front
     * of the shoulder along the body's facing" without re-deriving the convention.
     */
    public static double[] facing(float bodyYawDeg) {
        double rad = Math.toRadians(bodyYawDeg);
        return new double[] {-Math.sin(rad), 0.0, Math.cos(rad)};
    }
}
