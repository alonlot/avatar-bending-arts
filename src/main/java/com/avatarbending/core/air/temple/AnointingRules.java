package com.avatarbending.core.air.temple;

/**
 * Spec 4 stage 3: the anointing. Checked in canon order -- only an airbender, never a barred one
 * (spec 8 exile), not twice, only a master by tiers or invention, wearing the yellow hooded robe,
 * in a hall with burning incense, Air Nomad banners and wind chimes for the smoke to ring. Pure.
 */
public final class AnointingRules {
    public enum Refusal { NONE, NOT_AIRBENDER, BARRED, ALREADY_ANOINTED, NOT_READY, NO_ROBE, NO_INCENSE, NO_BANNER, NO_CHIMES }

    private AnointingRules() {}

    public static boolean ready(int cleared, boolean inventor) {
        return cleared >= TierLadder.TOTAL || (inventor && cleared >= TierLadder.INVENTION_THRESHOLD);
    }

    public static Refusal check(boolean airbender, boolean barred, boolean anointed, int cleared,
                                boolean inventor, boolean wearingRobe, int litIncense, int banners, int chimes) {
        if (!airbender) return Refusal.NOT_AIRBENDER;
        if (barred) return Refusal.BARRED;
        if (anointed) return Refusal.ALREADY_ANOINTED;
        if (!ready(cleared, inventor)) return Refusal.NOT_READY;
        if (!wearingRobe) return Refusal.NO_ROBE;
        if (litIncense <= 0) return Refusal.NO_INCENSE;
        if (banners <= 0) return Refusal.NO_BANNER;
        if (chimes <= 0) return Refusal.NO_CHIMES;
        return Refusal.NONE;
    }
}
