package com.avatarbending.core.water;

/**
 * Fight feel (spec 2.2): the held mass flows from move to move. A whip or a bullet takes the held
 * mass, and after the strike the water coils back onto the bender and is the held mass again, a little
 * smaller (some of it is spilled in the strike). It does not return when it was frozen and set as ice,
 * or when it was spent in a big move (the charged blast). Pure: no Minecraft types.
 */
public final class HeldMassReturnRules {
    /** The share of the taken mass's size that comes back (the rest is spilled on the target). */
    public static final float RETURN_FRACTION = 0.85f;
    /** A returned mass smaller than this is not worth holding: nothing comes back. */
    public static final float MIN_RETURN_SIZE = 0.45f;
    /** The returned mass never exceeds this size (the construct cap). */
    public static final float MAX_RETURN_SIZE = 4f;
    /** Ticks the water takes to coil from the strike point to the hands (spec: 20-40). */
    public static final int COIL_TICKS = 24;
    public static final int MIN_COIL_TICKS = 20;
    public static final int MAX_COIL_TICKS = 40;
    /** The coil's visible body is this share of the whole way, running toward the hands. */
    public static final double COIL_BODY = 0.35;
    /** A bullet that has not hit anything by now is given up on (it flies {@code LIFE_TICKS}): the coil starts from where it was. */
    public static final int MAX_WAIT_TICKS = 40;

    private HeldMassReturnRules() {}

    /**
     * Whether the water comes back as the held mass. Not when it left as ice ({@code frozen}: set
     * as ice, shattered or thrown as a slug), nor when a big move spent it ({@code spent}: the blast,
     * a ring), nor when there is nothing to return.
     */
    public static boolean returns(boolean frozen, boolean spent, float takenSize) {
        return !frozen && !spent && returnSize(takenSize) > 0f;
    }

    /** The size of the returned mass for a taken mass of {@code takenSize}; 0 when it is too small to keep. */
    public static float returnSize(float takenSize) {
        if (!Float.isFinite(takenSize) || takenSize <= 0f) return 0f;
        float s = Math.min(MAX_RETURN_SIZE, takenSize * RETURN_FRACTION);
        return s < MIN_RETURN_SIZE ? 0f : s;
    }

    /** The volume (blocks of source) of the returned mass: the taken volume scaled by the fraction, at least 1, none when nothing returns. */
    public static int returnVolume(int takenVolume, float takenSize) {
        if (returnSize(takenSize) <= 0f) return 0;
        return Math.max(1, Math.min(8, Math.round(Math.max(1, takenVolume) * RETURN_FRACTION)));
    }

    /**
     * Where the head of the coil is on the way from the strike point (0) to the hands (1),
     * {@code ticksAfterStart} into the coil: eases out, so the water slows as it settles into the hands.
     */
    public static double coilHead(double ticksAfterStart, int coilTicks) {
        int n = Math.max(1, coilTicks);
        double x = Math.max(0.0, Math.min(1.0, ticksAfterStart / n));
        return 1.0 - (1.0 - x) * (1.0 - x);
    }

    /** The tail of the coil body: {@link #COIL_BODY} behind the head, closing up on it so the ribbon is gone as the mass forms. */
    public static double coilTail(double ticksAfterStart, int coilTicks) {
        double head = coilHead(ticksAfterStart, coilTicks);
        double x = Math.max(0.0, Math.min(1.0, ticksAfterStart / Math.max(1, coilTicks)));
        return Math.max(0.0, head - COIL_BODY * (1.0 - x));
    }
}
