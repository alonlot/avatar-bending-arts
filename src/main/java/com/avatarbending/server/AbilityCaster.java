package com.avatarbending.server;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.CastRules;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.fire.FireChiSampler;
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
     * Whether {@code player} is in a condition to bend at all: alive and not dying, and not a
     * spectator. A dead player's connection can still deliver a queued cast/charge packet for a
     * tick or two (the death screen), and a spectator is not part of the world; neither may cast
     * or start charging.
     */
    public static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isDeadOrDying() && !player.isSpectator();
    }

    /**
     * @return whether the ability executed. Refusals (unknown id, not a {@link ServerAbility},
     *         a dead/dying player or a spectator, family not learned, cooldown, element, tier, a Fire cast
     *         during a solar eclipse, not enough chi) spend nothing.
     */
    public static boolean tryCast(ServerPlayer player, BenderState state, String abilityId,
                                  float rawCharge) {
        if (!canAct(player)) return false;
        var maybe = Abilities.REGISTRY.get(abilityId);
        if (maybe.isEmpty()) return false;
        if (!(maybe.get() instanceof ServerAbility ability)) return false;
        // A solar eclipse negates fire: the cast is refused outright with nothing spent (scaling the
        // damage to 0 alone would still ignite what the zero-damage hit touches).
        boolean eclipse = ability.element() == Element.FIRE && FireChiSampler.isEclipseNow(player.serverLevel());
        if (CastRules.check(state, ability, eclipse) != CastRules.Refusal.NONE) return false;

        float charge = CastRules.effectiveCharge(ability, rawCharge); // 0 for an ability that ignores charge
        if (!state.chi().spend(CastRules.chiCost(ability, charge))) return false;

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
