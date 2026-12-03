package com.avatarbending.core.combat.timing;

/**
 * Timing of one ability, in server ticks (20 per second): windup (press to the strike), strike, hold,
 * recovery and the cancel point (ticks after the cast at which the next cast may start).
 *
 * @param gated     whether the player input path locks the caster until {@link #cancelAfter()};
 *                  utility, defence and movement abilities have a timing but are never gated
 * @param estimated the windup could not be read from the ability code and is the class default
 */
public record AttackTiming(int windup, int strike, int hold, int recovery, int cancelAfter,
                           AttackClass attackClass, boolean gated, boolean estimated) {

    /** Light cancel point: 5 ticks after the cast (spec 1.1). */
    public static final int LIGHT_CANCEL = 5;

    public AttackTiming {
        if (windup < 0 || strike < 0 || hold < 0 || recovery < 0 || cancelAfter < 0) {
            throw new IllegalArgumentException("negative timing");
        }
        if (attackClass == null) throw new IllegalArgumentException("attackClass");
    }

    /**
     * Builds an entry from the class defaults and the values the code gives. {@code windup <= 0} means "not
     * known": the class default is used and the entry is marked estimated. The cancel point follows the spec:
     * LIGHT 5 ticks, HEAVY windup + strike + hold, ULTIMATE windup + strike + hold + recovery.
     */
    public static AttackTiming of(AttackClass cls, int windup, int recovery, boolean gated) {
        int w = windup > 0 ? windup : switch (cls) {
            case LIGHT -> 6;
            case HEAVY -> 12;
            case ULTIMATE -> 30;
        };
        int strike = switch (cls) {
            case LIGHT -> 2;
            case HEAVY, ULTIMATE -> 3;
        };
        int hold = switch (cls) {
            case LIGHT -> 4;
            case HEAVY -> 5;
            case ULTIMATE -> 8;
        };
        int cancel = switch (cls) {
            case LIGHT -> LIGHT_CANCEL;
            case HEAVY -> w + strike + hold;
            case ULTIMATE -> w + strike + hold + recovery;
        };
        return new AttackTiming(w, strike, hold, recovery, cancel, cls, gated, windup <= 0);
    }

    /** Ticks after the cast during which the caster is committed (the cancel point). */
    public int lockTicks() {
        return cancelAfter;
    }
}
