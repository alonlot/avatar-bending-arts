package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure geometry of the earth shelter (earth spec #3: "an instant dome for cover or to sleep in";
 * Toph's travel shelters): the integer cells whose distance from the bender's feet block lies in
 * [r - 0.5, r + 0.5), at or above ground level, ordered bottom-up (then nearest the axis first) so
 * the dome is built from the ground like a real one. For r = 2 the feet and head cells stay open
 * and the roof sits right above the head; the shell is closed to 6-connected air.
 */
public final class ShelterShape {
    private ShelterShape() {}

    /** Shell cells as {dx, dy, dz} from the feet block, bottom-up. */
    public static List<int[]> shell(int radius) {
        if (radius < 1) throw new IllegalArgumentException("radius must be >= 1, was " + radius);
        List<int[]> out = new ArrayList<>();
        double inner = radius - 0.5;
        double outer = radius + 0.5;
        for (int dy = 0; dy <= radius + 1; dy++) {
            for (int dx = -radius - 1; dx <= radius + 1; dx++) {
                for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d >= inner && d < outer) out.add(new int[]{dx, dy, dz});
                }
            }
        }
        out.sort(Comparator.<int[]>comparingInt(c -> c[1]).thenComparingInt(c -> c[0] * c[0] + c[2] * c[2]));
        return out;
    }

    /** The shell's layers (by dy), bottom-up: the dome closes one ring at a time. */
    public static List<List<int[]>> layers(int radius) {
        List<List<int[]>> layers = new ArrayList<>();
        int current = Integer.MIN_VALUE;
        for (int[] c : shell(radius)) {
            if (c[1] != current) {
                layers.add(new ArrayList<>());
                current = c[1];
            }
            layers.get(layers.size() - 1).add(c);
        }
        return layers;
    }

    /**
     * Which shell cells are drawn as stairs: every cell above the ground ring except the cap in the
     * middle of the roof, so the dome steps in and rounds off instead of rising in vertical sides and
     * a flat lid. Returns the stair's {@code facing} as {dx, dz} - the side of its high back - which
     * points toward the dome's axis (the high side is toward the bender, the low step outward), or
     * {@code null} for a full block. A stair keeps its lower half whole, so the shell stays closed.
     */
    public static int[] stairFacing(int dx, int dy, int dz) {
        if (dy < 1 || (dx == 0 && dz == 0)) return null;
        if (Math.abs(dx) >= Math.abs(dz)) return new int[]{-Integer.signum(dx), 0};
        return new int[]{0, -Integer.signum(dz)};
    }

    /**
     * The stair block path (no namespace) that reads as rubble of the ground {@code source} (a block
     * path): packed earth and mud give mud brick, stone cobblestone, sand its sandstone, and so on,
     * the same rock the earth armour is drawn as.
     */
    public static String stairPath(String source) {
        if (source.equals("mud") || source.equals("muddy_mangrove_roots") || source.equals("mud_bricks")
                || source.equals("dirt") || source.equals("grass_block") || source.equals("coarse_dirt")
                || source.equals("podzol") || source.equals("mycelium") || source.equals("rooted_dirt")
                || source.equals("dirt_path") || source.equals("farmland") || source.equals("moss_block")
                || source.equals("packed_mud")) return "mud_brick_stairs";
        if (source.contains("red_sand")) return "red_sandstone_stairs";
        if (source.equals("sand") || source.endsWith("sandstone")) return "sandstone_stairs";
        if (source.equals("clay") || source.endsWith("terracotta")) return "brick_stairs";
        if (source.contains("deepslate")) return "cobbled_deepslate_stairs";
        if (source.equals("blackstone") || source.equals("basalt") || source.equals("smooth_basalt")) return "blackstone_stairs";
        if (source.equals("netherrack")) return "nether_brick_stairs";
        if (source.equals("andesite") || source.equals("diorite") || source.equals("granite")) return source + "_stairs";
        if (source.equals("gravel")) return "andesite_stairs";
        return "cobblestone_stairs";
    }
}
