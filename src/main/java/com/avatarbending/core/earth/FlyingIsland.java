package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure rules of the flying island (Rock Column's ground shift on a Jing-full release; no Minecraft types, so they are
 * unit tested): a 3x3 plate of ground with a cone of two smaller layers under it, raised
 * {@link #LIFT_BLOCKS} blocks in {@link #LIFT_TICKS} ticks, carried {@link #MIN_CARRY}..{@link #MAX_CARRY} blocks along
 * the aim at {@link #CARRY_SPEED} blocks per tick (5 blocks a second), then dropped.
 *
 * <p>Layout coordinates are relative to the centre of the plate's top face: {@code x}/{@code z} across, {@code y} the
 * centre of the cube (negative = below the top face), {@code size} the drawn edge of the cube in blocks.
 */
public final class FlyingIsland {
    /** A release at or above this (Jing full) raises the island; a tap keeps the plain ground shift. */
    public static final float MIN_RELEASE = JingMeter.FULL_RELEASE_MULTIPLIER;

    /** Ticks into the cast (the clip's beat, 0.4 s) at which the ground is cut and the heap leaves. */
    public static final int HEAVE_TICKS = 8;
    public static final double LIFT_BLOCKS = 3.0;
    /** About half a second. */
    public static final int LIFT_TICKS = 10;
    public static final double CARRY_SPEED = 0.25;
    public static final double MIN_CARRY = 10.0;
    public static final double MAX_CARRY = 15.0;
    public static final double DEFAULT_CARRY = 12.5;
    /** Ticks the dropped island takes to fall, then break, before the cut ground is put back. */
    public static final int DROP_TICKS = 16;
    /** How far from the plate's centre a rider may stand (half the plate plus a margin), blocks. */
    public static final double RIDER_REACH = 1.35;
    /** Edge of one top-layer cube; 3 across make the 3x3 plate. */
    public static final double TOP_SIZE = 1.0;
    public static final double MID_SIZE = 0.9;
    public static final double TIP_SIZE = 0.75;

    /** One cube of the island. */
    public record Cube(double x, double y, double z, double size, int layer) {}

    private FlyingIsland() {}

    public static boolean isIsland(float release) {
        return Float.isFinite(release) && release >= MIN_RELEASE - 1.0E-4f;
    }

    /** The distance carried for a range already scaled by the ground contact, kept within 10 to 15 blocks. */
    public static double carryBlocks(double range) {
        if (!Double.isFinite(range)) return DEFAULT_CARRY;
        return Math.max(MIN_CARRY, Math.min(MAX_CARRY, range));
    }

    /** Ticks to fly {@code blocks} at {@link #CARRY_SPEED}. */
    public static int carryTicks(double blocks) {
        return (int) Math.ceil(blocks / CARRY_SPEED - 1.0E-9);
    }

    /** Height (0..3) after {@code tick} ticks of the lift: fast off the ground, easing at the top. */
    public static double liftHeight(int tick) {
        double t = Math.max(0.0, Math.min(1.0, tick / (double) LIFT_TICKS));
        return LIFT_BLOCKS * (1.0 - (1.0 - t) * (1.0 - t));
    }

    /** Distance flown along the aim {@code tick} ticks after the lift ended. */
    public static double carried(int tick) {
        return Math.max(0, tick) * CARRY_SPEED;
    }

    /** One coordinate of a rider's offset from the plate centre, held to {@link #RIDER_REACH}. */
    public static double clampOffset(double offset) {
        if (!Double.isFinite(offset)) return 0.0;
        return Math.max(-RIDER_REACH, Math.min(RIDER_REACH, offset));
    }

    /**
     * The cubes: nine at layer 0 (the 3x3 plate), four at layer 1 (2x2, smaller), one at layer 2 (the tip, smallest),
     * each layer stacked under the one above.
     */
    public static List<Cube> layout() {
        List<Cube> cubes = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) cubes.add(new Cube(dx, -TOP_SIZE / 2.0, dz, TOP_SIZE, 0));
        }
        double midY = -TOP_SIZE - MID_SIZE / 2.0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) cubes.add(new Cube(sx * MID_SIZE / 2.0, midY, sz * MID_SIZE / 2.0, MID_SIZE, 1));
        }
        cubes.add(new Cube(0, -TOP_SIZE - MID_SIZE - TIP_SIZE / 2.0, 0, TIP_SIZE, 2));
        return cubes;
    }

    /** Depth of the island's underside below the top face, blocks. */
    public static double depth() {
        return TOP_SIZE + MID_SIZE + TIP_SIZE;
    }
}
