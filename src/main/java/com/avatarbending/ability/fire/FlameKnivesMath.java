package com.avatarbending.ability.fire;

/**
 * The pure numbers and geometry behind Flame Knives (Fire spec, ability 4). No Minecraft types, so
 * it is JUnit-testable without a game ({@code FlameKnivesMathTest}); the three ability classes and
 * {@link FlameKnivesVfx} only adapt it to entities, blocks and {@code VfxSpec}s.
 *
 * <ul>
 *   <li>{@link #slashArc}: the knife-hand slash drawn in front of the caster (a short arc, right
 *       side to left side, sweeping across the look vector).</li>
 *   <li>{@link BeamMarch}: the blowtorch beam's bookkeeping. The beam cuts through every thin metal
 *       fixture in its path, one block-clip at a time; the march guarantees that each step makes
 *       real progress and that the whole loop is bounded, so a hit that reports distance 0 (or a
 *       protected, un-meltable block that never goes away) can never spin the server.</li>
 * </ul>
 */
public final class FlameKnivesMath {
    private FlameKnivesMath() {}

    // ---- Primary (L): burning-fist melee. Plan 1D task 8 numbers. ----
    public static final double MELEE_RANGE = 3.5;
    public static final float MELEE_DAMAGE = 5.0f;
    public static final int MELEE_IGNITE_SECONDS = 3;

    // ---- R: blowtorch beam that melts metal. ----
    public static final double BEAM_RANGE = 10.0;
    /** Per-cast block cap (master spec 5.4): at most this many fixtures are cut by one beam. */
    public static final int BEAM_MAX_CUTS = 8;

    // ---- Shift: heat an object by touch. ----
    public static final double TOUCH_RANGE = 2.5;
    /** One block per touch. */
    public static final int TOUCH_MAX_EDITS = 1;

    // ------------------------------------------------------------------
    // Slash arc
    // ------------------------------------------------------------------

    /** Points on the slash arc. */
    public static final int SLASH_POINTS = 7;
    /** Distance of the arc from the caster's eye, in blocks (arm's reach with a knife-hand). */
    public static final double SLASH_REACH = 1.5;
    /** The arc sweeps this many degrees to each side of the look vector. */
    public static final double SLASH_HALF_SWEEP_DEGREES = 50.0;
    /** The slash starts this far above and ends this far below the eye line (a chop, not a flat sweep). */
    public static final double SLASH_DROP = 0.45;

    /**
     * The knife-hand slash as {@link #SLASH_POINTS} world-space points {@code {x, y, z}}, first the
     * start (the caster's RIGHT side, high) then sweeping across the look vector to the LEFT side
     * (low), always {@link #SLASH_REACH} in front of the eye when measured in the horizontal-ish
     * plane spanned by the look vector and the caster's right.
     *
     * <p>Frame: {@code f} = look (normalised), {@code r} = {@code f x up} (the caster's right; for
     * a look within a hair of straight up/down, world +X), {@code u} = {@code r x f}. Point
     * {@code i} of {@code n}, with {@code theta} running from +half-sweep to -half-sweep:
     * {@code eye + reach(f cos theta + r sin theta) + u * drop(0.5 - t)}, {@code t = i/(n-1)}.
     * Returns an empty array for a zero or non-finite look.
     */
    public static double[][] slashArc(double eyeX, double eyeY, double eyeZ,
                                      double lookX, double lookY, double lookZ) {
        double len = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        if (!(len > 1e-9) || !Double.isFinite(len)
                || !Double.isFinite(eyeX) || !Double.isFinite(eyeY) || !Double.isFinite(eyeZ)) {
            return new double[0][];
        }
        double fx = lookX / len, fy = lookY / len, fz = lookZ / len;
        // r = f x up(0,1,0) = (fy*0 - fz*1, fz*0 - fx*0, fx*1 - fy*0) = (-fz, 0, fx)
        double rx = -fz, ry = 0, rz = fx;
        double rl = Math.sqrt(rx * rx + rz * rz);
        if (rl < 1e-6) { rx = 1; ry = 0; rz = 0; rl = 1; }
        rx /= rl; ry /= rl; rz /= rl;
        // u = r x f
        double ux = ry * fz - rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy - ry * fx;

        double[][] out = new double[SLASH_POINTS][3];
        for (int i = 0; i < SLASH_POINTS; i++) {
            double t = i / (double) (SLASH_POINTS - 1);
            double theta = Math.toRadians(SLASH_HALF_SWEEP_DEGREES * (1.0 - 2.0 * t));
            double along = SLASH_REACH * Math.cos(theta);
            double side = SLASH_REACH * Math.sin(theta);
            double up = SLASH_DROP * (0.5 - t);
            out[i][0] = eyeX + fx * along + rx * side + ux * up;
            out[i][1] = eyeY + fy * along + ry * side + uy * up;
            out[i][2] = eyeZ + fz * along + rz * side + uz * up;
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Blowtorch beam march
    // ------------------------------------------------------------------

    /**
     * Distances are measured along the beam from the caster's eye. The caller loops
     * {@code while (march.active())}: clip a block ray from {@link #start()} to {@link #range()};
     * on a miss call {@link #finish()}; on a hit at distance {@code d} either
     * {@link #passThrough(double) passThrough(d)} (the fixture was cut, the beam continues) or
     * {@link #stopAt(double) stopAt(d)} (an uncut block ends the beam).
     */
    public static final class BeamMarch {
        /** A cut always advances the beam at least this far, so a degenerate hit cannot stall it. */
        public static final double MIN_ADVANCE = 0.05;
        /** How far past a cut fixture's near face the next clip starts (inside the now-empty block). */
        public static final double PIERCE_NUDGE = 0.02;

        private final double range;
        private final int maxSegments;
        private double travelled;
        private int segments;
        private double stoppedAt = -1.0;

        /**
         * @param range  beam length in blocks (non-finite or negative gives an inactive march)
         * @param maxCuts the most fixtures one beam may cut; the march allows one more clip than
         *               that (the one that finds the wall or the open air)
         */
        public BeamMarch(double range, int maxCuts) {
            this.range = Double.isFinite(range) ? Math.max(0.0, range) : 0.0;
            this.maxSegments = Math.max(0, maxCuts) + 1;
        }

        /** True while the beam may still be extended with another clip. */
        public boolean active() {
            return stoppedAt < 0.0 && segments < maxSegments && travelled < range - 1e-9;
        }

        /** Distance along the beam where the next clip starts. */
        public double start() { return travelled; }

        public double range() { return range; }

        /** The clip that just ran hit a fixture at {@code hitDistance} that was cut: continue past it. */
        public void passThrough(double hitDistance) {
            segments++;
            double d = Double.isFinite(hitDistance) ? hitDistance : travelled;
            travelled = Math.max(travelled + MIN_ADVANCE, d + PIERCE_NUDGE);
        }

        /** The clip that just ran hit a block the beam does not cut (or could not): it ends there. */
        public void stopAt(double hitDistance) {
            segments++;
            double d = Double.isFinite(hitDistance) ? hitDistance : travelled;
            stoppedAt = Math.min(range, Math.max(travelled, d));
        }

        /** The clip that just ran hit nothing: the beam ran its full range. */
        public void finish() {
            segments++;
            stoppedAt = range;
        }

        /** How many clips have been made (cut, stopped or open). */
        public int segments() { return segments; }

        /** The visible beam length: where it ended, at most {@link #range()}. */
        public double length() {
            double l = stoppedAt >= 0.0 ? stoppedAt : travelled;
            return Math.min(range, Math.max(0.0, l));
        }
    }
}
