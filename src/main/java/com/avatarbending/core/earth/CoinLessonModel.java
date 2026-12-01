package com.avatarbending.core.earth;

/**
 * The metalbending coin lesson (earth spec 3): remotely bend coins, never by direct contact.
 * A coin held from at least MIN_DISTANCE for HOLD_TICKS answers; COINS answered coins teach
 * metalbending. Pure; the Minecraft side is world.earth.CoinLesson.
 */
public final class CoinLessonModel {
    public static final int COINS = 3;
    public static final int HOLD_TICKS = 100;
    public static final double MIN_DISTANCE = 2.0;
    public static final double MAX_RANGE = 16.0;
    public static final double MIN_HOLD = 3.0;
    public static final double MAX_HOLD = 8.0;
    public static final double PULL_SPEED = 0.35;

    public enum Outcome { HOLDING, TOUCHED, MASTERED }

    private CoinLessonModel() {}

    public static Outcome tick(int heldTicksBefore, double distance) {
        if (distance < MIN_DISTANCE) return Outcome.TOUCHED;
        return heldTicksBefore + 1 >= HOLD_TICKS ? Outcome.MASTERED : Outcome.HOLDING;
    }

    public static double holdDistance(double lockDistance) {
        return Math.max(MIN_HOLD, Math.min(MAX_HOLD, lockDistance));
    }

    public static boolean complete(int mastered) {
        return mastered >= COINS;
    }
}
