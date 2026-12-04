package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure rules of the mud surge (Mire's mudbending on a Jing-full release; no Minecraft types, so they are unit
 * tested). A square plug of mud, {@link #WIDTH} wide and {@link #HEIGHT} high, is shoved forward along the aim at
 * {@link #SPEED_PER_TICK} blocks a tick (3 blocks a second) for up to {@link #MAX_RANGE} blocks, carrying creatures
 * with it, then slumps. Standing in the pool lifts the bender on a flat-topped {@link #MESA_HEIGHT}-block mesa that
 * holds {@link #MESA_HOLD_TICKS} ticks and slumps back.
 *
 * <p>Layout coordinates are relative to the wall's front-bottom centre: {@code side} across (blocks, right
 * positive), {@code forward} along the push (the centre of the cube; the middle column leads), {@code y} the cube's
 * centre above the floor, {@code size} the drawn edge: the cubes overlap into one lumpy mass.
 */
public final class MudSurge {
    /** A release at or above this (Jing full) shoves the mud; a tap keeps the thrown mud ball. */
    public static final float MIN_RELEASE = JingMeter.FULL_RELEASE_MULTIPLIER;

    public static final int WIDTH = 3;
    public static final int HEIGHT = 2;
    public static final double SPEED_PER_TICK = 3.0 / 20.0;
    public static final double MAX_RANGE = 8.0;
    public static final double MIN_RANGE = 4.0;
    /** Ticks into the cast (the clip's push beat) at which the mud leaves. */
    public static final int PUSH_TICKS = 12;
    /** Blocks ahead of the bender the wall starts. */
    public static final double START_AHEAD = 1.6;
    /** Impulse given to a creature when the wall first touches it (moderate: it is slow mud, not a rock). */
    public static final double KNOCK = 0.32;
    public static final double KNOCK_LIFT = 0.12;
    /** Ticks the slumping wall takes to sink away, and the mud patch it leaves lasts. */
    public static final int SLUMP_TICKS = 10;
    public static final int PATCH_TICKS = 100;
    public static final int PATCH_RADIUS = 1;

    public static final double MESA_HEIGHT = 2.0;
    public static final int MESA_RISE_TICKS = 10;
    public static final int MESA_HOLD_TICKS = 70;
    /** Mesa footprint, blocks across (3x3 cells around the bender's cell). */
    public static final int MESA_SIDE = 3;
    /** How far from the mesa's centre a creature may stand to be lifted with it. */
    public static final double MESA_REACH = 1.6;

    /** One lump of the wall. */
    public record Cube(double side, double forward, double y, double size, int layer) {}

    private MudSurge() {}

    public static boolean isSurge(float release) {
        return Float.isFinite(release) && release >= MIN_RELEASE - 1.0E-4f;
    }

    /** The distance the surge may run for a range already scaled by ground contact: 4..8 blocks. */
    public static double travelBlocks(double range) {
        if (!Double.isFinite(range)) return MAX_RANGE;
        return Math.max(MIN_RANGE, Math.min(MAX_RANGE, range));
    }

    /** Distance the front has moved after {@code tick} ticks, capped at {@code blocks}. */
    public static double travelled(int tick, double blocks) {
        return Math.min(blocks, Math.max(0, tick) * SPEED_PER_TICK);
    }

    /** Ticks to push {@code blocks} at the surge speed. */
    public static int travelTicks(double blocks) {
        return (int) Math.ceil(blocks / SPEED_PER_TICK - 1.0E-9);
    }

    /** Blocks a second the wall moves at. */
    public static double blocksPerSecond() {
        return SPEED_PER_TICK * 20.0;
    }

    /** Height (0..2) of the mesa after {@code tick} ticks of the rise: heaving up, easing at the top. */
    public static double mesaHeight(int tick) {
        double t = Math.max(0.0, Math.min(1.0, tick / (double) MESA_RISE_TICKS));
        return MESA_HEIGHT * (1.0 - (1.0 - t) * (1.0 - t));
    }

    /** Remaining fraction (1..0) of the wall while it slumps, {@code tick} ticks in. */
    public static double slumpScale(int tick) {
        double t = Math.max(0.0, Math.min(1.0, tick / (double) SLUMP_TICKS));
        return 1.0 - t * t;
    }

    /**
     * The six lumps: three columns across, two layers. The middle column leads (a bow wave of mud), the sides lag,
     * the top layer sits back and is a little smaller, and every lump is drawn a touch over 1 block so they merge.
     */
    public static List<Cube> layout() {
        double[] lead = {-0.35, 0.0, -0.2};
        double[] bump = {1.3, 1.45, 1.35};
        List<Cube> out = new ArrayList<>();
        for (int layer = 0; layer < HEIGHT; layer++) {
            for (int col = 0; col < WIDTH; col++) {
                double size = bump[col] - (layer == 1 ? 0.15 : 0.0);
                double back = layer == 1 ? -0.25 : 0.0;
                out.add(new Cube(col - 1, lead[col] + back, 0.65 + layer * 1.0, size, layer));
            }
        }
        return out;
    }

    /** Total drawn height of the wall: the top of its highest lump. */
    public static double wallTop() {
        double top = 0;
        for (Cube c : layout()) top = Math.max(top, c.y() + c.size() / 2.0);
        return top;
    }
}
