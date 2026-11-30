package com.avatarbending.core.air;

/**
 * Bending focus (Air spec lines 147-151, 160, 389). Plan 4B multiplies each air ability's range,
 * radius or damage by this. Pure. Numbers are CONSTANT; only the ordering is canon.
 */
public final class StaffFocus {
    public enum Kind { NONE, AIRBENDER_STAFF, MECHANIST_GLIDER, METAL_FANS }
    public enum Stat { RANGE, RADIUS, DAMAGE }

    private StaffFocus() {}

    public static float multiplier(Kind kind, Stat stat) {
        return switch (kind) {
            case NONE -> 1f;
            case AIRBENDER_STAFF -> switch (stat) { case RANGE -> 1.30f; case RADIUS -> 1.25f; case DAMAGE -> 1.20f; };
            case METAL_FANS -> switch (stat) { case RANGE -> 1.15f; case RADIUS -> 1.12f; case DAMAGE -> 1.10f; };
            case MECHANIST_GLIDER -> switch (stat) { case RANGE -> 1.10f; case RADIUS -> 1.08f; case DAMAGE -> 1.05f; };
        };
    }

    /** "The narrow profile focuses currents into blade-like crescents" - staffs only. */
    public static boolean isStaff(Kind kind) {
        return kind == Kind.AIRBENDER_STAFF || kind == Kind.MECHANIST_GLIDER;
    }
}
