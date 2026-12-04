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

    /** Blocks per tick a vessel is pushed at when the cast finds the bender in a boat: the sled's own speed (show: a submarine surging on water jets). */
    public static final double BOAT_SPEED = SLED_SPEED;
    /** The push lasts this long (5 s), unless the bender leaves the boat or the boat runs into something. */
    public static final int BOAT_JET_TICKS = 100;
    /** The wake jet throws this many times the sled's spray count (white, behind the hull). */
    public static final double BOAT_SPRAY_FACTOR = 2.0;
    /** Where behind the boat's centre the jet leaves, in blocks (about the stern of a vanilla boat). */
    public static final double BOAT_STERN = 1.1;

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

    /** Spray strength 0.3..1.2 from the speed (the sled's spray scales with how fast it runs). */
    public static double sprayStrength(double speed) { return Math.max(0.3, Math.min(1.2, speed)); }

    /** Droplets of the sled's water spray at {@code speed}; {@code factor} 1 is the sled, {@link #BOAT_SPRAY_FACTOR} the boat's jet. */
    public static int waterSprayCount(double speed, double factor) {
        return (int) Math.round((10 + 14 * sprayStrength(speed)) * Math.max(0, factor));
    }

    /** Droplets of the sled's ice-chip spray at {@code speed} (see {@link #waterSprayCount}). */
    public static int chipSprayCount(double speed, double factor) {
        return (int) Math.round((5 + 8 * sprayStrength(speed)) * Math.max(0, factor));
    }

    /** One tick of a pushed vessel: {@code speed} blocks along the flat heading given as a yaw in degrees (Minecraft yaw: 0 = +z). Returns {dx, dz}. */
    public static double[] boatStep(double yawDegrees, double speed) {
        double r = Math.toRadians(yawDegrees);
        return new double[] {-Math.sin(r) * speed, Math.cos(r) * speed};
    }
}
