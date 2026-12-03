package com.avatarbending.core.air.bending;

/**
 * When a still scooter rider sits (show: Aang waits cross-legged on a small ball). Pure.
 * The rider sits once they have been still for {@link #STILL_TICKS} (no movement input, the ball
 * barely moving) and stands again the moment they push a key or the ball is carried away.
 */
public final class ScooterSeat {
    /** CONSTANT: ticks of stillness before the rider sits (1 s). */
    public static final int STILL_TICKS = 20;
    /** CONSTANT: blocks per tick below which the ball counts as still. */
    public static final double STILL_SPEED = 0.03;
    /** CONSTANT: how far the seated rider is lowered onto the ball's top (blocks). */
    public static final double SIT_DROP = 0.55;

    private ScooterSeat() {}

    /** The still counter after one more tick: it grows while still and resets on any input or motion. */
    public static int next(int stillTicks, boolean input, double speed) {
        if (input || !(speed < STILL_SPEED)) return 0;
        return Math.min(stillTicks + 1, STILL_TICKS + 1);
    }

    public static boolean seated(int stillTicks) { return stillTicks >= STILL_TICKS; }
}
