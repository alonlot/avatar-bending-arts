package com.avatarbending.core.earth;

/**
 * The badgermole cavern's layout relative to the trial controller block (the chamber's centre
 * floor block), as built by {@code build_scripts/earth/generate_badgermole_cavern.py}.
 *
 * <p><b>MIRRORED</b> with the constants block at the top of that script (and its {@code FLARE}
 * table and {@code den_hollow}): change both together. The script places the controller at
 * structure-local (17, 1, 17).
 *
 * <p>A 33x33-block, 4-tall bored-tunnel labyrinth in the manner of the Cave of Two Lovers: the
 * generator lays a 4x4 grid of bore cells (pitch 8; the centre 2x2 cells are the den) and sweeps
 * smooth round tubes (about 5 wide, 4 high, stair-rounded corners) through the 12 ring cells. The
 * constants below (MAZE_CELLS 8, CELL_PITCH 4) only define the 33-block template size. The den is
 * a 15x15 footprint for
 * dy 1..6 that flares above the corridor ceiling into a tall earthen vault (dome top dy 17). The
 * dark zone ("cavern") is the maze, the den and the threshold line east of the maze (dx 17,
 * smooth basalt). Pure: no Minecraft types.
 */
public final class BadgermoleCavernGeometry {
    public static final int MAZE_CELLS = 8;
    public static final int CELL_PITCH = 4;
    public static final int MAZE_SIZE = MAZE_CELLS * CELL_PITCH + 1;      // 33
    public static final int MAZE_HEIGHT = 4;
    /** Where a maze layout template's origin goes, relative to the controller. */
    public static final int[] MAZE_ORIGIN = {-16, 1, -16};
    /** Half-width of the den's square footprint (dy 1..6). */
    public static final int CHAMBER_HALF = 7;
    /** The vault's dome top (dy). */
    public static final int CHAMBER_TOP = 17;
    /** The threshold line (smooth basalt) where the dark begins: controller x + 17. */
    public static final int THRESHOLD_DX = 17;
    /** The dark zone box: dx -16..17, |dz| <= 16, dy 0..CHAMBER_TOP + 1. */
    public static final int CAVERN_MIN_X = MAZE_ORIGIN[0];
    public static final int CAVERN_MAX_X = THRESHOLD_DX;
    public static final int CAVERN_HALF_Z = MAZE_SIZE / 2;
    public static final int CAVERN_MAX_Y = CHAMBER_TOP + 1;
    /** The eight tremor pads in the den floor ({dx, dz}, at dy 0). */
    public static final int[][] PADS = {{5, 0}, {4, 4}, {0, 5}, {-4, 4}, {-5, 0}, {-4, -4}, {0, -5}, {4, -4}};
    /** The two resident badgermoles ({dx, dy, dz}). */
    public static final int[][] MOLE_SPAWNS = {{-3, 1, 3}, {3, 1, -3}};
    /** Template ids (namespace avatarbending): the three maze layouts, never containing the den. */
    public static final String[] LAYOUT_NAMES = {
            "earth/badgermole_maze_a", "earth/badgermole_maze_b", "earth/badgermole_maze_c"};
    /** P-8: the badgermoles rearrange the tunnels every three in-game days. */
    public static final long RESTAMP_INTERVAL_TICKS = 72000L;

    /** The vault radius per dy above the corridor height (script {@code FLARE}). */
    private static final double[] FLARE = new double[CHAMBER_TOP + 1];
    /** The script's flare jitter: {@code 1.4 * (noise(dx, dy // 2, dz, 91) - 0.5)}. */
    private static final double FLARE_JITTER = 1.4;
    private static final int FLARE_SALT = 91;

    static {
        double[] r = {9.6, 11.0, 12.2, 12.9, 13.2, 13.0, 12.4, 11.4, 9.8, 7.4, 4.4};
        System.arraycopy(r, 0, FLARE, 7, r.length);
    }

    private BadgermoleCavernGeometry() {}

    /**
     * The den's hollow (script {@code den_hollow}, exact): the 15x15 square for dy 1..4, its corners
     * rounded for dy 5..6, the jittered flare radius above (the square continuing to dy 9).
     */
    public static boolean inChamber(int dx, int dy, int dz) {
        int cheb = Math.max(Math.abs(dx), Math.abs(dz));
        if (dy >= 1 && dy <= 4) return cheb <= CHAMBER_HALF;
        if (dy == 5 || dy == 6) return cheb <= CHAMBER_HALF && dx * dx + dz * dz <= 92;
        if (dy >= 7 && dy <= CHAMBER_TOP) {
            if (cheb <= CHAMBER_HALF && dy <= 9) return true;
            double r = FLARE[dy] + FLARE_JITTER * (noise(dx, dy / 2, dz, FLARE_SALT) - 0.5);
            return dx * dx + dz * dz <= r * r;
        }
        return false;
    }

    /** The dark zone: maze, den and the threshold line. */
    public static boolean inCavern(int dx, int dy, int dz) {
        return dx >= CAVERN_MIN_X && dx <= CAVERN_MAX_X && Math.abs(dz) <= CAVERN_HALF_Z
                && dy >= 0 && dy <= CAVERN_MAX_Y;
    }

    /** A maze template position (corridor height), outside the den. */
    public static boolean inMaze(int dx, int dy, int dz) {
        int half = MAZE_SIZE / 2;
        return Math.abs(dx) <= half && Math.abs(dz) <= half && dy >= MAZE_ORIGIN[1]
                && dy < MAZE_ORIGIN[1] + MAZE_HEIGHT && Math.max(Math.abs(dx), Math.abs(dz)) > CHAMBER_HALF;
    }

    /** Index into {@link #PADS} of the pad at floor offset (dx, dz), or -1. */
    public static int padIndex(int dx, int dz) {
        for (int i = 0; i < PADS.length; i++) {
            if (PADS[i][0] == dx && PADS[i][1] == dz) return i;
        }
        return -1;
    }

    public static int nextLayout(int current) {
        return Math.floorMod(current + 1, LAYOUT_NAMES.length);
    }

    /** Port of {@code earth_nbt.noise}: deterministic 0..1 hash, bit-exact with the Python. */
    static double noise(int x, int y, int z, int salt) {
        long h = ((long) x * 73856093L) ^ ((long) y * 19349663L) ^ ((long) z * 83492791L)
                ^ ((long) salt * 2654435761L);
        h &= 0x7FFFFFFFL;
        h = ((h ^ (h >> 13)) * 1274126177L) & 0x7FFFFFFFL;
        return ((h ^ (h >> 16)) & 0xFFFFL) / 65535.0;
    }
}
