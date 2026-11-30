package com.avatarbending.core.air;

/**
 * Air chi-regen multiplier (Air spec lines 33-48). Pure. Highest floor, lowest ceiling, no
 * negation row. Bonuses add, weakening factors multiply, then the result is clamped. Numbers are
 * CONSTANT (balance).
 */
public final class AirChiConditions {
    /**
     * @param windLevel 0 calm, 1 rain, 2 thunder (DEVIATION: weather stands in for wind); the
     *                  sampler passes 0 when the sky is not open. Out-of-range values are clamped.
     * Altitude only counts with open sky or when not fully enclosed (batch-2 review n6): a sealed
     * room on a peak, or a dimension without sky light such as the Nether, gets no altitude bonus.
     */
    public record Inputs(boolean openSky, double blocksAboveSeaLevel, boolean autumn, int windLevel,
                         boolean enclosed, double blocksBelowSeaLevel) {}

    public static final float FLOOR = 0.5f;
    public static final float CEILING = 1.5f;

    public static final float OPEN_SKY_BONUS = 0.10f;
    public static final float ALTITUDE_BONUS_MAX = 0.20f;
    public static final double ALTITUDE_FULL_AT = 96.0;
    public static final float AUTUMN_BONUS = 0.15f;
    public static final float RAIN_WIND_BONUS = 0.05f;
    public static final float THUNDER_WIND_BONUS = 0.15f;

    public static final float ENCLOSED_FACTOR = 0.75f;
    public static final float DEEP_FACTOR = 0.75f;
    public static final double DEEP_UNDERGROUND_AT = 32.0;

    private AirChiConditions() {}

    public static float multiplier(Inputs in) {
        float bonus = 0f;
        if (in.openSky()) bonus += OPEN_SKY_BONUS;
        double above = notNaN(in.blocksAboveSeaLevel());
        if (above > 0 && (in.openSky() || !in.enclosed())) {
            bonus += ALTITUDE_BONUS_MAX * (float) Math.min(1.0, above / ALTITUDE_FULL_AT);
        }
        if (in.autumn()) bonus += AUTUMN_BONUS;
        int wind = Math.max(0, Math.min(2, in.windLevel()));
        bonus += wind == 2 ? THUNDER_WIND_BONUS : wind == 1 ? RAIN_WIND_BONUS : 0f;

        float factor = 1f;
        if (in.enclosed()) factor *= ENCLOSED_FACTOR;
        if (!in.openSky() && notNaN(in.blocksBelowSeaLevel()) >= DEEP_UNDERGROUND_AT) factor *= DEEP_FACTOR;

        return Math.max(FLOOR, Math.min(CEILING, (1f + bonus) * factor));
    }

    /** NaN counts as sea level; +/-Infinity keep their sign (the bonus saturates, depth is deep). */
    private static double notNaN(double v) {
        return Double.isNaN(v) ? 0.0 : v;
    }
}
