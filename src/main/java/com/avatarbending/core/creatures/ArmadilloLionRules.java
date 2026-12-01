package com.avatarbending.core.creatures;

/**
 * The armadillo lion's pure rules (creatures spec 3.8): when it hunts, whom it stalks, and the
 * roar -> curl -> roll -> uncurl sequence of its attack. No Minecraft types, so every rule is
 * unit-tested; the entity feeds in the facts.
 */
public final class ArmadilloLionRules {
    /** Players and livestock within this many blocks are stalked (by day). */
    public static final double STALK_RANGE = 16.0;
    /** A crouching player further than this is not noticed. */
    public static final double SNEAK_NOTICE_RANGE = 6.0;
    /** A stalked target further than this is given up. */
    public static final double GIVE_UP_RANGE = 24.0;
    /** The roll is launched from this distance band (closer: it bites; further: it creeps nearer). */
    public static final double ROLL_MIN_RANGE = 3.5;
    public static final double ROLL_MAX_RANGE = 12.0;
    public static final int ROAR_TICKS = 30;
    public static final int CURL_TICKS = 10;
    public static final int ROLL_MAX_TICKS = 50;
    public static final int UNCURL_TICKS = 12;
    /** Ticks after a roll before the next roar. */
    public static final int ROLL_COOLDOWN = 160;
    /** Horizontal speed of the rolling ball, blocks per tick. */
    public static final double ROLL_SPEED = 0.55;
    public static final float ROLL_DAMAGE = 7.0f;
    public static final float ROLL_KNOCKBACK = 1.2f;
    public static final float BITE_DAMAGE = 6.0f;
    /** Armor added while curled (base 4, so 20 in the ball, as the spec says). */
    public static final double CURLED_ARMOR_BONUS = 16.0;
    public static final double BASE_ARMOR = 4.0;
    public static final double MAX_HEALTH = 40.0;

    /** The attack sequence; NONE while it is not hunting. */
    public enum Phase {
        NONE, STALK, ROAR, CURL, ROLL, UNCURL;

        /** True while the lion is an armoured ball. */
        public boolean curled() {
            return this == ROLL;
        }
    }

    private ArmadilloLionRules() {}

    /** Hunting hours: the lion hunts by day (day time 0 .. 12000 of the 24000-tick cycle). */
    public static boolean isHuntingHour(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t < 12000L;
    }

    /** Whether a player at {@code distance} is a target (survival players only; a sneaker beyond 6 blocks goes unseen). */
    public static boolean mayStalkPlayer(double distance, boolean crouching, boolean creativeOrSpectator) {
        if (creativeOrSpectator || distance > STALK_RANGE) return false;
        return !crouching || distance <= SNEAK_NOTICE_RANGE;
    }

    /** Whether livestock (sheep, pig, chicken, rabbit) at {@code distance} is a target. */
    public static boolean mayStalkLivestock(double distance) {
        return distance <= STALK_RANGE;
    }

    /** Whether an already stalked target is kept: the same noticing rule, out to the give-up range. */
    public static boolean keepsTarget(double distance, boolean isPlayer, boolean crouching, boolean creativeOrSpectator) {
        if (distance > GIVE_UP_RANGE) return false;
        if (!isPlayer) return true;
        if (creativeOrSpectator) return false;
        return !crouching || distance <= SNEAK_NOTICE_RANGE;
    }

    /** Whether a stalking lion roars and rolls now. */
    public static boolean startsRoll(double distance, boolean rollReady, boolean canSee) {
        return rollReady && canSee && distance >= ROLL_MIN_RANGE && distance <= ROLL_MAX_RANGE;
    }

    /**
     * The phase after this tick.
     *
     * @param ticks      ticks spent in {@code phase} so far (after this tick)
     * @param targetOk   the target is still alive and kept
     * @param hit        (ROLL) the ball struck its target this tick
     * @param blocked    (ROLL) the ball ran into a wall
     */
    public static Phase next(Phase phase, int ticks, boolean targetOk, boolean hit, boolean blocked) {
        return switch (phase) {
            case NONE -> Phase.NONE;
            case STALK -> targetOk ? Phase.STALK : Phase.NONE;
            case ROAR -> !targetOk ? Phase.NONE : ticks >= ROAR_TICKS ? Phase.CURL : Phase.ROAR;
            case CURL -> ticks >= CURL_TICKS ? Phase.ROLL : Phase.CURL;
            case ROLL -> hit || blocked || !targetOk || ticks >= ROLL_MAX_TICKS ? Phase.UNCURL : Phase.ROLL;
            case UNCURL -> ticks < UNCURL_TICKS ? Phase.UNCURL : targetOk ? Phase.STALK : Phase.NONE;
        };
    }
}
