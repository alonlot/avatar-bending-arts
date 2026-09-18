package com.avatarbending.core.water;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which phase of water each player is currently holding as a construct. Plan D's constructs call
 * {@link #set} when they form or re-phase and {@link #clear} when they end; WaterPassiveHandler
 * reads {@link #holdsLiquid} for the Conductivity passive and clears players on logout/death.
 * Server-thread state in a static map (no Minecraft types, so it is pure and unit tested).
 */
public final class HeldWaterTracker {
    private static final Map<UUID, WaterPhase> HELD = new ConcurrentHashMap<>();

    private HeldWaterTracker() {}

    /** A null phase clears. A null player id is ignored. */
    public static void set(UUID player, WaterPhase phase) {
        if (player == null) return;
        if (phase == null) HELD.remove(player);
        else HELD.put(player, phase);
    }

    public static void clear(UUID player) {
        if (player != null) HELD.remove(player);
    }

    public static boolean holdsLiquid(UUID player) {
        return phaseOf(player) == WaterPhase.LIQUID;
    }

    /** @return the held phase, or null when the player holds no water construct. */
    public static WaterPhase phaseOf(UUID player) {
        return player == null ? null : HELD.get(player);
    }

    public static void clearAll() {
        HELD.clear();
    }
}
