package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.List;

/**
 * The canal lock chamber, in lock-local coordinates (water spec section 3; ruling P-8). Pure.
 * {@code build_scripts/water/canal_lock.py} mirrors these constants; the GameTest on the real
 * {@code pieces/canal_lock} template fails if the two ever drift.
 *
 * <pre>
 *   along  a : chamber -3..3, lower gate -4, upper gate +4   (the stone's facing.getClockWise())
 *   inward w : 0 the stone's wall, 1..3 the chamber, 4 the far wall (facing.getOpposite())
 *   up     dy: floor -4, low surface -1, the rise fills 0, 1, 2 (high surface +2)
 * </pre>
 */
public final class CanalLockGeometry {

    public static final int HALF_LENGTH = 3;
    public static final int WIDTH = 3;
    public static final int GATE_OFFSET = 4;
    public static final int LAYERS = 3;
    public static final int FLOOR_DY = -4;
    public static final int LOW_SURFACE_DY = -1;
    public static final int HIGH_SURFACE_DY = 2;

    public record Cell(int along, int inward, int up) {}

    private CanalLockGeometry() {}

    /** The chamber cells the rise fills at height {@code layer} (0..LAYERS-1). */
    public static List<Cell> layer(int layer) {
        if (layer < 0 || layer >= LAYERS) throw new IllegalArgumentException("layer " + layer);
        List<Cell> cells = new ArrayList<>();
        for (int a = -HALF_LENGTH; a <= HALF_LENGTH; a++) {
            for (int w = 1; w <= WIDTH; w++) cells.add(new Cell(a, w, layer));
        }
        return cells;
    }

    /** The gate cells above the low water: lower gate at a = -4, upper gate at a = +4. */
    public static List<Cell> gate(boolean upper) {
        int a = upper ? GATE_OFFSET : -GATE_OFFSET;
        List<Cell> cells = new ArrayList<>();
        for (int dy = 0; dy < LAYERS; dy++) {
            for (int w = 1; w <= WIDTH; w++) cells.add(new Cell(a, w, dy));
        }
        return cells;
    }
}
