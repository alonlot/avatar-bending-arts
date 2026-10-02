package com.avatarbending.core.earth;

/**
 * Neutral jing — "waiting and listening for the right moment to strike and, when that moment
 * comes, acting decisively" (earth spec 1, passives table). Integer ticks internally so "full"
 * is exact. The per-player instance lives in {@code world.earth.EarthPlayerTracker}.
 */
public final class JingMeter {
    public static final int TICKS_TO_FULL = 100;
    public static final int DRAIN_PER_TICK = 2;
    public static final float FULL_RELEASE_MULTIPLIER = 1.5f;
    public static final float FLEEING_COST_MULTIPLIER = 2.0f;
    public static final double STILL_EPSILON_PER_TICK = 0.01;
    public static final double FLEE_MIN_SPEED_PER_TICK = 0.1;
    public static final double FLEE_COS_THRESHOLD = Math.cos(Math.toRadians(45));

    private int charge;
    private int fullTicks;
    private boolean fleeing;

    /** One server tick. Fleeing empties the meter ("the earth does not respond"). */
    public void tick(boolean still, boolean fleeing) {
        this.fleeing = fleeing;
        if (fleeing) {
            charge = 0;
            fullTicks = 0;
            return;
        }
        if (still) {
            if (charge < TICKS_TO_FULL) charge++;
            if (charge >= TICKS_TO_FULL) fullTicks++;
        } else {
            charge = Math.max(0, charge - DRAIN_PER_TICK);
            fullTicks = 0;
        }
    }

    /** An attack or a cast breaks the wait. */
    public void interrupt() {
        charge = 0;
        fullTicks = 0;
    }

    public float value() { return charge / (float) TICKS_TO_FULL; }
    public boolean full() { return charge >= TICKS_TO_FULL; }
    public boolean fleeing() { return fleeing; }

    /** Consecutive ticks spent at full — the badgermole trial holds this for minutes (Plan 3D). */
    public int fullTicks() { return fullTicks; }

    /** "Acting decisively": at full Jing the released ability gets the bonus and the meter resets. */
    public float releaseMultiplier() {
        if (!full()) return 1f;
        charge = 0;
        fullTicks = 0;
        return FULL_RELEASE_MULTIPLIER;
    }

    /** "Abilities cost double while the player is fleeing." */
    public float costMultiplier() {
        return fleeing ? FLEEING_COST_MULTIPLIER : 1f;
    }

    /** Per-tick averaged displacement. */
    public static boolean isStill(double dx, double dy, double dz, boolean onGround) {
        if (!onGround) return false;
        double e = STILL_EPSILON_PER_TICK;
        return dx * dx + dy * dy + dz * dz < e * e;
    }

    /** Horizontal per-tick movement vs. the vector from the threat to the player. */
    public static boolean isFleeing(double moveX, double moveZ, double awayX, double awayZ) {
        double moveSq = moveX * moveX + moveZ * moveZ;
        if (moveSq < FLEE_MIN_SPEED_PER_TICK * FLEE_MIN_SPEED_PER_TICK) return false;
        double awaySq = awayX * awayX + awayZ * awayZ;
        if (awaySq < 1e-9) return false;
        double cos = (moveX * awayX + moveZ * awayZ) / Math.sqrt(moveSq * awaySq);
        return cos >= FLEE_COS_THRESHOLD - 1e-9; // the 45 degree boundary is inclusive; 1/sqrt(2) is one ulp under cos(45deg)
    }
}
