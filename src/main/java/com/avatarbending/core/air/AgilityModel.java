package com.avatarbending.core.air;

/** Enhanced agility (Air spec line 99). Pure. Numbers are CONSTANT. */
public final class AgilityModel {
    public static final double STEP_HEIGHT_BONUS = 0.5;
    public static final double SPEED_BONUS = 0.10;   // MULTIPLY_BASE
    public static final double JUMP_BOOST = 0.1;     // blocks/tick of extra upward velocity
    public static final float DODGE_BASE = 0.05f;
    public static final float DODGE_PER_SECOND = 0.01f;
    public static final float DODGE_MAX = 0.35f;
    public static final int COMBAT_TIMEOUT_TICKS = 200;

    private AgilityModel() {}

    /** "A dodge window that grows the longer a fight runs, rather than shrinking." */
    public static float dodgeChance(int fightSeconds) {
        return Math.min(DODGE_MAX, DODGE_BASE + DODGE_PER_SECOND * Math.max(0, fightSeconds));
    }

    public static int fightSeconds(long combatStart, long lastCombat, long now) {
        if (combatStart < 0 || now - lastCombat > COMBAT_TIMEOUT_TICKS) return 0;
        return (int) Math.max(0, (now - combatStart) / 20);
    }

    public static long nextCombatStart(long combatStart, long lastCombat, long now) {
        return (combatStart < 0 || now - lastCombat > COMBAT_TIMEOUT_TICKS) ? now : combatStart;
    }
}
