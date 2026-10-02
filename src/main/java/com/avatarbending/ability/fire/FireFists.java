package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.sound.FireCues;
import net.minecraft.server.level.ServerPlayer;

/**
 * Canon: "fire fists / fire jabs" - jabs and punches produce miniature fireballs and missiles of
 * flame, and can be charged up to create larger, slower bursts.
 * Spec: docs/superpowers/specs/2026-09-17-fire-nation-design.md, ability 1.
 *
 * <p><b>A real projectile (Plan 1D T1+FFP).</b> This used to resolve the hit the instant the key
 * was released (a raycast, "a laser"), which is neither intended nor canon. {@link #execute} now
 * only works out the charge curve ({@link FireFistsCurve}), spawns a
 * {@link FireProjectileConstruct} at the caster's eye flying along the look vector, and plays the
 * launch sound. The fireball then flies on the server over several ticks, hits the first entity
 * in its path (fire damage + ignition) or the first block (ignites it, through
 * {@code FireWorldEdit}), and is destroyed; walls stop it by physically being in the way. A tap is
 * small and fast, a full charge larger, slower, hotter and wider-burning. Chi, cooldown and tier
 * are enforced by {@code AbilityCaster} before this runs and are unchanged.
 *
 * <p>Visuals go through the VfxSpec seam only: the fireball's own flight/impact effects are built
 * by {@link FireProjectileVfx} and sent by the construct emitter. This class must stay free of
 * any {@code client}-package import; a dedicated server loads it to run the ability (Plan 1B's
 * Amendment 1 caught an earlier draft that called client-only classes here).
 *
 * <p>Damage is fire damage via {@code FireDamage.source(level, fireball, bender)} (Plan 1D
 * Amendment 1), not {@code playerAttack}: the hit and the ignition agree that this is fire, so
 * Fire Resistance negates both and fire-immune mobs (blazes, magma cubes, wither skeletons)
 * ignore both. {@link FireProjectileConstruct} is the reference every later projectile ability
 * (Fireball Barrage, Fire Stream's missiles) reuses.
 */
public class FireFists implements ServerAbility {
    /** Block cap for one cast (master spec 5.4): the charged 3x3x3 ignite volume, 27 positions. */
    private static final int IGNITE_BUDGET = 27;

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return 8; }
    /** The reach/size/damage grow with the held charge, so chi is billed for it too. */
    @Override public boolean usesCharge() { return true; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float charge = FireFistsCurve.clamp(ctx.charge());

        // Master tier throws blue fire (R-C): the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.blueFireUnlocked(ctx.state().getTier())
                ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;

        var params = new FireProjectileConstruct.Params(
                player.getLookAngle(),
                FireFistsCurve.speed(charge),
                FireFistsCurve.RANGE,
                FireFistsCurve.hitRadius(charge),
                FireDamage.scale(player, ctx.state().getTier(), FireFistsCurve.damage(charge)),
                FireFistsCurve.igniteSeconds(charge),
                FireFistsCurve.blockIgniteRadius(charge),
                IGNITE_BUDGET,
                ramp,
                charge);
        FireProjectileConstruct.launch(player, ctx.abilityId(), params, FireFistsCurve.lifeTicks(charge));

        // The jab and the fully charged double-palm blast are separate generated sounds (no pitch retune).
        FireCues.playBeat(player.serverLevel(), player,
                ctx.abilityId().toString(), FireFistsCurve.isFullyCharged(charge) ? Beat.CHARGED_CAST : Beat.CAST);
        // Animation: the release clip comes from the server's fallback RELEASE phase (this cast emits
        // no player-emitter spec; the fireball's effects use the construct emitter). The 1C strike
        // delay does not apply to a projectile - see CastAnimations (ruling R29).
    }
}
