package com.avatarbending.core.water;

/**
 * The numbers of #9 Ice Sled (Katara's ice surfboard at the Serpent's Pass; Ming-Hua's hooks up
 * P'Li's prison wall; mist-stepping). Pure: no Minecraft types, JUnit-tested.
 */
public final class IceSledRules {
    private IceSledRules() {}

    /** Blocks per tick on a sled. */
    public static final double SLED_SPEED = 0.55;
    /** Over ice (or ice it just laid) it slips faster. */
    public static final double ICE_SPEED = 0.8;
    public static final int SLED_TICKS = 200;
    /** Water under the sled freezes into a lane this long-lived (short: the surfboard's wake). */
    public static final int LANE_ICE_TICKS = 300;
    /** A ramp has at most this many steps; a taller wall gets hooks above them. */
    public static final int MAX_STEPS = 5;
    /** Hooks: every second block up a sheer face, at most this many. */
    public static final int MAX_HOOKS = 6;
    public static final double RAMP_REACH = 12;
    public static final int MIST_STEP_TICKS = 160;
    /** Each mist step's ice lasts this long, then melts away. */
    public static final int MIST_ICE_TICKS = 40;

    /** The sled's speed this tick: faster over ice. */
    public static double speed(boolean onIce) { return onIce ? ICE_SPEED : SLED_SPEED; }

    /**
     * Steps of a ramp up a wall {@code wallHeight} blocks tall standing {@code distance} blocks in
     * front of the bender (the gap between them, at least 1): one step per block of the gap nearest the
     * wall, rising one block each, at most {@link #MAX_STEPS} and never taller than the wall.
     */
    public static int steps(int wallHeight, int distance) {
        return Math.max(0, Math.min(Math.min(MAX_STEPS, wallHeight), Math.max(1, distance)));
    }

    /** Hooks above the ramp's top step on a wall taller than the ramp: one every second block. */
    public static int hooks(int wallHeight, int steps) {
        int above = wallHeight - steps;
        return above <= 1 ? 0 : Math.min(MAX_HOOKS, above / 2);
    }

    /** A mist-step pillar rises out of the water over this many ticks. */
    public static final int PILLAR_RISE_TICKS = 4;
    /** ... and sinks back into it over the last of these. */
    public static final int PILLAR_MELT_TICKS = 10;

    /**
     * How much of its full height a mist-step pillar shows {@code age} ticks after it formed (0..1): up in
     * {@link #PILLAR_RISE_TICKS} with an overshoot-free ease-out, held, then sinking over the last
     * {@link #PILLAR_MELT_TICKS} of its {@link #MIST_ICE_TICKS}.
     */
    public static double pillarRise(double age) {
        if (age <= 0) return 0;
        double up = Math.min(1.0, age / PILLAR_RISE_TICKS);
        up = 1 - (1 - up) * (1 - up);
        double down = Math.min(1.0, Math.max(0.0, (MIST_ICE_TICKS - age) / PILLAR_MELT_TICKS));
        return Math.min(up, down);
    }
}
