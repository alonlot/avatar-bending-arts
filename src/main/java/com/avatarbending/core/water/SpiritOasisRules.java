package com.avatarbending.core.water;

/**
 * The Spirit Oasis rules (water spec 2.2 part two and section 6). Pure.
 *
 * <p>Canon: "during each full moon, the tribe makes an offering to the spirits in thanks for
 * their protection by placing food and objects beneath the oasis gate." The offering is a
 * repeatable ritual that grants a temporary lunar blessing; for an eligible student it also arms
 * the master's rite, which Plan D's phase_change_counter completes.
 */
public final class SpiritOasisRules {

    /** The lunar blessing lasts half a day (ruling C-14). */
    public static final long BLESSING_TICKS = 12000L;

    public enum RiteVerdict { ARMED, NOT_WATER, BLOODBENDER, NEEDS_HEALING, ALREADY_MASTERED }

    private SpiritOasisRules() {}

    /** Offerings are accepted only on a full-moon night. */
    public static boolean acceptsOffering(long dayTime) {
        return LunarCalendar.isFullMoonNight(dayTime);
    }

    public static long blessingUntil(long gameTime) {
        return gameTime + BLESSING_TICKS;
    }

    /**
     * Ruling P-6: the rite needs healing learned and not a bloodbender; it teaches phase_change,
     * so a bender who already has it gains nothing more.
     */
    public static RiteVerdict riteVerdict(boolean water, boolean bloodbender, boolean learnedHealing,
                                          boolean learnedPhaseChange) {
        if (!water) return RiteVerdict.NOT_WATER;
        if (bloodbender) return RiteVerdict.BLOODBENDER;
        if (learnedPhaseChange) return RiteVerdict.ALREADY_MASTERED;
        if (!learnedHealing) return RiteVerdict.NEEDS_HEALING;
        return RiteVerdict.ARMED;
    }

    /** Ticks left until dawn (time of day 23000) on a night; 0 by day. The rite expires at dawn. */
    public static long ticksUntilDawn(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return (t >= 13000L && t < 23000L) ? 23000L - t : 0L;
    }
}
