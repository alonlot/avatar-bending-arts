package com.avatarbending.core.water;

/**
 * The numbers and geometry of #6 Water Cloak's tendrils (Katara against Azula in the Crystal
 * Catacombs; Ming-Hua). Pure: no Minecraft types, JUnit-tested. Positions are in the bender's BODY
 * frame: {@code right}, {@code up} (from the feet), {@code forward}.
 *
 * <p>The tendrils are round water arms: two wound round the forearms, the others rooted on the shoulders
 * and hips, all at the sides of the body (the chest and head stay clear), each ending in a curl.
 */
public final class WaterCloakRules {
    private WaterCloakRules() {}

    public static final int CLOAK_TENDRILS = 2;
    public static final int OCTOPUS_TENDRILS = 6;
    public static final int LIFE_TICKS = 400;
    /** Ice tips stay frozen this long, then the tips thaw back into water. */
    public static final int ICE_TIP_TICKS = 200;

    /** One strike: the tip shoots out over {@link #STRIKE_OUT_TICKS}, lands, and recoils over the rest. */
    public static final int STRIKE_OUT_TICKS = 3;
    public static final int STRIKE_TICKS = 8;
    /** A tendril strikes again no sooner than this after its last strike began. */
    public static final int CLOAK_PERIOD = 16;
    public static final int OCTOPUS_PERIOD = 12;

    public static final double CLOAK_REACH = 4.5;
    public static final double OCTOPUS_REACH = 5.0;
    /** Frozen tips are spears: longer. */
    public static final double ICE_REACH_BONUS = 1.5;
    /** Incoming projectiles inside this radius of the chest are swatted. */
    public static final double PARRY_RADIUS = 3.5;

    public static final float CLOAK_DAMAGE = 3f;
    public static final float OCTOPUS_DAMAGE = 3f;
    public static final float ICE_DAMAGE = 6f;
    /** The cloak's tendrils are water ropes: a struck creature is held this long. */
    public static final int GRAB_TICKS = 30;
    /** ...this far in front of the bender. */
    public static final double GRAB_DISTANCE = 2.5;

    /** A body-frame point. */
    public record Point(double right, double up, double forward) {
        public Point lerp(Point o, double t) {
            return new Point(right + (o.right - right) * t, up + (o.up - up) * t, forward + (o.forward - forward) * t);
        }
    }

    public static int tendrils(boolean octopus) { return octopus ? OCTOPUS_TENDRILS : CLOAK_TENDRILS; }

    public static int period(boolean octopus) { return octopus ? OCTOPUS_PERIOD : CLOAK_PERIOD; }

    public static double reach(boolean octopus, boolean ice) {
        return (octopus ? OCTOPUS_REACH : CLOAK_REACH) + (ice ? ICE_REACH_BONUS : 0);
    }

    public static float damage(boolean octopus, boolean ice) {
        return ice ? ICE_DAMAGE : octopus ? OCTOPUS_DAMAGE : CLOAK_DAMAGE;
    }

    /** The cloak grabs (water rope); octopus tendrils and ice spears strike and let go. */
    public static boolean grabs(boolean octopus, boolean ice) { return !octopus && !ice; }

    /** Side of tendril {@code i}: even indices left (-1), odd right (+1). */
    public static int side(int i) { return (i & 1) == 0 ? -1 : 1; }

    /** Pair row of tendril {@code i}: 0 forearms, 1 shoulders, 2 hips. */
    public static int row(int i) { return Math.max(0, i) / 2; }

    /** The two tendrils rooted on the forearms (indices 0 and 1): the rest root on the shoulders and hips. */
    public static boolean onForearm(int i) { return row(i) == 0; }

    /** Tube radius where a tendril leaves its root, blocks. */
    public static final double TUBE_ROOT_RADIUS = 0.17;
    /** Tube radius at the tip (before the rounded cap), blocks. */
    public static final double TUBE_TIP_RADIUS = 0.08;
    /** Radius of the half-loop curl at each liquid tip, blocks. */
    public static final double CURL_RADIUS = 0.25;
    /** A forearm tendril winds this many turns round the forearm before it leaves it. */
    public static final double FOREARM_TURNS = 1.5;
    /** Radius of that wrap round the forearm, blocks (the forearm is about 0.12 thick). */
    public static final double WRAP_RADIUS = 0.12;
    /** The chest: nothing of a tendril may pass through this box (body frame: |right|, up range, forward range). */
    public static final double CHEST_HALF_WIDTH = 0.3;
    public static final double CHEST_BOTTOM = 0.8, CHEST_TOP = 1.6, CHEST_BACK = -0.25, CHEST_FRONT = 0.3;

    /** Elbow and wrist of the forearm of side {@code side} (-1 left, +1 right) in the ready stance, body frame. */
    public static Point elbow(int side) { return new Point(side * 0.46, 1.2, 0.1); }

    public static Point wrist(int side) { return new Point(side * 0.46, 1.1, 0.42); }

    /**
     * Where tendril {@code i} grows from: the wrist end of the forearm it winds round (0 and 1), else the shoulder
     * (row 1) or hip (row 2), always to the side of the body, never across the chest.
     */
    public static Point root(int i) {
        int row = row(i);
        if (row == 0) return wrist(side(i));
        return new Point(side(i) * 0.42, row == 1 ? 1.45 : 0.95, -0.08);
    }

    /**
     * Control point of a shoulder or hip tendril: it leaves sideways and back first, then curves forward above
     * the shoulders (row 1) or below the hips (row 2), so it never sweeps across the front of the torso.
     */
    static Point sideControl(int i, Point root, Point tip) {
        double right = side(i) * Math.max(1.0, Math.abs(root.right * 0.5 + tip.right * 0.55));
        return new Point(right, row(i) == 1 ? 1.9 : 0.4, -0.3);
    }

    /** The drawn body of one tendril: a polyline in the body frame with a tube radius at every point. */
    public record Path(java.util.List<Point> points, double[] radii) {}

    /**
     * The tube path of tendril {@code i} out to {@code tip}: forearm tendrils first wind {@link #FOREARM_TURNS} turns
     * round the forearm (elbow to wrist), every tendril then arches out to the tip, and a liquid tendril ends in a
     * half-loop curl of radius {@link #CURL_RADIUS} and a rounded cap. Radius tapers from {@link #TUBE_ROOT_RADIUS}
     * to {@link #TUBE_TIP_RADIUS}. {@code liquid} false (ice) gives the bare arch, no wrap and no curl.
     */
    public static Path tendrilPath(int i, Point tip, boolean liquid) {
        java.util.List<Point> pts = new java.util.ArrayList<>();
        int side = side(i);
        if (liquid && onForearm(i)) {
            Point e = elbow(side), w = wrist(side);
            double ax = w.right - e.right, ay = w.up - e.up, az = w.forward - e.forward;
            double al = Math.sqrt(ax * ax + ay * ay + az * az);
            ax /= al; ay /= al; az /= al;
            // u = axis x up (horizontal sideways), v = axis x u
            double ux = ay * 0 - az * 1, uy = az * 0 - ax * 0, uz = ax * 1 - ay * 0;
            double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
            ux /= ul; uy /= ul; uz /= ul;
            double vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;
            int n = 14;
            for (int k = 0; k < n; k++) {
                double t = k / (double) (n - 1), a = FOREARM_TURNS * 2 * Math.PI * t + side * 0.6;
                double cs = Math.cos(a) * WRAP_RADIUS, sn = Math.sin(a) * WRAP_RADIUS;
                pts.add(new Point(e.right + ax * al * t + ux * cs + vx * sn, e.up + ay * al * t + uy * cs + vy * sn,
                        e.forward + az * al * t + uz * cs + vz * sn));
            }
        }
        Point root = root(i);
        Point ctrl = onForearm(i) ? control(root, tip) : sideControl(i, root, tip);
        int body = 12;
        for (int k = pts.isEmpty() ? 0 : 1; k < body; k++) {
            double t = k / (double) (body - 1);
            pts.add(root.lerp(ctrl, t).lerp(ctrl.lerp(tip, t), t));
        }
        if (liquid) {
            Point last = pts.get(pts.size() - 1), prev = pts.get(pts.size() - 2);
            double dx = last.right - prev.right, dy = last.up - prev.up, dz = last.forward - prev.forward;
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= dl; dy /= dl; dz /= dl;
            // curl towards the body's inside-and-up, in the plane of the tip direction and the vertical
            double d = dy; // d . up
            double nx = -d * dx, ny = 1 - d * dy, nz = -d * dz;
            double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (nl < 1e-6) { nx = 0; ny = 0; nz = 1; nl = 1; }
            nx /= nl; ny /= nl; nz /= nl;
            int c = 8;
            for (int k = 1; k <= c; k++) {
                double th = Math.PI * k / c;
                double cn = CURL_RADIUS * (1 - Math.cos(th)), cd = CURL_RADIUS * Math.sin(th);
                pts.add(new Point(last.right + nx * cn + dx * cd, last.up + ny * cn + dy * cd, last.forward + nz * cn + dz * cd));
            }
        }
        int n = pts.size();
        double[] radii = new double[n + (liquid ? 1 : 0)];
        for (int k = 0; k < n; k++) {
            double s = k / (double) (n - 1);
            radii[k] = TUBE_ROOT_RADIUS + (TUBE_TIP_RADIUS - TUBE_ROOT_RADIUS) * s;
        }
        if (liquid) { // rounded end: one more point at the same place with a tiny radius
            pts.add(pts.get(n - 1));
            radii[n] = 0.02;
        }
        return new Path(java.util.List.copyOf(pts), radii);
    }

    /**
     * Whether tendril {@code i} may strike {@code aim}: only targets on its own side or straight ahead, so no arm
     * is ever drawn across the chest to a foe on the other side (that foe belongs to the other side's arms).
     */
    public static boolean reaches(int i, Point aim) { return aim.right * side(i) > -0.6; }

    /** True when {@code p} (body frame) is inside the chest box. */
    public static boolean inChest(Point p) {
        return Math.abs(p.right) < CHEST_HALF_WIDTH && p.up > CHEST_BOTTOM && p.up < CHEST_TOP
                && p.forward > CHEST_BACK && p.forward < CHEST_FRONT;
    }

    /**
     * The resting tip of tendril {@code i} at {@code age} ticks: held out wide and low of the head, so the arm
     * reads as a water arm reaching out from the shoulder (the head stays clear); the octopus fans its six
     * tendrils 2.5 to 3.5 blocks out at three heights, each weaving on its own phase and rate so the arms never
     * move in step.
     */
    public static Point idleTip(int i, int age, boolean octopus) {
        int row = row(i);
        double phase = i * 1.7 + age * (0.11 + 0.025 * i);
        if (!octopus) {
            return new Point(side(i) * (1.7 + 0.3 * Math.sin(phase)), 1.45 + 0.3 * Math.sin(phase * 1.3 + 0.5),
                    1.0 + 0.35 * Math.cos(phase));
        }
        double right = side(i) * (3.0 + 0.4 * row + 0.4 * Math.sin(phase));
        double up = 1.8 - 0.5 * row + 0.4 * Math.sin(phase * 1.3 + 0.5);
        double forward = 2.3 - 0.75 * row + 0.45 * Math.cos(phase * 0.9);
        return new Point(right, up, forward);
    }

    /**
     * The control point that bends tendril {@code i} into a gentle arch: a little above the line from root to tip
     * and pushed outward, so the arm swings out of the shoulder like a raised arm and never loops over the head.
     */
    public static Point control(Point root, Point tip) {
        Point mid = root.lerp(tip, 0.5);
        return new Point(mid.right * 1.1, Math.max(root.up, tip.up) + 0.3, mid.forward - 0.1);
    }

    /**
     * Strike progress at {@code t} ticks into a strike: 0 at rest, 1 at full extension. Fast out
     * ({@link #STRIKE_OUT_TICKS}), slower recoil, back to 0 at {@link #STRIKE_TICKS}.
     */
    public static double extension(int t) {
        if (t <= 0 || t >= STRIKE_TICKS) return 0;
        if (t <= STRIKE_OUT_TICKS) {
            double x = t / (double) STRIKE_OUT_TICKS;
            return 1 - (1 - x) * (1 - x); // ease out
        }
        double x = (t - STRIKE_OUT_TICKS) / (double) (STRIKE_TICKS - STRIKE_OUT_TICKS);
        return 1 - x * x * (3 - 2 * x); // smooth recoil
    }

    /** The strike lands on this tick of a strike. */
    public static boolean landsAt(int t) { return t == STRIKE_OUT_TICKS; }

    /** A tendril is ready to strike when it is not mid-strike and its period has passed. */
    public static boolean ready(int ticksSinceStrike, boolean octopus) {
        return ticksSinceStrike >= Math.max(STRIKE_TICKS, period(octopus));
    }

    /** Offsets each tendril's first strike so the six never strike in unison. */
    public static int stagger(int i, boolean octopus) {
        return -(i * (octopus ? 2 : 5));
    }
}
