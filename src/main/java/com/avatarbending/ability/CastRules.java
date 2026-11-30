package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;

/**
 * The pure half of the server cast validation (see {@code server.AbilityCaster}): every check that
 * needs no Minecraft types, in the order the caster applies them. Kept here so the family and
 * per-variant tier rules are unit-testable without a game.
 */
public final class CastRules {
    private CastRules() {}

    public enum Refusal {
        NONE, NOT_A_BENDER, NOT_LEARNED, NOT_EQUIPPED, ON_COOLDOWN, WRONG_ELEMENT, TIER_TOO_LOW, ECLIPSE,
        /**
         * The three below are not decided by {@link #check} (they need the player or the chi pool):
         * {@code AbilityCaster} reports them so every refusal carries a reason. The chi pool is checked
         * last, after every rule above.
         */
        NOT_ENOUGH_CHI, CANNOT_ACT, UNKNOWN_ABILITY,
        /**
         * An element's cast gate ({@code server.CastGates}, Phase 2 ruling R-D1) refused the cast;
         * {@code CastResult.gateKey()} holds the gate's own lang key (e.g. water's "no source").
         */
        GATE_DENIED
    }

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
     * {@link #check(BenderState, Ability)} plus the solar-eclipse rule (Fire spec: an eclipse
     * negates fire - chi regeneration and damage already read zero, and the cast itself is refused
     * so a zero-damage hit cannot still ignite a mob). {@code eclipseActive} is whether the cast's
     * world is in a solar eclipse right now ({@code FireChiSampler.isEclipseNow}, passed in to
     * keep this class pure). Element-gated: only FIRE abilities are refused, and only once every other
     * check has passed, so nothing about the refusal order of the other reasons changes.
     */
    public static Refusal check(BenderState state, Ability ability, boolean eclipseActive) {
        return check(state, ability, eclipseActive, false);
    }

    /**
     * As {@link #check(BenderState, Ability, boolean)}; {@code freeCasting} (a creative-mode
     * player, user rule) skips the cooldown check. Every other rule - learned, equipped, element,
     * tier, eclipse - still applies, so creative tests the real roster rather than bypassing it.
     */
    public static Refusal check(BenderState state, Ability ability, boolean eclipseActive,
                                boolean freeCasting) {
        return check(state, ability, eclipseActive, freeCasting, false);
    }

    /**
     * As {@link #check(BenderState, Ability)}, but {@code waiveFamily} skips ONLY the
     * {@code NOT_LEARNED} and {@code NOT_EQUIPPED} checks (Phase 2 water ruling R-T1-3: the Spirit
     * Oasis rite's counter, a server/GameTest seam; see {@code server.CastGates}). Bender, cooldown,
     * element and tier are still enforced. (Named apart from the eclipse overload so a boolean
     * argument cannot be read as the wrong rule.)
     */
    public static Refusal checkWaivingFamily(BenderState state, Ability ability, boolean waiveFamily) {
        return check(state, ability, false, false, waiveFamily);
    }

    /** The full rule set: eclipse, creative free casting and the family waiver, in the documented order. */
    public static Refusal check(BenderState state, Ability ability, boolean eclipseActive,
                                boolean freeCasting, boolean waiveFamily) {
        if (!state.getElement().isBender()) return Refusal.NOT_A_BENDER;
        if (!waiveFamily && !state.hasLearned(ability.family())) return Refusal.NOT_LEARNED;
        if (!waiveFamily && !state.getEquipped().equals(ability.family())) return Refusal.NOT_EQUIPPED;
        if (!freeCasting && !state.cooldowns().isReady(ability.id())) return Refusal.ON_COOLDOWN;
        if (!state.bends(ability.element())) return Refusal.WRONG_ELEMENT;
        if (!state.tierFor(ability.element()).allows(ability.requiredTier())) return Refusal.TIER_TOO_LOW;
        if (eclipseActive && ability.element() == Element.FIRE) return Refusal.ECLIPSE;
        return Refusal.NONE;
    }

    /** Non-finite charge becomes 0; everything else is clamped to [0, 1]. */
    public static float clampCharge(float raw) {
        float finite = Float.isFinite(raw) ? raw : 0f;
        return Math.max(0f, Math.min(1f, finite));
    }

    /**
     * The charge a cast really runs with: {@link #clampCharge} of the raw charge for an ability that
     * {@linkplain Ability#usesCharge() uses charge}, and always 0 for one that does not - so chi is
     * not billed for a charge the ability ignores, and the {@code AbilityContext} never carries one.
     */
    public static float effectiveCharge(Ability ability, float rawCharge) {
        return ability.usesCharge() ? clampCharge(rawCharge) : 0f;
    }

    /** Chi for a cast at an already-effective charge (see {@link #effectiveCharge}). */
    public static float chiCost(Ability ability, float clampedCharge) {
        return ability.chiCost() * (1f + clampedCharge);
    }
}
