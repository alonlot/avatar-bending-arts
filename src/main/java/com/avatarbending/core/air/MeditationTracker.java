package com.avatarbending.core.air;

/**
 * DEVIATION (definition): meditation = sneaking, horizontally stationary, and no attack in the
 * last {@link #ATTACK_GRACE_TICKS}, sustained for {@link #SETTLE_TICKS}. Pure; one per player
 * session, owned by AirData.
 *
 * <p>{@link #ATTACK_GRACE_TICKS} is applied by the CALLER, not by this class: the tracker only
 * sees the {@code attackedRecently} boolean, so whoever feeds {@link #tick} must compute it as
 * "ticks since the player's last attack &lt; ATTACK_GRACE_TICKS".
 */
public final class MeditationTracker {
    public static final int SETTLE_TICKS = 100;        // 5 s
    public static final int ATTACK_GRACE_TICKS = 100;  // 5 s
    public static final double STILL_EPSILON = 0.01;   // blocks per tick

    private int stillTicks;
    private double lastX = Double.NaN;
    private double lastZ = Double.NaN;

    public void tick(boolean sneaking, double x, double z, boolean attackedRecently) {
        boolean stationary = !Double.isNaN(lastX)
                && Math.abs(x - lastX) < STILL_EPSILON && Math.abs(z - lastZ) < STILL_EPSILON;
        lastX = x;
        lastZ = z;
        if (sneaking && stationary && !attackedRecently) {
            if (stillTicks < Integer.MAX_VALUE) stillTicks++;
        } else {
            stillTicks = 0;
        }
    }

    public boolean isMeditating() { return stillTicks >= SETTLE_TICKS; }
    public int stillTicks() { return stillTicks; }

    public void reset() {
        stillTicks = 0;
        lastX = Double.NaN;
        lastZ = Double.NaN;
    }
}
