package com.avatarbending.core.water;

import java.util.Locale;

/**
 * Ice dodging (water spec 6): the mark is chosen by how the run was actually sailed: fastest
 * line (Wise: leadership and decisiveness), most damage absorbed (Brave: courage), fewest
 * collisions (Trusted: steadiness). Pure (ruling B-4 constants).
 */
public final class IceDodgingScoring {
    public enum Mark {
        BRAVE("brave"), WISE("wise"), TRUSTED("trusted");

        private final String id;

        Mark(String id) { this.id = id; }

        public String id() { return id; }

        public static Mark byId(String id) {
            if (id == null) return null;
            for (Mark m : values()) {
                if (m.id.equals(id.toLowerCase(Locale.ROOT))) return m;
            }
            return null;
        }
    }

    /** A vanilla boat cruises at roughly 0.35 blocks per tick on open water. */
    public static final double EXPECTED_BOAT_SPEED = 0.35;
    public static final long MIN_PAR_TICKS = 40;
    public static final float BRAVE_FULL_DAMAGE = 6.0f;
    public static final int TRUSTED_ZERO_AT_COLLISIONS = 5;

    private IceDodgingScoring() {}

    public static long parTicks(double distance) {
        return Math.max(MIN_PAR_TICKS, Math.round(distance / EXPECTED_BOAT_SPEED));
    }

    public static float wiseScore(long ticks, long par) {
        if (par <= 0) return 0f;
        if (ticks <= par) return 1f;
        return clamp01(1f - (float) (ticks - par) / par);
    }

    public static float braveScore(float damageTaken) {
        return clamp01(damageTaken / BRAVE_FULL_DAMAGE);
    }

    public static float trustedScore(int collisions) {
        return clamp01(1f - (float) collisions / TRUSTED_ZERO_AT_COLLISIONS);
    }

    /** Highest score wins; ties go Brave, then Wise, then Trusted; an all-zero score is Trusted, never Wise. */
    public static Mark choose(long ticks, long par, float damageTaken, int collisions) {
        float brave = braveScore(damageTaken);
        float wise = wiseScore(ticks, par);
        float trusted = trustedScore(collisions);
        if (brave >= wise && brave >= trusted && brave > 0f) return Mark.BRAVE;
        // An all-zero run (slow, many bumps, no damage) earns no leadership: Trusted is the fallback.
        if (wise > 0f && wise >= trusted) return Mark.WISE;
        return Mark.TRUSTED;
    }

    /** "" unless the id names a real mark: used on data arriving over the network or from NBT. */
    public static String sanitizeMarkId(String id) {
        Mark mark = Mark.byId(id);
        return mark == null ? "" : mark.id();
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
