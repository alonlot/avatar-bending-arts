package com.avatarbending.worldgen.fire;

import net.minecraft.world.phys.Vec3;

/**
 * Where Ran and Shaw are during the rite, as a pure function of the rite's tick (no world access, so it
 * is unit tested). Canon ("The Firebending Masters"): the two masters rise out of their caves, circle the
 * offerers in a weaving double spiral, look them over, then breathe a vortex of many-coloured fire around
 * them that reveals the meaning of fire instead of burning. This mod's timing and radii are its own.
 *
 * <p>Coordinates are relative to the altar's top centre (the offerer stands there). {@code side} is +1 for
 * Ran (red, the cave the altar's FACING points to) and -1 for Shaw (blue, the opposite cave). The rite's
 * axis is the unit vector {@code axis} from the altar toward Ran's cave, in the horizontal plane.
 */
public final class RanShawChoreography {
    private RanShawChoreography() {}

    /** Ticks: rise out of the caves, circle, breathe the fire, return. */
    public static final int EMERGE_END = 40;
    public static final int CIRCLE_END = 200;
    public static final int BREATH_END = 270;
    public static final int TOTAL = 320;
    /** The judgement is made when the breath begins; its outcome lands when the breath ends. */
    public static final int JUDGE_TICK = CIRCLE_END;
    public static final int OUTCOME_TICK = BREATH_END;
    /** The two roars: as they leave the caves, and as the fire begins. */
    public static final int ROAR_TICK = 20;
    public static final int FIRE_CUE_TICK = CIRCLE_END;

    /** Cave start point relative to the altar (along the axis, and down): matches the ruins' geometry. */
    public static final double CAVE_ALONG = 9.0;
    public static final double CAVE_DOWN = 11.0;
    public static final double ORBIT_START_RADIUS = 7.0;
    public static final double ORBIT_END_RADIUS = 4.5;
    public static final double ORBIT_HEIGHT = 2.5;
    public static final double WEAVE = 3.0;
    /** Two full turns while circling, then a slow quarter turn while breathing. */
    public static final double CIRCLE_TURNS = 2.0;
    public static final double BREATH_TURNS = 0.25;

    public enum Phase { EMERGE, CIRCLE, BREATHE, RETURN, DONE }

    public static Phase phase(int tick) {
        if (tick < EMERGE_END) return Phase.EMERGE;
        if (tick < CIRCLE_END) return Phase.CIRCLE;
        if (tick < BREATH_END) return Phase.BREATHE;
        if (tick < TOTAL) return Phase.RETURN;
        return Phase.DONE;
    }

    /** The cave start/end point for {@code side}. */
    public static Vec3 cave(Vec3 axis, int side) {
        return axis.scale(side * CAVE_ALONG).add(0, -CAVE_DOWN, 0);
    }

    /** Orbit angle of {@code side} at tick t of the circling+breath (radians, measured from the axis). */
    static double angle(int side, double t) {
        double base = side > 0 ? 0.0 : Math.PI; // each starts on its own cave's side
        if (t <= CIRCLE_END) {
            return base + 2 * Math.PI * CIRCLE_TURNS * (t - EMERGE_END) / (CIRCLE_END - EMERGE_END);
        }
        return base + 2 * Math.PI * (CIRCLE_TURNS + BREATH_TURNS * (t - CIRCLE_END) / (BREATH_END - CIRCLE_END));
    }

    static double radius(double t) {
        if (t >= CIRCLE_END) return ORBIT_END_RADIUS;
        double u = Math.max(0, (t - EMERGE_END) / (CIRCLE_END - EMERGE_END));
        return ORBIT_START_RADIUS + (ORBIT_END_RADIUS - ORBIT_START_RADIUS) * u;
    }

    /** A point on the orbit (relative to the altar) for {@code side} at tick t. */
    static Vec3 orbit(Vec3 axis, int side, double t) {
        Vec3 across = new Vec3(-axis.z, 0, axis.x);
        double a = angle(side, t), r = radius(t);
        double weave = t < CIRCLE_END
                ? side * WEAVE * Math.sin(2 * Math.PI * 3 * (t - EMERGE_END) / (CIRCLE_END - EMERGE_END))
                : 0.0;
        return axis.scale(r * Math.cos(a)).add(across.scale(r * Math.sin(a))).add(0, ORBIT_HEIGHT + weave, 0);
    }

    private static double smooth(double u) {
        u = Math.max(0, Math.min(1, u));
        return u * u * (3 - 2 * u);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double u) {
        return a.add(b.subtract(a).scale(u));
    }

    /** The head position of {@code side} (+1 Ran, -1 Shaw) at tick t, relative to the altar top. */
    public static Vec3 head(Vec3 axis, int side, double t) {
        Vec3 cave = cave(axis, side);
        if (t <= 0) return cave;
        if (t < EMERGE_END) {
            // rise out of the cave mouth, swing up into the orbit's first point
            Vec3 mouth = cave.add(0, 3, 0).subtract(axis.scale(side * 4.0));
            double u = t / EMERGE_END;
            return u < 0.5 ? lerp(cave, mouth, smooth(u * 2)) : lerp(mouth, orbit(axis, side, EMERGE_END), smooth(u * 2 - 1));
        }
        if (t < BREATH_END) return orbit(axis, side, t);
        if (t < TOTAL) {
            double u = (t - BREATH_END) / (TOTAL - BREATH_END);
            return lerp(orbit(axis, side, BREATH_END), cave, smooth(u));
        }
        return cave;
    }

    /**
     * The judgement (canon: the masters judge the offerers; here a burning Eternal Flame carried to the
     * altar, an offerer who stayed for the rite). Pure, so the rule is unit tested.
     */
    public static boolean blessed(boolean flameStillBurning, double offererDistanceFromAltar) {
        return flameStillBurning && offererDistanceFromAltar <= STAY_RADIUS;
    }

    /** How far from the altar the offerer may wander and still be judged present. */
    public static final double STAY_RADIUS = 4.0;
}
