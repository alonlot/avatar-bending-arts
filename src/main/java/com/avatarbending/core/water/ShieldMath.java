package com.avatarbending.core.water;

/**
 * Water's defensive masses as numbers: #4 Water Shield's disc and sphere and #12's water rings
 * (they share {@code WaterWardConstruct}). Pure: no Minecraft types, vectors are plain doubles.
 *
 * <p>Spec #4's canon caveat is a mechanic here: "the shield <b>needs compression or it fails</b> -
 * Katara's hasty shield at the Spirit Oasis did not stop the fire - so an uncharged shield blocks
 * little". Compression is the cast's charge (hold L): at or above {@link #MIN_COMPRESSION} the disc
 * turns a projectile back ({@link #deflects}); below it the projectile only loses some speed
 * ({@link #slowFactor}) and comes on through.
 */
public final class ShieldMath {
    /** The hold a disc needs before it turns anything back (half a full hold). */
    public static final float MIN_COMPRESSION = 0.5f;
    /** Speed kept by a deflected projectile (it is mirrored about the shield's face). */
    public static final double DEFLECT_RETURN = 0.8;
    /** Phase Change's water pinwheel throws deflections back harder than they came. */
    public static final double PINWHEEL_RETURN = 1.3;
    /** The disc floats this far in front of the eye, along the look (it tracks the crosshair). */
    public static final double DISC_DISTANCE = 1.4;
    /** ...and this far below the eye: the disc is held at the hands (chest height), not at the face. */
    public static final double DISC_DROP = 0.4;
    /** Half the disc's thickness: a projectile this close to its plane counts as touching it. */
    public static final double DISC_HALF_THICKNESS = 0.35;
    /** The water sphere enclosing the bender (shift). */
    public static final double SPHERE_RADIUS = 2.2;
    /** A tapped disc lives this long; a full hold adds {@link #DISC_HOLD_LIFE}. */
    public static final int DISC_BASE_LIFE = 40;
    public static final int DISC_HOLD_LIFE = 80;
    public static final int SPHERE_LIFE = 100;
    /** Below this speed (blocks/tick) a projectile is resting, not attacking. */
    public static final double MIN_PROJECTILE_SPEED = 0.05;

    private ShieldMath() {}

    /** Spec #4: only a compressed disc turns a projectile back. */
    public static boolean deflects(float compression) { return compression >= MIN_COMPRESSION; }

    /** Velocity factor for a projectile that gets through: 0.9 for a tap down to 0.5 at the threshold. */
    public static double slowFactor(float compression) {
        double c = Math.max(0.0, Math.min(1.0, clamp01(compression) / MIN_COMPRESSION));
        return 0.9 - 0.4 * c;
    }

    /** Disc radius: a compressed disc is a broad, dense wall of water (1.1 to 1.5 blocks, times the size). */
    public static double discRadius(float compression, float size) {
        double s = Double.isFinite(size) ? Math.max(0.8, Math.min(2.0, size)) : 1.0;
        return (1.1 + 0.4 * clamp01(compression)) * s;
    }

    /** How long a disc stands: the hold that compressed it also sustains it. */
    public static int discLifeTicks(float compression) {
        return DISC_BASE_LIFE + Math.round(DISC_HOLD_LIFE * clamp01(compression));
    }

    /** #12: one, two or three rings orbit wider as more are raised. */
    public static double ringsRadius(int rings) {
        return 1.2 + 0.25 * Math.max(1, Math.min(3, rings));
    }

    /** True if the segment a-b passes within {@code r} of centre c. */
    public static boolean segmentHitsSphere(double ax, double ay, double az, double bx, double by, double bz,
                                            double cx, double cy, double cz, double r) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double len2 = dx * dx + dy * dy + dz * dz;
        double t = len2 < 1e-12 ? 0 : ((cx - ax) * dx + (cy - ay) * dy + (cz - az) * dz) / len2;
        t = Math.max(0, Math.min(1, t));
        double px = ax + dx * t - cx, py = ay + dy * t - cy, pz = az + dz * t - cz;
        return px * px + py * py + pz * pz <= r * r;
    }

    /**
     * True if the segment a-b passes through the disc at c with unit normal n and radius r, i.e.
     * it reaches the disc's slab ({@link #DISC_HALF_THICKNESS} either side of the plane) at a point
     * no farther than r from the axis.
     */
    public static boolean segmentCrossesDisc(double ax, double ay, double az, double bx, double by, double bz,
                                             double cx, double cy, double cz, double nx, double ny, double nz,
                                             double r) {
        double da = (ax - cx) * nx + (ay - cy) * ny + (az - cz) * nz;
        double db = (bx - cx) * nx + (by - cy) * ny + (bz - cz) * nz;
        double h = DISC_HALF_THICKNESS;
        if ((da > h && db > h) || (da < -h && db < -h)) return false;
        double t;
        if (Math.abs(da - db) < 1e-12) t = 0;
        else t = Math.max(0, Math.min(1, da / (da - db))); // where it meets the plane (or its nearest point)
        double px = ax + (bx - ax) * t - cx, py = ay + (by - ay) * t - cy, pz = az + (bz - az) * t - cz;
        double along = px * nx + py * ny + pz * nz;
        double rx = px - along * nx, ry = py - along * ny, rz = pz - along * nz;
        return rx * rx + ry * ry + rz * rz <= r * r;
    }

    /** True if velocity v moves against the outward normal n (into the shield, not away from it). */
    public static boolean approaches(double vx, double vy, double vz, double nx, double ny, double nz) {
        return vx * nx + vy * ny + vz * nz < 0;
    }

    /**
     * Where along a-b (0..1) the segment first enters the sphere at c of radius r; 0 when a is
     * already inside, -1 when it never does.
     */
    public static double sphereEntry(double ax, double ay, double az, double bx, double by, double bz,
                                     double cx, double cy, double cz, double r) {
        double fx = ax - cx, fy = ay - cy, fz = az - cz;
        double c = fx * fx + fy * fy + fz * fz - r * r;
        if (c <= 0) return 0;
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double a = dx * dx + dy * dy + dz * dz;
        if (a < 1e-12) return -1;
        double b = 2 * (fx * dx + fy * dy + fz * dz);
        double disc = b * b - 4 * a * c;
        if (disc < 0) return -1;
        double t = (-b - Math.sqrt(disc)) / (2 * a);
        return t >= 0 && t <= 1 ? t : -1;
    }

    /**
     * Velocity v mirrored about the plane with unit normal n, scaled by {@code keep}: the circular
     * parry turns the attack aside rather than stopping it dead. Returns {x, y, z}.
     */
    public static double[] reflect(double vx, double vy, double vz, double nx, double ny, double nz, double keep) {
        double d = vx * nx + vy * ny + vz * nz;
        return new double[] {(vx - 2 * d * nx) * keep, (vy - 2 * d * ny) * keep, (vz - 2 * d * nz) * keep};
    }

    private static float clamp01(float v) {
        return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f;
    }
}
