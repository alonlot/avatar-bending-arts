package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure planner for earthbending's "raise": a segment of real blocks is pushed out of the ground
 * (or out of a wall) along a direction, conserving material — master spec 5.4 "raises, lowers,
 * throws and removes every block in the bendable tag ... builds walls and pillars that stay".
 *
 * <p>Offsets are measured along the raise direction from the surface block (0), negative going
 * deeper. The top {@code len} blocks of the segment each move {@code h} cells outward, processed
 * surface-first so no move ever overwrites a block that has not moved yet; the deepest {@code h}
 * cells are vacated (a hidden void underground). The height is clamped to one less than the
 * segment so the raised column always stays continuous with the ground it came out of, and the
 * segment to at most {@code 2h} so the void sits well below the surface.
 */
public final class RaisePlan {

    /** One block moving from offset {@code from} to offset {@code to}. */
    public record Move(int from, int to) {}

    /** The ordered moves, then the offsets to clear afterwards. */
    public record Plan(List<Move> moves, List<Integer> vacated) {
        public int height() {
            return moves.isEmpty() ? 0 : moves.get(0).to() - moves.get(0).from();
        }
    }

    public static final Plan EMPTY = new Plan(List.of(), List.of());

    private RaisePlan() {}

    /**
     * @param segmentLength consecutive bendable blocks from the surface going against the direction
     * @param freeCells     consecutive placeable cells beyond the surface along the direction
     * @param height        requested height
     */
    public static Plan plan(int segmentLength, int freeCells, int height) {
        int h = Math.min(Math.max(0, height), Math.max(0, freeCells));
        h = Math.min(h, Math.max(0, segmentLength - 1));
        if (h <= 0) return EMPTY;
        int len = Math.min(segmentLength, 2 * h);
        List<Move> moves = new ArrayList<>(len);
        for (int i = 0; i < len; i++) moves.add(new Move(-i, -i + h));
        int lowestNew = h - len + 1;
        List<Integer> vacated = new ArrayList<>(h);
        for (int o = -(len - 1); o <= 0; o++) {
            if (o < lowestNew) vacated.add(o);
        }
        return new Plan(List.copyOf(moves), List.copyOf(vacated));
    }
}
