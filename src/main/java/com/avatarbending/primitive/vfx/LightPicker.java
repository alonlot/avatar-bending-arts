package com.avatarbending.primitive.vfx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Chooses where the dynamic lights of this tick go (pure, tested): every effect offers a light
 * at a block cell with a level; offers in the same cell keep the brightest; the result is the
 * {@code max} best cells, brightest first and nearest the viewer on ties. The client turns the
 * picks into short-lived light blocks. Cells are packed longs ({@link #pack}).
 */
public final class LightPicker {

    public record Pick(int x, int y, int z, int level) {}

    private final Map<Long, int[]> offers = new HashMap<>();

    /** Offers a light of {@code level} (clamped 1..15) at block cell (x, y, z). */
    public void offer(int x, int y, int z, int level) {
        if (level <= 0) return;
        int l = Math.min(15, level);
        long key = pack(x, y, z);
        int[] cur = offers.get(key);
        if (cur == null) offers.put(key, new int[] {x, y, z, l});
        else cur[3] = Math.max(cur[3], l);
    }

    public void clear() {
        offers.clear();
    }

    public int size() {
        return offers.size();
    }

    /** The best {@code max} cells for a viewer at (vx, vy, vz). */
    public List<Pick> pick(int max, double vx, double vy, double vz) {
        List<int[]> all = new ArrayList<>(offers.values());
        all.sort(Comparator.<int[]>comparingInt(o -> -o[3]).thenComparingDouble(o -> {
            double dx = o[0] + 0.5 - vx, dy = o[1] + 0.5 - vy, dz = o[2] + 0.5 - vz;
            return dx * dx + dy * dy + dz * dz;
        }));
        List<Pick> out = new ArrayList<>(Math.min(max, all.size()));
        for (int i = 0; i < all.size() && out.size() < max; i++) {
            int[] o = all.get(i);
            out.add(new Pick(o[0], o[1], o[2], o[3]));
        }
        return out;
    }

    /**
     * How much light a mesh of this kind and size gives (0 = none): flashes and bolts are blinding
     * but short, held bodies of fire light their surroundings, flat waves give none.
     */
    public static int levelFor(com.avatarbending.primitive.MeshKind kind, float radius, float intensity) {
        int base = switch (kind) {
            case FLASH, BOLT -> 15;
            case CONE, WALL, RING, SHELL -> 13;
            case ORB -> radius >= 0.25f ? 12 : 9;
            case CRESCENT -> 11;
            case POOL -> 12;
            case SHOCKWAVE -> 0;
        };
        if (base == 0) return 0;
        return Math.max(1, Math.min(15, Math.round(base * Math.min(1.2f, Math.max(0.5f, intensity)))));
    }

    /** Packs a cell the way {@code BlockPos.asLong} does (26/12/26 bits). */
    public static long pack(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | ((long) y & 0xFFFL);
    }
}
