package com.avatarbending.core.fire;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.VfxRamp;

/**
 * Fire's pure passive damage scalars - Fire spec passives table: "proper form" and "blue
 * fire". Solar attunement's sun-height scalar lives in FireChiConditions, next to the chi math
 * it shares a sun-height input with. No Minecraft types, so this is unit testable.
 */
public final class FirePassives {
    public static final float PLANTED_FORM_BONUS = 1.25f;
    public static final float SPRINTING_FORM_PENALTY = 0.8f;
    public static final float BLUE_FIRE_BONUS = 1.3f;

    private FirePassives() {}

    /** Canon: strong stances at 90/180/45-degree angles. Planted beats mid-sprint. */
    public static float formMultiplier(boolean planted) {
        return planted ? PLANTED_FORM_BONUS : SPRINTING_FORM_PENALTY;
    }

    /**
     * The ONE rule for blue fire. Canon: fire is orange - Zuko and Iroh are masters and burn
     * orange; blue fire is Azula's personal trait (prodigious skill and a different temperament).
     * So blue fire is an opt-in ({@code /bending bluefire on}) that only a MASTER firebender can
     * switch on: it needs BOTH the tier and the player's persisted choice. Every ability's colour
     * ramp and the damage bonus read this, so they can never disagree.
     */
    public static boolean usesBlueFire(MasteryTier tier, boolean blueFireEnabled) {
        return blueFireEnabled && tier == MasteryTier.MASTER;
    }

    /** Whether {@code /bending bluefire} may be used at all: a MASTER firebender only. */
    public static boolean canToggleBlueFire(Element element, MasteryTier tier) {
        return element == Element.FIRE && tier == MasteryTier.MASTER;
    }

    /** {@link #usesBlueFire(MasteryTier, boolean)} for a caster's live state. */
    public static boolean usesBlueFire(BenderState state) {
        return usesBlueFire(state.getTier(), state.isBlueFireEnabled());
    }

    /** The colour ramp for a caster's live state: what every fire ability asks for. */
    public static VfxRamp rampFor(BenderState state) {
        return rampFor(state.getTier(), state.isBlueFireEnabled());
    }

    /** The colour ramp for a caster: orange by default, blue only when {@link #usesBlueFire}. */
    public static VfxRamp rampFor(MasteryTier tier, boolean blueFireEnabled) {
        return usesBlueFire(tier, blueFireEnabled) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
    }

    /** Proper form, times {@link #BLUE_FIRE_BONUS} when {@code blueFire} (a {@link #usesBlueFire} result). */
    public static float totalDamageMultiplier(boolean planted, boolean blueFire) {
        float total = formMultiplier(planted);
        if (blueFire) total *= BLUE_FIRE_BONUS;
        return total;
    }
}
