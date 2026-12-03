package com.avatarbending.client.vfx;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.fire.FireFistsAnimation;
import com.avatarbending.client.anim.CastAnimations;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.ChargeEmberRamp;
import com.avatarbending.primitive.FistAnchor;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.FlameParticleOptions;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * The charge-loop fist-ember cue (Plan 1C Task 6, ruling P18): a few embers drifting off the
 * right fist while a bending key is held, so a build-up reads at a glance. Client-only; every
 * method runs on the client thread.
 *
 * <p>It owns no state and no handle. {@code PlayerAnimChainTicker} calls {@link #emit} once per
 * client tick for each player that currently has a charge in {@code PlayerAnimDriver}, so the cue
 * exists exactly as long as that charge state does: it starts on WINDUP and ends on RELEASE,
 * RECOVER, a cancelled hold, or the player unloading (ruling P14's "stoppable by construction").
 * Reuses the existing flame particle and the viewer's own {@link VfxQuality}; no new assets.
 *
 * <p>Where the fist is comes from the pure {@link FistAnchor} and a per-ability hold pose
 * registered here, an ability
 * with no registered hold pose simply has no cue.
 */
public final class ChargeEmberCue {
    private static final double JITTER = 0.04;
    /** Same lifetime a default {@code VfxSpec} emitter gives its embers. */
    private static final int EMBER_LIFETIME_TICKS = 20;

    /** Ability id -> the right-arm pose {@code heldTicks} client ticks into a hold. */
    private static final Map<ResourceLocation, IntFunction<FistAnchor.ArmPose>> HOLD_POSES = new HashMap<>();

    static {
        // Fire Fists: the windup clip's chamber, then the charge loop's breathing stance.
        int windupTicks = Math.round(FireFistsAnimation.WINDUP_SECONDS * AnimationBinding.TICKS_PER_SECOND);
        registerHoldPose(new ResourceLocation(Abilities.FIRE_FISTS.id()), held -> held < windupTicks
                ? CastAnimations.armPose(FireFistsAnimation.windupPoseAt(held / (float) AnimationBinding.TICKS_PER_SECOND))
                : CastAnimations.armPose(FireFistsAnimation.chargeLoopPoseAt(
                        (held - windupTicks) / (float) AnimationBinding.TICKS_PER_SECOND)));
    }

    /** VFX engine: the windup meshes per charging player (an orb; lightning adds arcs), released when the charge ends. */
    private static final Map<Integer, java.util.List<MeshEffects.Instance>> GLOWS = new HashMap<>();
    private static final java.util.Set<Integer> SEEN = new java.util.HashSet<>();

    private ChargeEmberCue() {}

    /**
     * The gathering at the hands while a fire ability charges, growing with the charge: an orb of
     * fire at the leading hand (blue for a blue-fire Master, see {@link RemoteFireLook}). Lightning
     * gathers differently - canon's slow circular motion with tension: a crackling arc between the
     * two hands, a second arc swinging round the body, white-blue orbs at both hands and sparks
     * spitting off them. Only fire abilities; other elements bring their own.
     */
    private static void glow(ClientLevel level, AbstractClientPlayer player, String abilityId, int heldTicks,
                             double[] right, double[] left) {
        var ability = Abilities.REGISTRY.get(abilityId);
        if (ability.isEmpty() || ability.get().element() != com.avatarbending.core.Element.FIRE) return;
        float f = Math.min(1f, heldTicks / (float) ChargeClock.MAX_CHARGE_TICKS);
        boolean lightning = abilityId.contains("lightning");
        java.util.List<com.avatarbending.ability.VfxSpec.Mesh> want = new java.util.ArrayList<>();
        if (isBreathing(abilityId)) {
            // Fire Breathing: zero arm motion, so no hand orb. A soft warm glow swells at the mouth and
            // the chest while the caster leans back and inhales (positions are body-relative, see emit).
            VfxRamp ramp = fireRampOf(player);
            want.add(orb(mouth(player), 0.07f + 0.12f * f, ramp, 0.7f + 0.9f * f));
            want.add(orb(chest(player), 0.12f + 0.2f * f, ramp, 0.4f + 0.6f * f));
        } else if (!lightning) {
            boolean stream = abilityId.equals(com.avatarbending.ability.fire.FireStream.ID);
            want.add(orb(right, stream ? 0.12f + 0.36f * f : 0.1f + 0.26f * f, fireRampOf(player), 0.8f + 0.6f * f));
        } else {
            want.add(orb(right, 0.07f + 0.1f * f, VfxRamp.LIGHTNING, 1f + f));
            want.add(orb(left, 0.07f + 0.1f * f, VfxRamp.LIGHTNING, 1f + f));
            net.minecraft.world.phys.Vec3 r = new net.minecraft.world.phys.Vec3(right[0], right[1], right[2]);
            net.minecraft.world.phys.Vec3 l = new net.minecraft.world.phys.Vec3(left[0], left[1], left[2]);
            want.add(arc(r, l, 0.03f + 0.05f * f));
            // The swinging arc: from the right hand round the body, its far end circling with time.
            double a = (player.tickCount % 40) / 40.0 * Math.PI * 2;
            net.minecraft.world.phys.Vec3 swing = new net.minecraft.world.phys.Vec3(player.getX() + Math.cos(a) * 0.9,
                    player.getY() + 0.9 + 0.4 * Math.sin(a * 2), player.getZ() + Math.sin(a) * 0.9);
            want.add(arc(r, swing, 0.025f + 0.04f * f));
            // Crackling arcs along both arms (shoulder to hand, with a kink at the elbow) and a few hopping
            // around the body; re-aimed every 2 ticks so they flicker. The windup circles the arms, so the
            // arcs are anchored to the body, not to the fixed hand points.
            net.minecraft.world.phys.Vec3 shR = bodyVec(player, 0.0, 1.42, -0.3), shL = bodyVec(player, 0.0, 1.42, 0.3);
            java.util.Random rnd = new java.util.Random(player.getId() * 7919L + player.tickCount / 2);
            float w = 0.035f + 0.03f * f;
            net.minecraft.world.phys.Vec3 elbowR = shR.add(r.subtract(shR).scale(0.5)).add(jitter(rnd, 0.14));
            net.minecraft.world.phys.Vec3 elbowL = shL.add(l.subtract(shL).scale(0.5)).add(jitter(rnd, 0.14));
            want.add(arc(shR, elbowR, w));
            want.add(arc(elbowR, r, w));
            want.add(arc(shL, elbowL, w));
            want.add(arc(elbowL, l, w));
            for (int k = 0; k < 4; k++) {
                double a0 = rnd.nextDouble() * Math.PI * 2, a1 = a0 + 1.0 + rnd.nextDouble() * 1.6;
                double y0 = 0.3 + rnd.nextDouble() * 1.5, y1 = 0.3 + rnd.nextDouble() * 1.5;
                want.add(arc(ringPoint(player, a0, y0, 0.55), ringPoint(player, a1, y1, 0.55), 0.03f + 0.02f * f));
            }
            if (f > 0.15f && level.random.nextFloat() < 0.5f + f) {
                double[] from = level.random.nextBoolean() ? right : left;
                level.addParticle(new com.avatarbending.vfx.VfxParticleOptions(com.avatarbending.vfx.VfxSprite.SPARK,
                                VfxRamp.LIGHTNING, 1f, 6, 0f, 1f), from[0], from[1], from[2],
                        (level.random.nextDouble() - 0.5) * 0.3, level.random.nextDouble() * 0.15,
                        (level.random.nextDouble() - 0.5) * 0.3);
            }
        }
        java.util.List<MeshEffects.Instance> held = GLOWS.computeIfAbsent(player.getId(), k -> new java.util.ArrayList<>());
        for (int i = 0; i < want.size(); i++) {
            if (i < held.size()) {
                held.get(i).reconfigure(want.get(i));
            } else {
                MeshEffects.Instance inst = MeshEffects.hold(want.get(i), com.avatarbending.primitive.SustainedEffects.NO_ANCHOR);
                if (inst == null) break;
                held.add(inst);
            }
        }
        SEEN.add(player.getId());
    }

    /** Fire Breathing (and its wall / smoke variants) charge without a hand: the breath gathers at mouth and chest. */
    private static boolean isBreathing(String abilityId) {
        return abilityId.startsWith("avatarbending:fire_breathing");
    }

    private static double[] mouth(AbstractClientPlayer player) {
        return bodyPoint(player, 0.22, 1.5);
    }

    private static double[] chest(AbstractClientPlayer player) {
        return bodyPoint(player, 0.3, 1.1);
    }

    /** A point relative to the body: {@code ahead} along its facing, {@code up}, {@code side} to its left. */
    private static net.minecraft.world.phys.Vec3 bodyVec(AbstractClientPlayer player, double ahead, double up, double side) {
        double yaw = Math.toRadians(player.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        return new net.minecraft.world.phys.Vec3(player.getX() + fx * ahead - fz * side, player.getY() + up,
                player.getZ() + fz * ahead + fx * side);
    }

    private static net.minecraft.world.phys.Vec3 ringPoint(AbstractClientPlayer player, double angle, double up, double radius) {
        return new net.minecraft.world.phys.Vec3(player.getX() + Math.cos(angle) * radius, player.getY() + up,
                player.getZ() + Math.sin(angle) * radius);
    }

    private static net.minecraft.world.phys.Vec3 jitter(java.util.Random rnd, double amount) {
        return new net.minecraft.world.phys.Vec3((rnd.nextDouble() - 0.5) * 2 * amount,
                (rnd.nextDouble() - 0.5) * 2 * amount, (rnd.nextDouble() - 0.5) * 2 * amount);
    }

    private static double[] bodyPoint(AbstractClientPlayer player, double ahead, double up) {
        double yaw = Math.toRadians(player.yBodyRot);
        return new double[]{player.getX() - Math.sin(yaw) * ahead, player.getY() + up, player.getZ() + Math.cos(yaw) * ahead};
    }

    private static com.avatarbending.ability.VfxSpec.Mesh orb(double[] at, float radius, VfxRamp ramp, float intensity) {
        return com.avatarbending.ability.VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.ORB,
                        new net.minecraft.world.phys.Vec3(at[0], at[1], at[2]))
                .radius(radius).lifetime(4).ramp(ramp).intensity(Math.min(4f, intensity)).build();
    }

    private static com.avatarbending.ability.VfxSpec.Mesh arc(net.minecraft.world.phys.Vec3 from,
                                                             net.minecraft.world.phys.Vec3 to, float width) {
        net.minecraft.world.phys.Vec3 d = to.subtract(from);
        return com.avatarbending.ability.VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.BOLT, from)
                .axis(d.lengthSqr() < 1e-6 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : d)
                .length((float) Math.max(0.05, d.length())).radius(width).lifetime(3).ramp(VfxRamp.LIGHTNING)
                .intensity(1.5f).build();
    }

    /** The fire colour {@code player} burns with, as far as this client knows ({@link RemoteFireLook}). */
    private static VfxRamp fireRampOf(AbstractClientPlayer player) {
        return RemoteFireLook.rampOf(player);
    }

    /** End of a client tick: gatherings whose charge ended this tick fade out. */
    public static void endTick() {
        if (GLOWS.isEmpty()) return;
        GLOWS.entrySet().removeIf(e -> {
            if (SEEN.contains(e.getKey())) return false;
            for (MeshEffects.Instance i : e.getValue()) i.release();
            return true;
        });
        SEEN.clear();
    }

    /** Declares where {@code abilityId}'s right fist is while it is being held. */
    public static void registerHoldPose(ResourceLocation abilityId, IntFunction<FistAnchor.ArmPose> poseAtHeldTick) {
        HOLD_POSES.put(abilityId, poseAtHeldTick);
    }

    /** One client tick of the cue for {@code player}, who has been charging for {@code heldTicks}. */
    public static void emit(ClientLevel level, AbstractClientPlayer player, String abilityId, int heldTicks) {
        IntFunction<FistAnchor.ArmPose> pose = HOLD_POSES.get(new ResourceLocation(abilityId));
        // The gathering sits at the right hand held in front of the body (a fixed body-relative
        // point: robust for every hold pose). Recorder evidence showed the pose-derived fist landing
        // on the floor ahead of the caster, so that anchor is no longer used for the cue.
        double yaw = Math.toRadians(player.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        double[] fist = {player.getX() + fx * 0.5 + rx * 0.28, player.getY() + 1.1,
                player.getZ() + fz * 0.5 + rz * 0.28};
        double[] left = {player.getX() + fx * 0.45 - rx * 0.3, player.getY() + 1.05,
                player.getZ() + fz * 0.45 - rz * 0.3};
        if (abilityId.equals(com.avatarbending.ability.fire.FireStream.ID)) {
            // Fire Stream's hold has the lead palm out at shoulder height: the glow gathers on it (and
            // the jet will leave from it), not at the hip.
            fist = new double[] {player.getX() + fx * 0.85 + rx * 0.2, player.getY() + 1.3,
                    player.getZ() + fz * 0.85 + rz * 0.2};
        }
        if (!Double.isFinite(fist[0]) || !Double.isFinite(fist[1]) || !Double.isFinite(fist[2])) return;
        glow(level, player, abilityId, heldTicks, fist, left);
        if (isBreathing(abilityId)) return; // no fist embers either: the hands stay down
        int count = ChargeEmberRamp.count(heldTicks, ChargeClock.MAX_CHARGE_TICKS);
        if (count == 0 || pose == null) return;

        int embers = VfxConfig.get().scaleParticles(count);
        float scale = ChargeEmberRamp.scale(heldTicks, ChargeClock.MAX_CHARGE_TICKS);
        RandomSource random = level.random;
        for (int i = 0; i < embers; i++) {
            // Embers (tiny glowing flecks), not flame tongues: at this size a tongue reads as a line.
            level.addParticle(new com.avatarbending.vfx.VfxParticleOptions(com.avatarbending.vfx.VfxSprite.EMBER,
                    VfxRamp.FIRE, 0.8f + scale, EMBER_LIFETIME_TICKS, FlameParticleOptions.DEFAULT_TURBULENCE, 1f),
                    fist[0] + (random.nextDouble() - 0.5) * JITTER,
                    fist[1] + (random.nextDouble() - 0.5) * JITTER,
                    fist[2] + (random.nextDouble() - 0.5) * JITTER,
                    0.0, 0.02, 0.0);
        }
    }
}
