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
}
