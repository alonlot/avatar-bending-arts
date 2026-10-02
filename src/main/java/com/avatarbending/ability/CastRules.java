package com.avatarbending.ability;

import com.avatarbending.core.BenderState;

/**
 * The pure half of the server cast validation (see {@code server.AbilityCaster}): every check that
 * needs no Minecraft types, in the order the caster applies them. Kept here so the family and
 * per-variant tier rules are unit-testable without a game.
 */
public final class CastRules {
    private CastRules() {}

    public enum Refusal { NONE, NOT_A_BENDER, NOT_LEARNED, NOT_EQUIPPED, ON_COOLDOWN, WRONG_ELEMENT, TIER_TOO_LOW }

    /**
     * Checks, in order: bender; the FAMILY is learned (learning teaches the whole family, and the
     * learned set only holds roots); the family is the EQUIPPED one (m7: a modified client cannot
     * cast every learned family by binding each to its own key, bypassing the wheel; variants
     * resolve within the equipped family); cooldown ready for the VARIANT's own id; element; tier
     * against the VARIANT's required tier (so learning an Adept primary does not let an Adept cast
     * its Master variant).
     */
    public static Refusal check(BenderState state, Ability ability) {
        return check(state, ability, false);
    }

    /**
     * As {@link #check(BenderState, Ability)}, but {@code waiveFamily} skips ONLY the
     * {@code NOT_LEARNED} and {@code NOT_EQUIPPED} checks (Phase 2 water ruling R-T1-3: the Spirit
     * Oasis rite's counter, a server/GameTest seam; see {@code server.CastGates}). Bender, cooldown,
     * element and tier are still enforced.
     */
    public static Refusal check(BenderState state, Ability ability, boolean waiveFamily) {
        if (!state.getElement().isBender()) return Refusal.NOT_A_BENDER;
        if (!waiveFamily && !state.hasLearned(ability.family())) return Refusal.NOT_LEARNED;
        if (!waiveFamily && !state.getEquipped().equals(ability.family())) return Refusal.NOT_EQUIPPED;
        if (!state.cooldowns().isReady(ability.id())) return Refusal.ON_COOLDOWN;
        if (ability.element() != state.getElement()) return Refusal.WRONG_ELEMENT;
        if (!state.getTier().allows(ability.requiredTier())) return Refusal.TIER_TOO_LOW;
        return Refusal.NONE;
    }

    /** Non-finite charge becomes 0; everything else is clamped to [0, 1]. */
    public static float clampCharge(float raw) {
        float finite = Float.isFinite(raw) ? raw : 0f;
        return Math.max(0f, Math.min(1f, finite));
    }

    /** Chi for a cast at an already-clamped charge. */
    public static float chiCost(Ability ability, float clampedCharge) {
        return ability.chiCost() * (1f + clampedCharge);
    }
}
