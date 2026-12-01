package com.avatarbending.core.earth;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Creeping metal's path (earth spec #13 R: "a ripple of warped metal races along [a metal
 * surface] to the target"): the shortest face-connected path through metal cells from the start
 * to any metal cell under or beside the goal (|dx| <= 1, |dz| <= 1, goalY - 1 <= y <= goalY).
 * Breadth-first, bounded by {@code maxNodes} visited cells. Pure.
 */
public final class MetalRipple {
    public static final int MAX_NODES = 256;

    @FunctionalInterface
    public interface Cells {
        boolean metal(int x, int y, int z);
    }

    private static final int[][] STEPS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private MetalRipple() {}

    /** The path from {@code start} (first) to the metal under or beside {@code goal}; empty if none. */
    public static List<int[]> path(int[] start, int[] goal, Cells cells, int maxNodes) {
        if (!cells.metal(start[0], start[1], start[2])) return List.of();
        Map<Long, Long> parent = new HashMap<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        long s = key(start[0], start[1], start[2]);
        parent.put(s, s);
        queue.add(start.clone());
        int visited = 0;
        while (!queue.isEmpty() && visited < Math.max(1, maxNodes)) {
            int[] c = queue.poll();
            visited++;
            if (arrived(c, goal)) return unwind(parent, key(c[0], c[1], c[2]));
            for (int[] d : STEPS) {
                int x = c[0] + d[0], y = c[1] + d[1], z = c[2] + d[2];
                long k = key(x, y, z);
                if (parent.containsKey(k) || !cells.metal(x, y, z)) continue;
                parent.put(k, key(c[0], c[1], c[2]));
                queue.add(new int[]{x, y, z});
            }
        }
        return List.of();
    }

    /** True if {@code c} is under or beside {@code goal} (|dx| <= 1, |dz| <= 1, goalY - 1 <= y <= goalY). */
    public static boolean arrived(int[] c, int[] goal) {
        return Math.abs(c[0] - goal[0]) <= 1 && Math.abs(c[2] - goal[2]) <= 1 && c[1] >= goal[1] - 1 && c[1] <= goal[1];
    }

    private static List<int[]> unwind(Map<Long, Long> parent, long end) {
        List<int[]> out = new ArrayList<>();
        long k = end;
        while (true) {
            out.add(unkey(k));
            long p = parent.get(k);
            if (p == k) break;
            k = p;
        }
        Collections.reverse(out);
        return out;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    private static int[] unkey(long k) {
        int x = (int) (k >> 38);
        int z = (int) (k << 26 >> 38);
        int y = (int) (k << 52 >> 52);
        return new int[]{x, y, z};
    }
}
