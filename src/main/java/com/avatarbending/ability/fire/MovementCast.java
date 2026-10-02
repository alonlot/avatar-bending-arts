package com.avatarbending.ability.fire;

import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.CastRules;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerPlayer;

/**
 * The small server-side helpers the movement abilities (Flame Charge, Jet Propulsion) share, so the
 * five classes do not each carry a copy of the same gate and refund.
 */
final class MovementCast {
    private MovementCast() {}

    /** Master tier throws blue fire (R-C): the same FirePassives rule that adds its damage bonus. */
    static VfxRamp rampFor(AbilityContext ctx) {
        return FirePassives.blueFireUnlocked(ctx.state().getTier()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
    }

    /** Whether {@code player} may be launched at all (not riding, gliding, spectating, asleep, dead). */
    static boolean movable(ServerPlayer player) {
        return MovementRules.canBeMoved(player.isAlive(), player.isSpectator(), player.isPassenger(),
                player.isFallFlying(), player.isSleeping());
    }

    /**
     * Gives a cast that could not do anything its chi and cooldown back. {@code AbilityCaster}
     * spends the chi and starts the cooldown BEFORE {@code execute}, and an ability cannot veto
     * that, so a movement ability that finds it has nothing to move (the caster is riding, there is
     * no wall, the jet fuel is spent) undoes the charge here instead of punishing the player for it.
     * Ruling (labelled): the plan's draft simply did nothing and kept the chi. The chi comes back in
     * full but a short floor cooldown ({@link MovementRules#REFUND_COOLDOWN_TICKS}) stays, so a no-op
     * cast cannot be spammed every tick.
     */
    static void refund(AbilityContext ctx, Ability ability) {
        ctx.state().chi().refund(CastRules.chiCost(ability, ctx.charge()));
        ctx.state().cooldowns().set(ability.id(), MovementRules.refundCooldownTicks(ability.cooldownTicks()));
    }
}
