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

    private ChargeEmberCue() {}

    /** Declares where {@code abilityId}'s right fist is while it is being held. */
    public static void registerHoldPose(ResourceLocation abilityId, IntFunction<FistAnchor.ArmPose> poseAtHeldTick) {
        HOLD_POSES.put(abilityId, poseAtHeldTick);
    }

    /** One client tick of the cue for {@code player}, who has been charging for {@code heldTicks}. */
    public static void emit(ClientLevel level, AbstractClientPlayer player, String abilityId, int heldTicks) {
        int count = ChargeEmberRamp.count(heldTicks, ChargeClock.MAX_CHARGE_TICKS);
        if (count == 0) return;
        IntFunction<FistAnchor.ArmPose> pose = HOLD_POSES.get(new ResourceLocation(abilityId));
        if (pose == null) return;

        double[] fist = FistAnchor.rightFist(player.getX(), player.getY(), player.getZ(),
                player.yBodyRot, pose.apply(heldTicks));
        if (!Double.isFinite(fist[0]) || !Double.isFinite(fist[1]) || !Double.isFinite(fist[2])) return;

        int embers = VfxConfig.get().scaleParticles(count);
        float scale = ChargeEmberRamp.scale(heldTicks, ChargeClock.MAX_CHARGE_TICKS);
        RandomSource random = level.random;
        for (int i = 0; i < embers; i++) {
            level.addParticle(new FlameParticleOptions(VfxRamp.FIRE, scale, EMBER_LIFETIME_TICKS,
                    FlameParticleOptions.DEFAULT_TURBULENCE, 1f),
                    fist[0] + (random.nextDouble() - 0.5) * JITTER,
                    fist[1] + (random.nextDouble() - 0.5) * JITTER,
                    fist[2] + (random.nextDouble() - 0.5) * JITTER,
                    0.0, 0.02, 0.0);
        }
    }
}
