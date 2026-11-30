package com.avatarbending.core.air;

/**
 * Reed in the wind (Air spec line 102): "so agile they match and avoid an opponent's movements
 * perfectly"; while not attacking, melee swings whiff at an escalating rate. Non-lethal version
 * only (line 102 / §10). Pure. Numbers are CONSTANT.
 */
public final class ReedInTheWind {
    public static final int PASSIVE_AFTER_TICKS = 60;
    public static final float BASE = 0.2f;
    public static final float PER_STREAK = 0.15f;
    public static final float MAX = 0.8f;

    private ReedInTheWind() {}

    public static boolean isPassive(long lastAttackGameTime, long now) {
        return now - lastAttackGameTime >= PASSIVE_AFTER_TICKS;
    }

    public static float whiffChance(int streak) {
        return Math.min(MAX, BASE + PER_STREAK * Math.max(0, streak));
    }
}
