package com.avatarbending.ability;

import com.avatarbending.ability.CastRules.Refusal;
import com.avatarbending.core.MasteryTier;

/**
 * The outcome of one server cast attempt: either it executed ({@link Refusal#NONE}) or the reason
 * it was refused plus the numbers a player-facing message needs. Pure: no Minecraft types, so the
 * refusal-to-message mapping ({@code primitive.RefusalMessages}) is JUnit-testable.
 *
 * @param abilityKey    {@link Ability#translationKey()} of the ability asked for, or "" when unknown
 * @param chiNeeded     the chi the cast would cost (meaningful for NOT_ENOUGH_CHI)
 * @param chiHave       the caster's chi when refused (meaningful for NOT_ENOUGH_CHI)
 * @param cooldownTicks ticks left on the ability's cooldown (meaningful for ON_COOLDOWN)
 * @param requiredTier  the tier the ability needs (meaningful for TIER_TOO_LOW), else null
 * @param gateKey       the element gate's lang key (meaningful for GATE_DENIED), else null
 */
public record CastResult(Refusal refusal, String abilityKey, float chiNeeded, float chiHave,
                         int cooldownTicks, MasteryTier requiredTier, String gateKey) {

    public CastResult(Refusal refusal, String abilityKey, float chiNeeded, float chiHave,
                      int cooldownTicks, MasteryTier requiredTier) {
        this(refusal, abilityKey, chiNeeded, chiHave, cooldownTicks, requiredTier, null);
    }

    public boolean fired() { return refusal == Refusal.NONE; }

    public static CastResult success(Ability ability) {
        return new CastResult(Refusal.NONE, ability.translationKey(), 0f, 0f, 0, null);
    }

    /** A refusal that carries no numbers (the reason alone, plus which ability, may be ""). */
    public static CastResult refused(Refusal reason, String abilityKey) {
        return new CastResult(reason, abilityKey == null ? "" : abilityKey, 0f, 0f, 0, null);
    }

    public static CastResult refused(Refusal reason, Ability ability) {
        return refused(reason, ability.translationKey());
    }

    public static CastResult notEnoughChi(Ability ability, float needed, float have) {
        return new CastResult(Refusal.NOT_ENOUGH_CHI, ability.translationKey(), needed, have, 0, null);
    }

    public static CastResult onCooldown(Ability ability, int ticksLeft) {
        return new CastResult(Refusal.ON_COOLDOWN, ability.translationKey(), 0f, 0f, ticksLeft, null);
    }

    public static CastResult tierTooLow(Ability ability) {
        return new CastResult(Refusal.TIER_TOO_LOW, ability.translationKey(), 0f, 0f, 0, ability.requiredTier());
    }

    /** An element gate refused the cast; {@code gateKey} may be null when the gate gave no reason. */
    public static CastResult gateDenied(Ability ability, String gateKey) {
        return new CastResult(Refusal.GATE_DENIED, ability.translationKey(), 0f, 0f, 0, null, gateKey);
    }
}
