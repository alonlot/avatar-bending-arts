package com.avatarbending.core.earth;

/**
 * The badgermole cavern's layout, relative to the trial controller block (the chamber's centre
 * floor block). MIRRORED at the top of build_scripts/earth/generate_badgermole_cavern.py — change
 * both together (master spec 11 mirror rule).
 *
 * <p>An 8x8-cell labyrinth (4-wide corridors, 1-thick walls, pitch 5: 41x41 blocks, 4 tall) in the
 * manner of the Cave of Two Lovers, whose centre 4x4 cells are one 19x19 chamber, 7 tall. Ruling
 * G-12: the plan's pitch 4 left 3-wide corridors, too narrow for the giant 3.2-wide badgermole (G-11). The dark
 * zone ("cavern") is the maze, the chamber and the threshold corridor east of the maze.
 */
public final class BadgermoleCavernGeometry {
    public static final int MAZE_CELLS = 8;
    public static final int CELL_PITCH = 5;
    public static final int MAZE_SIZE = MAZE_CELLS * CELL_PITCH + 1;
    public static final int MAZE_HEIGHT = 4;
    /** Where a maze layout template is stamped, relative to the controller. */
    public static final int[] MAZE_ORIGIN = {-20, 1, -20};
    public static final int CHAMBER_HALF = 9;
    public static final int CHAMBER_TOP = 7;
    public static final int CAVERN_MIN_X = -20;
    public static final int CAVERN_MAX_X = 21;
    public static final int CAVERN_HALF_Z = 20;
    public static final int CAVERN_MAX_Y = 8;
    /** The eight tremor pads, a ring of radius about 6 in the chamber floor ({dx, dz}). */
    public static final int[][] PADS = {{6, 0}, {4, 4}, {0, 6}, {-4, 4}, {-6, 0}, {-4, -4}, {0, -6}, {4, -4}};
    /** "Two adult badgermoles live in it" ({dx, dy, dz}). */
    public static final int[][] MOLE_SPAWNS = {{-3, 1, 3}, {3, 1, -3}};
    public static final String[] LAYOUT_NAMES = {"badgermole_maze_a", "badgermole_maze_b", "badgermole_maze_c"};
    /** P-8: the badgermoles rearrange the tunnels every three in-game days. */
    public static final long RESTAMP_INTERVAL_TICKS = 72000L;
    /** A slain resident is replaced after one in-game day. */
    public static final long RESPAWN_TICKS = 24000L;

    private BadgermoleCavernGeometry() {}

    public static boolean inChamber(int dx, int dy, int dz) {
        return Math.abs(dx) <= CHAMBER_HALF && Math.abs(dz) <= CHAMBER_HALF && dy >= 1 && dy <= CHAMBER_TOP;
    }

    public static boolean inCavern(int dx, int dy, int dz) {
        return dx >= CAVERN_MIN_X && dx <= CAVERN_MAX_X && Math.abs(dz) <= CAVERN_HALF_Z && dy >= 0 && dy <= CAVERN_MAX_Y;
    }

    public static boolean inCorridors(int dx, int dy, int dz) {
        return inCavern(dx, dy, dz) && !inChamber(dx, dy, dz);
    }

    public static int padIndex(int dx, int dz) {
        for (int i = 0; i < PADS.length; i++) {
            if (PADS[i][0] == dx && PADS[i][1] == dz) return i;
        }
        return -1;
    }

    public static int nextLayout(int current) {
        return (current + 1) % LAYOUT_NAMES.length;
    }
}
