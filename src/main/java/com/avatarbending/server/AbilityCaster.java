package com.avatarbending.server;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.ability.CastRules.Refusal;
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
     * or start charging. A body that is knocked down or trapped ({@code HitReactions}) cannot act either
     * (see {@link #canAct(ServerPlayer, Element)} for the earth-binding exception).
     */
    public static boolean canAct(ServerPlayer player) {
        return canAct(player, null);
    }

    /**
     * {@link #canAct(ServerPlayer)} for a cast or charge of an ability of {@code element}. The one exception to a
     * trapped body staying blocked: a bender held by an earth binding ({@code EarthBindings.isBound}) may still
     * cast EARTH abilities, because earth cancels earth (the smash that breaks the binding). Every other element
     * (and an unknown one, {@code null}) stays refused while the trap lasts; a body trapped or downed by
     * anything but an earth binding is blocked for every element.
     */
    public static boolean canAct(ServerPlayer player, Element element) {
        return player.isAlive() && !player.isDeadOrDying() && !player.isSpectator()
                && (!com.avatarbending.server.combat.HitReactions.isIncapacitated(player)
                    || (element == Element.EARTH && com.avatarbending.world.earth.EarthBindings.isBound(player)));
    }

    /**
     * @return whether the ability executed; see {@link #cast} for the reason when it did not.
     */
    public static boolean tryCast(ServerPlayer player, BenderState state, String abilityId,
                                  float rawCharge) {
        return cast(player, state, abilityId, rawCharge).fired();
    }

    /**
     * The cast path proper. Refusals (unknown id, not a {@link ServerAbility}, a dead/dying player or
     * a spectator, family not learned, cooldown, element, tier, a Fire cast during a solar eclipse,
     * not enough chi) spend nothing and are reported in the returned {@link CastResult}.
     */
    public static CastResult cast(ServerPlayer player, BenderState state, String abilityId,
                                  float rawCharge) {
        var maybe = Abilities.REGISTRY.get(abilityId);
        if (!canAct(player, maybe.map(a -> a.element()).orElse(null))) return CastResult.refused(Refusal.CANNOT_ACT, "");
        if (maybe.isEmpty()) return CastResult.refused(Refusal.UNKNOWN_ABILITY, "");
        if (!(maybe.get() instanceof ServerAbility ability)) return CastResult.refused(Refusal.UNKNOWN_ABILITY, "");
        // A solar eclipse negates fire: the cast is refused outright with nothing spent (scaling the
        // damage to 0 alone would still ignite what the zero-damage hit touches).
        boolean eclipse = ability.element() == Element.FIRE && FireChiSampler.isEclipseNow(player.serverLevel());
        // User rule: in creative mode bending costs no chi and has no cooldown.
        boolean freeCasting = player.getAbilities().instabuild;
        // Taking off a lasting effect (worn armor) is allowed during the cooldown and spends nothing.
        boolean toggleOff = ability.isToggleOff(player);
        // R-T1-3: an element gate may waive learned/equipped (water's rite counter; server seam only).
        boolean waiveFamily = CastGates.permitsUnlearned(player, state, ability);
        Refusal refusal = CastRules.check(state, ability, eclipse, freeCasting || toggleOff, waiveFamily);
        if (refusal == Refusal.ON_COOLDOWN) {
            return CastResult.onCooldown(ability, state.cooldowns().remaining(ability.id()));
        }
        if (refusal == Refusal.TIER_TOO_LOW) return CastResult.tierTooLow(ability);
        if (refusal != Refusal.NONE) return CastResult.refused(refusal, ability);

        float charge = CastRules.effectiveCharge(ability, rawCharge); // 0 for an ability that ignores charge
        // Per-element gate (R-D1): refuses before chi is spent, scales the cost, commits after.
        // It runs in creative too: its rules are canon conditions (sources, eclipse), not costs.
        CastGates.Verdict verdict = CastGates.check(player, state, ability, charge);
        if (!verdict.allowed()) return CastResult.gateDenied(ability, verdict.denyKey());
        float cost = CastRules.chiCost(ability, charge) * verdict.costMultiplier();
        float have = state.chi().get();
        if (!freeCasting && !toggleOff) {
            // NPC/Avatar spec 3.2: in the Avatar State no chi is spent and cooldowns run at a quarter.
            boolean avatarState = state.avatar().inAvatarState();
            if (!avatarState && !state.chi().spend(cost)) return CastResult.notEnoughChi(ability, cost, have);
            state.cooldowns().set(ability.id(), avatarState
                    ? Math.max(1, ability.cooldownTicks() / 4) : ability.cooldownTicks());
        }
        verdict.onCommit().run();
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
        return CastResult.success(ability);
    }
}
