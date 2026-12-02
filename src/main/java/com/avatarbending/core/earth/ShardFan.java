package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/** The ironshard cloud's fan (Kuvira): {@code count} unit directions spread evenly in yaw about the look. */
public final class ShardFan {
    public static final int MAX_SHARDS = 12;
    /** Shards of a cast cloud (Kuvira's volley: a thick fan, 6-10 shards). */
    public static final int CLOUD = 8;
    /** Total width of the released fan, degrees. */
    public static final float SPREAD = 36f;
    /** Damage of the whole cloud when every shard lands (the hold's old 6 x 3). */
    public static final float TOTAL_DAMAGE = 18f;

    private ShardFan() {}

    /** Pitch alternation of the released cloud, degrees (so a fan reads from the side as well as from behind). */
    public static final float TILT = 7f;

    public static List<double[]> directions(float yawDeg, float pitchDeg, int count, float spreadDeg) {
        return directions(yawDeg, pitchDeg, count, spreadDeg, 0f);
    }

    /** As {@link #directions(float, float, int, float)}, with every other shard tilted {@code +-tiltDeg} in pitch. */
    public static List<double[]> directions(float yawDeg, float pitchDeg, int count, float spreadDeg, float tiltDeg) {
        int n = Math.max(1, Math.min(count, MAX_SHARDS));
        float spread = Float.isFinite(spreadDeg) ? Math.max(0f, Math.min(spreadDeg, 90f)) : 0f;
        float yaw0 = Float.isFinite(yawDeg) ? yawDeg : 0f;
        float pitch0 = Float.isFinite(pitchDeg) ? pitchDeg : 0f;
        List<double[]> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double offset = n == 1 ? 0 : -spread / 2.0 + spread * i / (n - 1);
            double yaw = Math.toRadians(yaw0 + offset);
            double tilt = Float.isFinite(tiltDeg) ? tiltDeg : 0f;
            double pitch = Math.toRadians(pitch0 + (i % 2 == 0 ? tilt : -tilt));
            // Minecraft look vector: x = -sin(yaw)cos(pitch), y = -sin(pitch), z = cos(yaw)cos(pitch)
            out.add(new double[]{-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)});
        }
        return out;
    }

    /** One shard's share of {@code total} damage across {@code count} shards (count clamped to 1..MAX_SHARDS). */
    public static float damageEach(float total, int count) {
        int n = Math.max(1, Math.min(count, MAX_SHARDS));
        return Float.isFinite(total) ? Math.max(0f, total) / n : 0f;
    }

    /**
     * Entity rotation {yaw, pitch} in degrees that makes a thing modelled along +Z point along
     * {@code (dx, dy, dz)} (Minecraft look convention); {0, 0} for a zero or non-finite direction.
     */
    public static float[] yawPitch(double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(len) || len < 1.0E-9) return new float[] {0f, 0f};
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dy / len))));
        return new float[] {(float) yaw, (float) pitch};
    }

    /**
     * How wide the cloud is while the hold gathers it: tight when the first shard comes loose,
     * opening to {@code full} degrees as the hold nears its end ({@code t} 0..1, eased).
     */
    public static float gatherSpread(float t, float full) {
        float c = Float.isFinite(t) ? Math.max(0f, Math.min(t, 1f)) : 0f;
        float eased = c * c * (3f - 2f * c);
        return Math.max(0f, Math.min(full, 90f)) * (0.25f + 0.75f * eased);
    }

    /** How many of the cloud's shards have come loose {@code t} (0..1) of the way through the hold. */
    public static int gathered(float t, int total) {
        int n = Math.max(1, Math.min(total, MAX_SHARDS));
        float c = Float.isFinite(t) ? Math.max(0f, Math.min(t, 1f)) : 0f;
        return Math.max(1, Math.min(n, 1 + (int) (c * n)));
    }
}
