package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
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
 * only works out the charge curve ({@link FireFistsCurve}) and, {@link #LAUNCH_DELAY_TICKS} later
 * (on the release clip's strike beat, via {@link DelayedCasts}), spawns a
 * {@link FireProjectileConstruct} at the caster's eye flying along the look vector and plays the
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

    /**
     * Server ticks between the cast and the fireball's spawn: the release clip's strike keyframe
     * ({@link FireFistsAnimation#STRIKE_SECONDS}, 3 ticks: a 2 tick cock-back, then the snap). The release clip starts on the phase
     * packet broadcast in the cast tick, so delaying the spawn by the same beat makes the fireball
     * appear as the fist reaches full extension instead of 4-5 ticks ahead of it (in-game review).
     */
    public static final int LAUNCH_DELAY_TICKS =
            Math.round(FireFistsAnimation.STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);

    /**
     * The same for a fully charged cast ({@link FireFistsCurve#isFullyCharged}): its release clip
     * (the double-palm thrust) opens with a 0.1 s cock-back, so both palms land at
     * {@link FireFistsAnimation#CHARGED_STRIKE_SECONDS} (4 ticks) and the blast leaves then. The tap
     * jab keeps its 2-tick snap.
     */
    public static final int CHARGED_LAUNCH_DELAY_TICKS =
            Math.round(FireFistsAnimation.CHARGED_STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);

    /** Server ticks between the cast and the spawn for a cast at {@code charge}. */
    public static int launchDelayTicks(float charge) {
        return FireFistsCurve.isFullyCharged(charge) ? CHARGED_LAUNCH_DELAY_TICKS : LAUNCH_DELAY_TICKS;
    }

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    /** The reach/size/damage grow with the held charge, so chi is billed for it too. */
    @Override public boolean usesCharge() { return true; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float charge = FireFistsCurve.clamp(ctx.charge());

        // Blue fire is an opt-in for Masters (Azula's trait): the same FirePassives rule that adds its damage bonus.
        VfxRamp ramp = FirePassives.rampFor(ctx.state());

        // Everything the cast decides is fixed NOW (charge, damage incl. the caster's bonuses, ramp);
        // only the spawn waits for the strike beat.
        float damage = FireDamage.scale(player, ctx.state(), FireFistsCurve.damage(charge));
        var abilityId = ctx.abilityId();
        var level = player.serverLevel();
        DelayedCasts.schedule(player.server, launchDelayTicks(charge), player, () -> {
            // The caster may have died, left or changed dimension in the meantime: no fireball then.
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            var params = new FireProjectileConstruct.Params(
                    player.getLookAngle(),          // the aim at the moment the fist lands
                    FireFistsCurve.speed(charge),
                    FireFistsCurve.RANGE,
                    FireFistsCurve.hitRadius(charge),
                    damage,
                    FireFistsCurve.igniteSeconds(charge),
                    FireFistsCurve.blockIgniteRadius(charge),
                    IGNITE_BUDGET,
                    ramp,
                    charge);
            FireProjectileConstruct.launch(player, abilityId, params, FireFistsCurve.lifeTicks(charge));
            // The jab and the fully charged double-palm blast are separate generated sounds, and
            // they sound with the fireball, on the strike.
            FireCues.playBeat(level, player,
                    abilityId.toString(), FireFistsCurve.isFullyCharged(charge) ? Beat.CHARGED_CAST : Beat.CAST);
        });
        // Animation: the release clip comes from the server's fallback RELEASE / CHARGED_RELEASE
        // phase, broadcast in THIS tick (this cast emits no player-emitter spec). The clip's fist
        // lands launchDelayTicks(charge) later (a charged cast cocks back first), the tick the fireball spawns, so the two arrive together.
    }
}
