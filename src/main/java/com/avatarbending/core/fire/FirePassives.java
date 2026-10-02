package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;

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

    /** Canon: blue fire is attributed to prodigious skill - it unlocks only at full mastery. */
    public static boolean blueFireUnlocked(MasteryTier tier) {
        return tier == MasteryTier.MASTER;
    }

    public static float totalDamageMultiplier(boolean planted, MasteryTier tier) {
        float total = formMultiplier(planted);
        if (blueFireUnlocked(tier)) total *= BLUE_FIRE_BONUS;
        return total;
    }
}
