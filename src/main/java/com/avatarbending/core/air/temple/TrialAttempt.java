package com.avatarbending.core.air.temple;

/**
 * One player's attempt at one tier. Every event method is idempotent once the attempt has an
 * outcome, and events of the wrong kind are ignored, so the Minecraft shell can forward
 * everything without pre-filtering. Pure.
 */
public final class TrialAttempt {
    public enum Outcome {
        RUNNING, PASSED, FAILED_CONTACT, FAILED_TIMEOUT, FAILED_ORDER, FAILED_STRAYED,
        FAILED_MOVED, FAILED_IGNITED, ABANDONED;

        public boolean terminal() { return this != RUNNING; }
    }

    /** Bagua Circle band, in blocks from the centre stone (the walked ring is 3..5). */
    public static final double BAGUA_INNER = 2.0;
    public static final double BAGUA_OUTER = 6.0;
    private static final double TWO_PI = Math.PI * 2.0;
    /** Laps are counted with this tolerance (fraction of a lap) so float rounding never eats one. */
    static final double LAP_EPSILON = 1e-6;

    private final TrialKind kind;
    private final int level;
    private final TrialParams params;
    private final long startTick;
    private int progress;
    private long checkpointMask;
    private double baguaAccum;
    private double lastAngle = Double.NaN;
    private Outcome outcome = Outcome.RUNNING;

    public TrialAttempt(TrialKind kind, int level, long startTick) {
        this.kind = kind;
        this.level = level;
        this.params = TrialParams.of(kind, level);
        this.startTick = startTick;
    }

    public Outcome tick(long now) {
        if (!isRunning()) return outcome;
        long elapsed = now - startTick;
        if (kind == TrialKind.MEDITATION && elapsed >= params.required()) return end(Outcome.PASSED);
        if (elapsed > params.limitTicks()) return end(Outcome.FAILED_TIMEOUT);
        return outcome;
    }

    /** A panel, sand bag or the pole-field floor touched the player: the attempt is over. */
    public Outcome contact() {
        return isRunning() ? end(Outcome.FAILED_CONTACT) : outcome;
    }

    public Outcome checkpoint(int index) {
        if (!isRunning() || index < 0 || index >= 64) return outcome;
        if (kind != TrialKind.POLE_FIELD && kind != TrialKind.WIND_HALLWAY_GLIDE
                && kind != TrialKind.RACETRACK) return outcome;
        if (kind.ordered()) {
            if (index == progress - 1) return outcome;           // still inside the last ring
            if (index != progress) return end(Outcome.FAILED_ORDER);
            progress++;
        } else {
            long bit = 1L << index;
            if ((checkpointMask & bit) != 0) return outcome;     // same cap again
            checkpointMask |= bit;
            progress++;
        }
        if (!kind.finishOnMat() && progress >= params.required()) return end(Outcome.PASSED);
        return outcome;
    }

    public Outcome finish(long now) {
        if (!isRunning() || !kind.finishOnMat()) return outcome;
        if (now - startTick > params.limitTicks()) return end(Outcome.FAILED_TIMEOUT);
        if (progress < params.required()) return outcome;        // mat reached by a shortcut
        return end(Outcome.PASSED);
    }

    /** An airball goal, or a straw fire put out. */
    public Outcome point() {
        if (!isRunning() || (kind != TrialKind.AIRBALL && kind != TrialKind.STRAW_BUNDLE)) return outcome;
        progress++;
        return progress >= params.required() ? end(Outcome.PASSED) : outcome;
    }

    /** A straight gust pushed the fire into the straw (spec 4: "fail"). */
    public Outcome ignited() {
        return isRunning() && kind == TrialKind.STRAW_BUNDLE ? end(Outcome.FAILED_IGNITED) : outcome;
    }

    public Outcome moved() {
        return isRunning() && kind == TrialKind.MEDITATION ? end(Outcome.FAILED_MOVED) : outcome;
    }

    /** Polar position around the Bagua centre stone; laps are net angle / 2pi. */
    public Outcome circle(double radius, double angle) {
        if (!isRunning() || kind != TrialKind.BAGUA_CIRCLE) return outcome;
        if (!(radius >= BAGUA_INNER && radius <= BAGUA_OUTER)) return end(Outcome.FAILED_STRAYED);
        if (!Double.isNaN(lastAngle)) {
            double d = angle - lastAngle;
            while (d > Math.PI) d -= TWO_PI;
            while (d < -Math.PI) d += TWO_PI;
            baguaAccum += d;
        }
        lastAngle = angle;
        // A lap walked exactly is a lap: summed angle steps land a hair under k * 2pi in floating point.
        progress = (int) Math.floor(Math.abs(baguaAccum) / TWO_PI + LAP_EPSILON);
        return progress >= params.required() ? end(Outcome.PASSED) : outcome;
    }

    public Outcome abandon() { return isRunning() ? end(Outcome.ABANDONED) : outcome; }

    public TrialKind kind() { return kind; }
    public int level() { return level; }
    public TrialParams params() { return params; }
    public long startTick() { return startTick; }
    public int progress() { return progress; }
    public Outcome outcome() { return outcome; }
    public boolean isRunning() { return outcome == Outcome.RUNNING; }

    private Outcome end(Outcome o) {
        outcome = o;
        return o;
    }
}
