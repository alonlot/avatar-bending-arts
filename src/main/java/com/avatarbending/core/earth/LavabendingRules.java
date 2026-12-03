package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure rules of Lavabending (earth spec #14: lava disc, lava column, lava moat, cool to stone):
 * the third gate (ruling L-2), the timings that the animation clips' strike beats must equal, the
 * disc's pierce limit, the column's height and the moat's ring. Minecraft-free so it is unit-tested.
 */
public final class LavabendingRules {
    public static final String FAMILY = "avatarbending:lavabending";
    public static final String MOAT_ID = "avatarbending:lavabending_lava_moat";
    public static final String COOL_ID = "avatarbending:lavabending_cool_to_stone";
    /** The two families a lavabender must have learned first (ruling L-2). */
    public static final List<String> GATE_FAMILIES =
            List.of("avatarbending:seismic_sense", "avatarbending:metalbending");

    public static final int TICKS_PER_SECOND = 20;

    // ---- timings: each one is the strike beat of the matching clip (a test reads the clip files).
    /** Disc: three chips rise, melt and spin up this long. */
    public static final int DISC_SPINUP_TICKS = 12;
    /** Disc: the sidearm flick at 0.9 s. */
    public static final int DISC_STRIKE_TICKS = 18;
    /** Column (hold release): strike at 0.5 s. */
    public static final int COLUMN_STRIKE_TICKS = 10;
    /** Moat (kneel, hands into the earth): strike at 1.0 s. */
    public static final int MOAT_STRIKE_TICKS = 20;
    /** Cool to stone: strike at 0.6 s. */
    public static final int COOL_STRIKE_TICKS = 12;

    public static float seconds(int ticks) {
        return ticks / (float) TICKS_PER_SECOND;
    }

    // ---- disc
    public static final double DISC_SPEED = 1.3;
    /** The glob falls: blocks per tick squared taken off its vertical speed each tick (a heavy lob, not a bolt). */
    public static final double GLOB_GRAVITY = 0.02;
    /** The flick lofts the glob a little (blocks per tick up on release), so its path rises and then falls. */
    public static final double GLOB_LOFT = 0.1;
    /** Height of the glob above its launch point after {@code ticks} ticks of flight (negative once it has fallen below). */
    public static double globRise(int ticks) {
        return GLOB_LOFT * ticks - 0.5 * GLOB_GRAVITY * ticks * (double) ticks;
    }
    public static final double DISC_RANGE = 24.0;
    public static final float DISC_DAMAGE = 6f;
    public static final int DISC_FIRE_SECONDS = 4;
    /** Burnable blocks one disc can burn through before it is spent. */
    public static final int PIERCE_LIMIT = 3;

    /** Ticks a disc flies: its range over its speed, rounded up. */
    public static int discLifeTicks() {
        return (int) Math.ceil(DISC_RANGE / DISC_SPEED);
    }

    /**
     * Whether a disc that meets a block stops there. It only goes on through a burnable block, never
     * through netherite, never when the world edit is not allowed (mobGriefing off, claim, cap) and
     * never past the pierce limit.
     */
    public static boolean discStops(boolean burnable, boolean platinum, int pierced, boolean mayBurn) {
        return !(burnable && !platinum && mayBurn && pierced < PIERCE_LIMIT);
    }

    // ---- column
    public static final double COLUMN_REACH = 16.0;
    public static final double COLUMN_RADIUS = 0.9;
    public static final double COLUMN_MIN_HEIGHT = 2.0;
    public static final double COLUMN_MAX_HEIGHT = 5.0;
    public static final int COLUMN_LIFE_TICKS = 60;
    public static final int COLUMN_COOLING_TICKS = 20;
    /** A column cooled by Cool to Stone keeps a crust this long, harmless, then goes. */
    public static final int COLUMN_CRUST_TICKS = 10;
    public static final int COLUMN_DAMAGE_INTERVAL = 10;
    public static final float COLUMN_DAMAGE = 3f;
    public static final int COLUMN_FIRE_SECONDS = 3;
    public static final double COLUMN_LAUNCH = 0.6;

    /** Height in blocks: 2 + 3 * charge, clamped to [2, 5]. */
    public static double columnHeight(float charge) {
        if (!Float.isFinite(charge)) return COLUMN_MIN_HEIGHT;
        double h = 2.0 + 3.0 * Math.max(0f, Math.min(1f, charge));
        return Math.max(COLUMN_MIN_HEIGHT, Math.min(COLUMN_MAX_HEIGHT, h));
    }

    // ---- moat
    public static final double RING_INNER = 2.5;
    public static final double RING_OUTER = 3.5;
    public static final int MOAT_RIPPLE_TICKS = 10;
    public static final int MOAT_LIFE_TICKS = 200;
    public static final int MOAT_DAMAGE_INTERVAL = 10;
    public static final float MOAT_DAMAGE = 2f;
    public static final int MOAT_FIRE_SECONDS = 4;
    /** Slowness III for one second while a creature is in a cell. */
    public static final int MOAT_SLOW_AMPLIFIER = 2;
    public static final int MOAT_SLOW_TICKS = 20;

    /**
     * The ring cells round (px, pz): every block column whose centre is between {@link #RING_INNER}
     * and {@link #RING_OUTER} blocks away horizontally, in ripple order (counter-clockwise from
     * +x). Each entry is {blockX, blockZ}.
     */
    public static List<int[]> ringCells(double px, double pz) {
        int reach = (int) Math.ceil(RING_OUTER) + 1;
        int cx = (int) Math.floor(px);
        int cz = (int) Math.floor(pz);
        List<int[]> cells = new ArrayList<>();
        for (int x = cx - reach; x <= cx + reach; x++) {
            for (int z = cz - reach; z <= cz + reach; z++) {
                double d = Math.hypot(x + 0.5 - px, z + 0.5 - pz);
                if (d >= RING_INNER && d <= RING_OUTER) cells.add(new int[]{x, z});
            }
        }
        cells.sort(Comparator.comparingDouble(c -> {
            double a = Math.atan2(c[1] + 0.5 - pz, c[0] + 0.5 - px);
            return a < 0 ? a + Math.PI * 2 : a;
        }));
        return cells;
    }

    /** The tick (0-based, within the ripple) on which cell {@code index} of {@code count} melts. */
    public static int rippleTick(int index, int count) {
        if (count <= 0) return 0;
        return Math.min(MOAT_RIPPLE_TICKS - 1, index * MOAT_RIPPLE_TICKS / count);
    }

    /** True if a creature with feet at (ex, ey, ez) stands in the moat cell at block (cx, cy, cz). */
    public static boolean feetInCell(double ex, double ey, double ez, int cx, int cy, int cz) {
        return (int) Math.floor(ex) == cx && (int) Math.floor(ez) == cz && ey >= cy - 0.5 && ey < cy + 1.0;
    }

    // ---- cool to stone
    public static final double COOL_RADIUS = 8.0;
    public static final double COOL_BLOCK_RADIUS = 6.0;
    public static final int COOL_MAX_BLOCK_EDITS = 12;
    /** Creatures standing in a cooled moat are stone-locked this long (3 s). */
    public static final int COOL_LOCK_TICKS = 60;

    /** Real lava cools to stone from a source, to cobblestone when flowing. */
    public static boolean coolsToStone(boolean source) {
        return source;
    }

    // ---- the third gate (ruling L-2)
    public static boolean gatePasses(boolean learnedSeismicSense, boolean learnedMetalbending) {
        return learnedSeismicSense && learnedMetalbending;
    }

    private LavabendingRules() {}
}
