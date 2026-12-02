package com.avatarbending.ability.fire;

/**
 * The numbers and geometry of Flame Shield (Fire spec ability 8; canon "flame shield / wall of
 * flames / disappearing fire", Jeong Jeong), as pure constants and arithmetic (no Minecraft types,
 * so JUnit tests it). Vectors are plain {@code double[3]} or loose components.
 *
 * <p>Three shapes of the same hazard:
 * <ul>
 *   <li><b>DEFLECT</b> (the family root, the spec's "L hold: deflection shield"): a flat disc of
 *       flame held {@link #DEFLECT_DISTANCE} blocks in front of the eye, facing where the caster
 *       looks, following them for as long as it lasts.</li>
 *   <li><b>WALL</b> (the modifier variant, "R: placed wall"): a fixed slab of flame standing on the
 *       ground in front of the caster, {@link #WALL_HALF_WIDTH} x 2 wide and {@link #WALL_HEIGHT}
 *       tall.</li>
 *   <li><b>SPHERE</b> (the shift variant, "(master) sphere of fire that masks an escape"): a ball
 *       of flame of {@link #SPHERE_RADIUS} blocks round the caster, following them.</li>
 * </ul>
 *
 * <p>Every shape does two things: (1) it INTERCEPTS projectiles that fly into it (the swept
 * segment tests below), and (2) it burns, once each, the creatures that touch it (box tests below).
 */
public final class FlameShieldMath {

    // ---- DEFLECT -----------------------------------------------------------------------------

    /** The disc's centre is this far ahead of the eye along the look vector. */
    public static final double DEFLECT_DISTANCE = 1.3;
    /** The disc's centre hangs this far below the eye (chest height, in front of the guarding hands). */
    public static final double DEFLECT_DROP = 0.4;
    /** Radius of the disc (2.2 across: a shield the size of a person's guard, not a pillar). */
    public static final double DEFLECT_RADIUS = 1.1;
    /** Half of the disc's thickness along its axis (a projectile only has to cross this slab). */
    public static final double DEFLECT_HALF_THICKNESS = 0.5;
    /** Creatures whose box comes within this of the disc's centre are burned and parried. */
    public static final double DEFLECT_CONTACT_RADIUS = 1.2;
    public static final float DEFLECT_DAMAGE = 3.0f;
    public static final double DEFLECT_KNOCKBACK = 0.5;
    public static final double DEFLECT_LIFT = 0.3;
    /** Life of a tapped shield, ticks (the plan's 60). */
    public static final int DEFLECT_MIN_LIFE_TICKS = 60;
    /** Life of a fully held shield, ticks. Below the client's 200 tick sustained-effect lease. */
    public static final int DEFLECT_MAX_LIFE_TICKS = 120;

    // ---- WALL --------------------------------------------------------------------------------

    public static final double WALL_HALF_WIDTH = 2.5;
    public static final double WALL_HEIGHT = 3.0;
    public static final double WALL_HALF_THICKNESS = 0.4;
    public static final float WALL_DAMAGE = 3.0f;
    /** Seconds a creature burned by the wall keeps burning (only if the hit landed). */
    public static final int WALL_IGNITE_SECONDS = 3;
    public static final int WALL_LIFE_TICKS = 200;
    /** How far ahead of the caster the wall is placed, at most. */
    public static final double WALL_RANGE = 4.0;
    /** ...and at least (a caster pressed against a wall still gets the wall in front of them,
     *  not under their feet). */
    public static final double WALL_MIN_DISTANCE = 1.0;
    /** Gap left between the wall's centre and an obstacle it would otherwise be placed inside. */
    public static final double WALL_STANDOFF = 0.8;
    /** Blocks searched downward for the ground under the wall's position. */
    public static final int WALL_FLOOR_SCAN = 4;

    // ---- SPHERE ------------------------------------------------------------------------------

    public static final double SPHERE_RADIUS = 2.0;
    public static final float SPHERE_DAMAGE = 3.0f;
    public static final double SPHERE_KNOCKBACK = 0.6;
    public static final double SPHERE_LIFT = 0.35;
    public static final int SPHERE_IGNITE_SECONDS = 2;
    public static final int SPHERE_LIFE_TICKS = 100;

    // ---- interception ------------------------------------------------------------------------

    /** A deflected solid projectile keeps this fraction of its speed (the shield costs it energy). */
    public static final double REFLECT_SPEED_KEEP = 0.6;
    /** At most this many projectiles are intercepted per shield per tick (bounded server work). */
    public static final int MAX_INTERCEPTS_PER_TICK = 16;
    /** Projectiles are searched this far beyond the shield's own extent: the fastest one moves up
     *  to {@code FireProjectileConstruct.Params.MAX_SPEED} = 8 blocks per tick. */
    public static final double SEARCH_MARGIN = 10.0;
    /** A projectile slower than this (blocks per tick) is resting (an arrow in a wall): ignored. */
    public static final double MIN_PROJECTILE_SPEED = 0.05;

    private FlameShieldMath() {}

    // ---- life --------------------------------------------------------------------------------

    /** Life of the deflection shield for a release at {@code charge} (0 tap .. 1 full hold). */
    public static int deflectLifeTicks(float charge) {
        float c = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        return Math.round(DEFLECT_MIN_LIFE_TICKS + (DEFLECT_MAX_LIFE_TICKS - DEFLECT_MIN_LIFE_TICKS) * c);
    }

    // ---- reflection --------------------------------------------------------------------------

    /**
     * {@code v} mirrored about the plane whose unit normal is {@code n} (a bounce), times
     * {@code keep}: {@code keep * (v - 2 (v.n) n)}.
     */
    public static double[] reflect(double vx, double vy, double vz, double nx, double ny, double nz, double keep) {
        double dot = vx * nx + vy * ny + vz * nz;
        return new double[] {
                keep * (vx - 2.0 * dot * nx),
                keep * (vy - 2.0 * dot * ny),
                keep * (vz - 2.0 * dot * nz)};
    }

    /**
     * Whether a projectile moving with {@code vDotN} (velocity dotted with the shield's OUTWARD
     * normal) is flying into a one-sided shield (a disc facing out from the caster, a sphere): only
     * a projectile coming in against the outward normal counts. A projectile already leaving (a
     * deflected one, or one fired from inside) is never intercepted again.
     */
    public static boolean approachesOutward(double vDotN) {
        return vDotN < -1e-9;
    }

    /**
     * Whether a projectile is flying into a two-sided plane (the wall): {@code signedDistance} is
     * its side of the plane ({@code (p - centre) . n}), {@code vDotN} its velocity along the same
     * normal. Approaching means moving toward the plane from whichever side it is on; a projectile
     * exactly on the plane counts as approaching whenever it moves across it.
     */
    public static boolean approachesPlane(double vDotN, double signedDistance) {
        if (signedDistance == 0.0) return Math.abs(vDotN) > 1e-9;
        return signedDistance * vDotN < -1e-9;
    }

    // ---- swept segment tests (a projectile's next step: from p along d) -----------------------

    /**
     * Whether the segment from {@code (ax, ay, az)} to {@code a + d} touches a disc of
     * {@code radius} and {@code halfThickness} (a short cylinder) centred on {@code c} with its
     * axis along the unit vector {@code n}. Swept, so a fast projectile cannot jump over the slab.
     */
    public static boolean segmentHitsDisc(double ax, double ay, double az, double dx, double dy, double dz,
                                          double cx, double cy, double cz, double nx, double ny, double nz,
                                          double radius, double halfThickness) {
        double s0 = (ax - cx) * nx + (ay - cy) * ny + (az - cz) * nz;
        double ds = dx * nx + dy * ny + dz * nz;
        double t0, t1;
        if (Math.abs(ds) < 1e-12) {
            if (Math.abs(s0) > halfThickness) return false;
            t0 = 0.0;
            t1 = 1.0;
        } else {
            double ta = (-halfThickness - s0) / ds;
            double tb = (halfThickness - s0) / ds;
            t0 = Math.max(0.0, Math.min(ta, tb));
            t1 = Math.min(1.0, Math.max(ta, tb));
            if (t0 > t1) return false;
        }
        // Lateral (in-plane) offset from the axis, linear in t: l(t) = l0 + t * dl. The nearest the
        // segment's slab portion comes to the axis decides the hit.
        double l0x = (ax - cx) - s0 * nx, l0y = (ay - cy) - s0 * ny, l0z = (az - cz) - s0 * nz;
        double dlx = dx - ds * nx, dly = dy - ds * ny, dlz = dz - ds * nz;
        double dd = dlx * dlx + dly * dly + dlz * dlz;
        double t = dd < 1e-18 ? t0 : -(l0x * dlx + l0y * dly + l0z * dlz) / dd;
        t = Math.max(t0, Math.min(t1, t));
        double lx = l0x + t * dlx, ly = l0y + t * dly, lz = l0z + t * dlz;
        return lx * lx + ly * ly + lz * lz <= radius * radius;
    }

    /** Whether the segment from {@code a} to {@code a + d} comes within {@code radius} of {@code c}. */
    public static boolean segmentHitsSphere(double ax, double ay, double az, double dx, double dy, double dz,
                                            double cx, double cy, double cz, double radius) {
        double dd = dx * dx + dy * dy + dz * dz;
        double t = dd < 1e-18 ? 0.0 : ((cx - ax) * dx + (cy - ay) * dy + (cz - az) * dz) / dd;
        t = Math.max(0.0, Math.min(1.0, t));
        double px = ax + t * dx - cx, py = ay + t * dy - cy, pz = az + t * dz - cz;
        return px * px + py * py + pz * pz <= radius * radius;
    }

    /**
     * Whether the segment from {@code a} to {@code a + d} touches the wall: a slab standing on
     * {@code (bx, by, bz)} (the middle of its foot), whose faces have the horizontal unit normal
     * {@code (nx, nz)}, {@code 2 * halfWidth} wide along the perpendicular, {@code height} tall
     * and {@code 2 * halfThickness} thick (the slab method in the wall's own frame).
     */
    public static boolean segmentHitsWall(double ax, double ay, double az, double dx, double dy, double dz,
                                          double bx, double by, double bz, double nx, double nz,
                                          double halfWidth, double height, double halfThickness) {
        double ux = -nz, uz = nx; // the wall's width axis
        double[] start = {(ax - bx) * ux + (az - bz) * uz, ay - by, (ax - bx) * nx + (az - bz) * nz};
        double[] dir = {dx * ux + dz * uz, dy, dx * nx + dz * nz};
        double[] lo = {-halfWidth, 0.0, -halfThickness};
        double[] hi = {halfWidth, height, halfThickness};
        double t0 = 0.0, t1 = 1.0;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(dir[i]) < 1e-12) {
                if (start[i] < lo[i] || start[i] > hi[i]) return false;
            } else {
                double ta = (lo[i] - start[i]) / dir[i];
                double tb = (hi[i] - start[i]) / dir[i];
                t0 = Math.max(t0, Math.min(ta, tb));
                t1 = Math.min(t1, Math.max(ta, tb));
                if (t0 > t1) return false;
            }
        }
        return true;
    }

    // ---- creature contact (axis-aligned boxes) -------------------------------------------------

    /** Whether the box comes within {@code radius} of the point {@code (cx, cy, cz)}. */
    public static boolean boxTouchesSphere(double cx, double cy, double cz, double radius,
                                           double minX, double minY, double minZ,
                                           double maxX, double maxY, double maxZ) {
        double dx = Math.max(Math.max(minX - cx, 0.0), cx - maxX);
        double dy = Math.max(Math.max(minY - cy, 0.0), cy - maxY);
        double dz = Math.max(Math.max(minZ - cz, 0.0), cz - maxZ);
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    /**
     * Whether an axis-aligned box overlaps the wall slab (same parameters as
     * {@link #segmentHitsWall}). A separating-axis test in the horizontal plane (the wall's two
     * axes and the box's two axes) plus a vertical interval overlap; edges count.
     */
    public static boolean boxTouchesWall(double bx, double by, double bz, double nx, double nz,
                                         double halfWidth, double height, double halfThickness,
                                         double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        if (maxY < by || minY > by + height) return false;
        double ux = -nz, uz = nx;
        double hx = (maxX - minX) / 2.0, hz = (maxZ - minZ) / 2.0;
        double cx = (minX + maxX) / 2.0 - bx, cz = (minZ + maxZ) / 2.0 - bz;
        // The box's centre in the wall's frame, and how far the box reaches along each wall axis.
        double alongU = cx * ux + cz * uz;
        double alongN = cx * nx + cz * nz;
        double reachU = hx * Math.abs(ux) + hz * Math.abs(uz);
        double reachN = hx * Math.abs(nx) + hz * Math.abs(nz);
        if (Math.abs(alongU) > halfWidth + reachU) return false;
        if (Math.abs(alongN) > halfThickness + reachN) return false;
        // The wall's reach along the world axes (its footprint's half extents).
        double wallX = halfWidth * Math.abs(ux) + halfThickness * Math.abs(nx);
        double wallZ = halfWidth * Math.abs(uz) + halfThickness * Math.abs(nz);
        return Math.abs(cx) <= wallX + hx && Math.abs(cz) <= wallZ + hz;
    }

    // ---- placement -----------------------------------------------------------------------------

    /**
     * The horizontal unit direction the wall is placed along: the horizontal part of the look
     * vector, or - looking straight up or down, where it vanishes - the caster's yaw (Minecraft
     * convention: yaw 0 faces +Z, 90 faces -X).
     *
     * @return {x, z}
     */
    public static double[] horizontalDirection(double lookX, double lookZ, double yawDegrees) {
        double len = Math.sqrt(lookX * lookX + lookZ * lookZ);
        if (len > 1e-4 && Double.isFinite(len)) return new double[] {lookX / len, lookZ / len};
        double yaw = Math.toRadians(Double.isFinite(yawDegrees) ? yawDegrees : 0.0);
        return new double[] {-Math.sin(yaw), Math.cos(yaw)};
    }

    /**
     * How far ahead of the caster the wall stands: {@link #WALL_RANGE}, pulled in to stand
     * {@link #WALL_STANDOFF} short of an obstacle {@code obstacleDistance} blocks ahead (pass
     * {@code Double.POSITIVE_INFINITY} for none), never closer than {@link #WALL_MIN_DISTANCE}.
     */
    public static double wallDistance(double obstacleDistance) {
        double d = Double.isNaN(obstacleDistance) ? WALL_RANGE : obstacleDistance - WALL_STANDOFF;
        return Math.max(WALL_MIN_DISTANCE, Math.min(WALL_RANGE, d));
    }
}
