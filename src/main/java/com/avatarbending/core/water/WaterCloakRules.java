package com.avatarbending.core.water;

/**
 * The numbers and geometry of #6 Water Cloak's tendrils (Katara against Azula in the Crystal
 * Catacombs; Ming-Hua). Pure: no Minecraft types, JUnit-tested. Positions are in the bender's BODY
 * frame: {@code right}, {@code up} (from the feet), {@code forward}.
 *
 * <p>Spec: "the tendrils track the elbows and shoulders, not the hands, so the bender can keep a
 * guard while six arms work". So every tendril roots on the upper back / shoulder blades, two per
 * side in the cloak and three per side in octopus form, and reaches out over the shoulders.
 */
public final class WaterCloakRules {
    private WaterCloakRules() {}

    public static final int CLOAK_TENDRILS = 2;
    public static final int OCTOPUS_TENDRILS = 6;
    public static final int LIFE_TICKS = 400;
    /** Ice tips stay frozen this long, then the tips thaw back into water. */
    public static final int ICE_TIP_TICKS = 200;

    /** One strike: the tip shoots out over {@link #STRIKE_OUT_TICKS}, lands, and recoils over the rest. */
    public static final int STRIKE_OUT_TICKS = 3;
    public static final int STRIKE_TICKS = 8;
    /** A tendril strikes again no sooner than this after its last strike began. */
    public static final int CLOAK_PERIOD = 16;
    public static final int OCTOPUS_PERIOD = 12;

    public static final double CLOAK_REACH = 4.5;
    public static final double OCTOPUS_REACH = 5.0;
    /** Frozen tips are spears: longer. */
    public static final double ICE_REACH_BONUS = 1.5;
    /** Incoming projectiles inside this radius of the chest are swatted. */
    public static final double PARRY_RADIUS = 3.5;

    public static final float CLOAK_DAMAGE = 3f;
    public static final float OCTOPUS_DAMAGE = 3f;
    public static final float ICE_DAMAGE = 6f;
    /** The cloak's tendrils are water ropes: a struck creature is held this long. */
    public static final int GRAB_TICKS = 30;
    /** ...this far in front of the bender. */
    public static final double GRAB_DISTANCE = 2.5;

    /** A body-frame point. */
    public record Point(double right, double up, double forward) {
        public Point lerp(Point o, double t) {
            return new Point(right + (o.right - right) * t, up + (o.up - up) * t, forward + (o.forward - forward) * t);
        }
    }

    public static int tendrils(boolean octopus) { return octopus ? OCTOPUS_TENDRILS : CLOAK_TENDRILS; }

    public static int period(boolean octopus) { return octopus ? OCTOPUS_PERIOD : CLOAK_PERIOD; }

    public static double reach(boolean octopus, boolean ice) {
        return (octopus ? OCTOPUS_REACH : CLOAK_REACH) + (ice ? ICE_REACH_BONUS : 0);
    }

    public static float damage(boolean octopus, boolean ice) {
        return ice ? ICE_DAMAGE : octopus ? OCTOPUS_DAMAGE : CLOAK_DAMAGE;
    }

    /** The cloak grabs (water rope); octopus tendrils and ice spears strike and let go. */
    public static boolean grabs(boolean octopus, boolean ice) { return !octopus && !ice; }

    /** Side of tendril {@code i}: even indices left (-1), odd right (+1). */
    public static int side(int i) { return (i & 1) == 0 ? -1 : 1; }

    /** Pair row of tendril {@code i}: 0 shoulders, 1 shoulder blades, 2 lower back (Ming-Hua's torso arms). */
    public static int row(int i) { return Math.max(0, i) / 2; }

    /** Where tendril {@code i} roots on the back: at the shoulder blades, level with the shoulders, clear of the head. */
    public static Point root(int i) {
        int row = row(i);
        return new Point(side(i) * (0.3 + 0.04 * row), 1.36 - 0.22 * row, -0.22);
    }

    /**
     * The resting tip of tendril {@code i} at {@code age} ticks: held out wide and low of the head, so the arm
     * reads as a water arm reaching out from the shoulder (the head stays clear); the octopus fans its six
     * tendrils 2.5 to 3.5 blocks out at three heights, each weaving on its own phase and rate so the arms never
     * move in step.
     */
    public static Point idleTip(int i, int age, boolean octopus) {
        int row = row(i);
        double phase = i * 1.7 + age * (0.11 + 0.025 * i);
        if (!octopus) {
            return new Point(side(i) * (1.7 + 0.3 * Math.sin(phase)), 1.45 + 0.3 * Math.sin(phase * 1.3 + 0.5),
                    1.0 + 0.35 * Math.cos(phase));
        }
        double right = side(i) * (2.6 + 0.4 * row + 0.4 * Math.sin(phase));
        double up = 2.0 - 0.55 * row + 0.4 * Math.sin(phase * 1.3 + 0.5);
        double forward = 2.1 - 0.75 * row + 0.45 * Math.cos(phase * 0.9);
        return new Point(right, up, forward);
    }

    /**
     * The control point that bends tendril {@code i} into a gentle arch: a little above the line from root to tip
     * and pushed outward, so the arm swings out of the shoulder like a raised arm and never loops over the head.
     */
    public static Point control(Point root, Point tip) {
        Point mid = root.lerp(tip, 0.5);
        return new Point(mid.right * 1.1, Math.max(root.up, tip.up) + 0.3, mid.forward - 0.1);
    }

    /**
     * Strike progress at {@code t} ticks into a strike: 0 at rest, 1 at full extension. Fast out
     * ({@link #STRIKE_OUT_TICKS}), slower recoil, back to 0 at {@link #STRIKE_TICKS}.
     */
    public static double extension(int t) {
        if (t <= 0 || t >= STRIKE_TICKS) return 0;
        if (t <= STRIKE_OUT_TICKS) {
            double x = t / (double) STRIKE_OUT_TICKS;
            return 1 - (1 - x) * (1 - x); // ease out
        }
        double x = (t - STRIKE_OUT_TICKS) / (double) (STRIKE_TICKS - STRIKE_OUT_TICKS);
        return 1 - x * x * (3 - 2 * x); // smooth recoil
    }

    /** The strike lands on this tick of a strike. */
    public static boolean landsAt(int t) { return t == STRIKE_OUT_TICKS; }

    /** A tendril is ready to strike when it is not mid-strike and its period has passed. */
    public static boolean ready(int ticksSinceStrike, boolean octopus) {
        return ticksSinceStrike >= Math.max(STRIKE_TICKS, period(octopus));
    }

    /** Offsets each tendril's first strike so the six never strike in unison. */
    public static int stagger(int i, boolean octopus) {
        return -(i * (octopus ? 2 : 5));
    }
}
