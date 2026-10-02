package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.JetPropulsionConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "jet-stepping" - a brief air-walk on flame bursts. Fire spec, ability 12, the spec's
 * <b>R</b> variant of {@link JetPropulsion} (MODIFIER), MASTER tier (checked per variant).
 *
 * <p>For up to {@link JetPropulsionMath#AIR_WALK_TICKS} ticks (2 s) the caster walks level on the air at
 * about a sprint's pace ({@link JetPropulsionMath#AIR_WALK_SPEED}) along their look direction, a burst
 * of flame under the foot every {@link JetPropulsionMath#STEP_PERIOD} ticks
 * ({@link JetPropulsionMath#airWalkVelocity}: the vertical bob of each step sums to zero, so they hold
 * their height); a {@link JetPropulsionConstruct} in {@code AIR_WALK} mode drives it, and it ends early
 * when they land. Slow Falling (steps plus a fixed tail) lets them float down afterwards. It draws on
 * the SAME fuel tank as the other jets ({@link JetPropulsion#grantFuel}), so it cannot be chained into
 * endless flight; with an empty tank, or a caster who cannot be moved, the cast does nothing and is
 * refunded. No damage, no world edit.
 *
 * <p>Animation: {@code jet_propulsion_air_walk_release} - the spec's "arms and legs angled back, body
 * leaning into travel" (the horizontal flight posture, which pose ref FA-6 explicitly is NOT; see
 * {@link JetPropulsion}).
 */
public class JetPropulsionAirWalk implements ServerAbility {

    public static final String ID = "avatarbending:jet_propulsion_air_walk";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 8f; }
    @Override public int cooldownTicks() { return 60; }
    @Override public String family() { return JetPropulsion.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = MovementCast.rampFor(ctx);

        int granted = MovementCast.movable(player) ? JetPropulsion.grantFuel(player, JetPropulsionMath.AIR_WALK_TICKS) : 0;
        if (granted <= 0) {
            JetPropulsion.fizzle(ctx, this, ramp);
            return;
        }

        Vec3 look = player.getLookAngle();
        double[] v = JetPropulsionMath.airWalkVelocity(0, look.x, look.z);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;
        JetPropulsion.slowFall(player,
                JetPropulsionMath.slowFallTicks(granted, JetPropulsionMath.AIR_WALK_SLOW_FALL_TAIL_TICKS));
        JetPropulsionConstruct.begin(player, ctx.abilityId(), JetPropulsionConstruct.Mode.AIR_WALK, granted, v,
                0, 0, ramp);

        // Cast-time player-emitter play: the cast start that carries the air-walk release clip (R29).
        ctx.vfx().play(JetPropulsionVfx.step(player.position(), ramp));
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 0.8f, 1.2f);
    }
}
