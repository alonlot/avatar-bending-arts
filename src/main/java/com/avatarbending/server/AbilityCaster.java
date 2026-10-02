package com.avatarbending.server;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.CastRules;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.network.AnimationSync;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The single server-side cast path (ruling R-CAST): validation, chi spend, cooldown, execute,
 * sync. {@code CUseAbilityPacket.handle} and the GameTest harness both go through
 * {@link #tryCast}, so there is no second copy of the validation chain to drift.
 */
public final class AbilityCaster {
    private AbilityCaster() {}

    /**
     * @return whether the ability executed. Refusals (unknown id, not a {@link ServerAbility},
     *         family not learned, cooldown, element, tier, not enough chi) spend nothing.
     */
    public static boolean tryCast(ServerPlayer player, BenderState state, String abilityId,
                                  float rawCharge) {
        var maybe = Abilities.REGISTRY.get(abilityId);
        if (maybe.isEmpty()) return false;
        if (!(maybe.get() instanceof ServerAbility ability)) return false;
        if (CastRules.check(state, ability, CastGates.permitsUnlearned(player, state, ability))
                != CastRules.Refusal.NONE) return false;

        float charge = CastRules.clampCharge(rawCharge);
        // Per-element gate (R-D1): refuses before chi is spent, scales the cost, commits after.
        CastGates.Verdict verdict = CastGates.check(player, state, ability, charge);
        if (!verdict.allowed()) return false;
        if (!state.chi().spend(CastRules.chiCost(ability, charge) * verdict.costMultiplier())) return false;
        verdict.onCommit().run();

        state.cooldowns().set(ability.id(), ability.cooldownTicks());
        // The cast window (m1): specs the player's emitter sends while execute runs are the cast
        // start; ones a channelled ability sends on later ticks are not.
        AnimationSync.openCast(player);
        try {
            ability.execute(new AbilityContext(player, state, charge,
                    new ResourceLocation(ability.id())));
        } finally {
            AnimationSync.closeCast(player);
        }
        // A player with no connection (mid-disconnect, or a detached GameTest player) has nothing
        // to sync to; same guard as ServerVfxEmitter.
        if (player.connection != null) BenderCapability.sync(player);
        return true;
    }
}
