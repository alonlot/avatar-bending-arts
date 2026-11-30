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

    /** VFX engine: the windup glow, one held orb per charging player, released when the charge ends. */
    private static final Map<Integer, MeshEffects.Instance> GLOWS = new HashMap<>();
    private static final java.util.Set<Integer> SEEN = new java.util.HashSet<>();

    private ChargeEmberCue() {}

    /**
     * A small orb of fire gathering at the hand while a fire ability charges, growing with the
     * charge (lightning gathers white-blue). Only fire abilities; other elements bring their own.
     */
    private static void glow(AbstractClientPlayer player, String abilityId, int heldTicks, double[] at) {
        var ability = Abilities.REGISTRY.get(abilityId);
        if (ability.isEmpty() || ability.get().element() != com.avatarbending.core.Element.FIRE) return;
        float f = Math.min(1f, heldTicks / (float) ChargeClock.MAX_CHARGE_TICKS);
        VfxRamp ramp = abilityId.contains("lightning") ? VfxRamp.LIGHTNING : fireRampOf(player);
        var mesh = com.avatarbending.ability.VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.ORB,
                        new net.minecraft.world.phys.Vec3(at[0], at[1], at[2]))
                .radius(0.06f + 0.16f * f).lifetime(4).ramp(ramp).intensity(0.7f + 0.5f * f).build();
        MeshEffects.Instance held = GLOWS.get(player.getId());
        if (held == null) {
            held = MeshEffects.hold(mesh, com.avatarbending.primitive.SustainedEffects.NO_ANCHOR);
            if (held == null) return;
            GLOWS.put(player.getId(), held);
        } else {
            held.reconfigure(mesh);
        }
        SEEN.add(player.getId());
    }

    /**
     * The local player's own fire colour (their synced state knows the blue-fire opt-in); other
     * players' blue-fire flag is not synced to this client, so they gather orange until the cast's
     * own (server-coloured) effects arrive.
     */
    private static VfxRamp fireRampOf(AbstractClientPlayer player) {
        if (player != net.minecraft.client.Minecraft.getInstance().player) return VfxRamp.FIRE;
        return com.avatarbending.core.BenderData.of(player).resolve()
                .map(d -> com.avatarbending.core.fire.FirePassives.rampFor(d.state())).orElse(VfxRamp.FIRE);
    }

    /** End of a client tick: glows whose charge ended this tick fade out. */
    public static void endTick() {
        if (GLOWS.isEmpty()) return;
        GLOWS.entrySet().removeIf(e -> {
            if (SEEN.contains(e.getKey())) return false;
            e.getValue().release();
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
        if (!Double.isFinite(fist[0]) || !Double.isFinite(fist[1]) || !Double.isFinite(fist[2])) return;
        glow(player, abilityId, heldTicks, fist);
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
