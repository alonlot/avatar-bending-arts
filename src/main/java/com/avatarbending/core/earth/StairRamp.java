package com.avatarbending.core.earth;

/**
 * Pure geometry of stair folding (earth wave's earth elevator aimed at a staircase): a flight of
 * stairs that climbs one block per step folds into a smooth ramp of slabs that climbs half a block
 * per step - bottom slab, top slab, bottom slab one cell up, ... - so every surface meets the next
 * at a half-block rise and the steps no longer read as steps.
 *
 * <p>Steps are ranked from the lowest (0) upward; the ramp starts in the lowest step's own cell.
 */
public final class StairRamp {
    private StairRamp() {}

    /** The cell height rank {@code k} lands in, given the lowest step's cell height {@code baseY}. */
    public static int cellY(int baseY, int k) {
        return baseY + Math.max(0, k) / 2;
    }

    /** True when rank {@code k} is the top-half slab of its cell (odd ranks), false for the bottom half. */
    public static boolean topHalf(int k) {
        return Math.max(0, k) % 2 == 1;
    }

    /** Height of the walkable surface of rank {@code k}, in blocks from the bottom of the lowest cell. */
    public static double surface(int baseY, int k) {
        return cellY(baseY, k) + (topHalf(k) ? 1.0 : 0.5);
    }
}
