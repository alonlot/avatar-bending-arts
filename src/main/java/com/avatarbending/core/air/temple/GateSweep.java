package com.avatarbending.core.air.temple;

/**
 * Contact geometry for one spinning gate panel (spec 4 stage 1; ruling R-GATEGEOM): a flat board
 * of half-width HALF_WIDTH turning about its hub's vertical axis. A player is a vertical cylinder;
 * contact is the distance from the player's axis to the board segment. Pure.
 *
 * Hubs sit 3 blocks apart, so the board tips (1.25) leave a pocket at every diagonal centre
 * (distance 2.12) that is never swept, and the gap between two hubs is only open while both
 * boards are turned away -- which is the timing the trial tests.
 */
public final class GateSweep {
    public static final double HALF_WIDTH = 1.25;
    public static final double HALF_THICKNESS = 0.0625;
    public static final double BOARD_HEIGHT = 3.0;

    private GateSweep() {}

    public static boolean hits(double hx, double hz, double angle, double px, double pz, double radius) {
        double ux = Math.cos(angle), uz = Math.sin(angle);
        double dx = px - hx, dz = pz - hz;
        double t = Math.max(-HALF_WIDTH, Math.min(HALF_WIDTH, dx * ux + dz * uz));
        double nx = px - (hx + ux * t), nz = pz - (hz + uz * t);
        return Math.sqrt(nx * nx + nz * nz) < radius + HALF_THICKNESS;
    }

    /** Starting angle, one of eight, fixed by position so a course never starts aligned. */
    public static double phaseFor(int x, int z) {
        return Math.floorMod(x * 31 + z * 17, 8) * Math.PI / 4.0;
    }

    /** Neighbouring panels counter-rotate, as in the show. */
    public static int directionFor(int x, int z) {
        return Math.floorMod(Math.floorDiv(x, 3) + Math.floorDiv(z, 3), 2) == 0 ? 1 : -1;
    }
}
