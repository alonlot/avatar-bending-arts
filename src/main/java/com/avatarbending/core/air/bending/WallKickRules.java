package com.avatarbending.core.air.bending;

/**
 * The pure rules of the wall-to-wall kick of the wall run (show: Aang zig-zags up a narrow gap,
 * kicking from one wall to the facing wall, about one body height per kick). A runner clinging to a
 * wall who has climbed {@link #KICK_HEIGHT} since they last took hold kicks off to a second wall that
 * faces them within {@link #MAX_GAP} blocks behind; no Minecraft types.
 */
public final class WallKickRules {
    /** CONSTANT: one body height of climb per kick (blocks). */
    public static final double KICK_HEIGHT = 1.8;
    /** CONSTANT: the facing wall must be at most this far behind the body's edge (blocks). */
    public static final double MAX_GAP = 3.0;
    /** CONSTANT: sideways speed of the kick (blocks/tick) and its small lift. */
    public static final double KICK_SPEED = 0.42;
    public static final double KICK_LIFT = 0.12;
    /** CONSTANT: while clinging to a wall the runner is not facing, it presses into it at this speed (blocks/tick). */
    public static final double CLING_PRESS = 0.2;
    /** CONSTANT: extra ticks a kick may fly beyond the time the gap needs before it is given up. */
    public static final int SLACK_TICKS = 4;

    private WallKickRules() {}

    /** Should the clinging runner kick off now? {@code backGap} is NaN when no wall stands within reach behind. */
    public static boolean shouldKick(boolean clinging, double climbed, double backGap) {
        return clinging && Double.isFinite(climbed) && climbed >= KICK_HEIGHT
                && Double.isFinite(backGap) && backGap >= 0 && backGap <= MAX_GAP;
    }

    /** The most ticks a kick over {@code gap} blocks may fly before it is abandoned. */
    public static int flightTicks(double gap) {
        double g = Double.isFinite(gap) ? Math.max(0, Math.min(MAX_GAP, gap)) : MAX_GAP;
        return (int) Math.ceil(g / KICK_SPEED) + SLACK_TICKS;
    }
}
