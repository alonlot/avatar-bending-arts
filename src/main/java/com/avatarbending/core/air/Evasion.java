package com.avatarbending.core.air;

/** Combines Reed in the wind and the agility dodge into one incoming-blow decision. Pure. */
public final class Evasion {
    public enum Outcome { HIT, WHIFF, DODGE }

    private Evasion() {}

    public static Outcome decide(boolean melee, boolean passive, int reedStreak, int fightSeconds,
                                 float reedRoll, float dodgeRoll) {
        if (melee && passive && roll(reedRoll) < ReedInTheWind.whiffChance(reedStreak)) return Outcome.WHIFF;
        if (roll(dodgeRoll) < AgilityModel.dodgeChance(fightSeconds)) return Outcome.DODGE;
        return Outcome.HIT;
    }

    /** Non-finite rolls count as the worst roll (1), so garbage never evades. */
    private static float roll(float r) {
        if (!Float.isFinite(r)) return 1f;
        return Math.max(0f, Math.min(1f, r));
    }
}
