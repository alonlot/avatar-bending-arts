package com.avatarbending.core.air;

/** Air cushion (Air spec line 100): "nearby falling entities are caught if chi allows". Pure. CONSTANT. */
public final class AirCushion {
    public static final double CATCH_RADIUS = 6.0;
    public static final float CATCH_CHI_COST = 3f;
    /** Vanilla fall damage starts after 3 blocks. */
    public static final float CATCH_MIN_FALL = 3f;

    private AirCushion() {}

    public static boolean worthCatching(float fallDistance) {
        return fallDistance >= CATCH_MIN_FALL;
    }
}
