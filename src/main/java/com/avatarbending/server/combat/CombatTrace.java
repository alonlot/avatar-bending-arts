package com.avatarbending.server.combat;

import com.avatarbending.AvatarBending;

/**
 * Optional log lines for the fight systems (clash results, reactions, dodges, bending hits), so a recorded duel can be
 * checked from the game log. Off unless the system property {@code avatarbending.combat.trace} is {@code true}
 * (the duel showcase scenes switch it on); the lines are cheap to skip.
 */
public final class CombatTrace {
    private CombatTrace() {}

    public static boolean on() { return Boolean.getBoolean("avatarbending.combat.trace"); }

    public static void enable() { System.setProperty("avatarbending.combat.trace", "true"); }

    public static void log(String format, Object... args) {
        if (on()) AvatarBending.LOGGER.info("[combat] " + format, args);
    }
}
