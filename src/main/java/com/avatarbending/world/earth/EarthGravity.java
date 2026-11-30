package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthGrip;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks which players earth has taken gravity away from (clinging, hanging, climbing; later
 * tunneling), and how ({@link EarthGrip}), so gravity is only ever given back to players earth took
 * it from. Ruling (Plan 3B Task 13): movement is applied server-side by the player's synced
 * no-gravity flag plus a velocity sent with {@code hurtMarked}; a grip change is synced through
 * {@link EarthStatuses#sync} so every viewer shows the hanging pose.
 */
public final class EarthGravity {
    private static final Map<UUID, EarthGrip> HELD = new HashMap<>();

    private EarthGravity() {}

    /** Holds {@code player} up (no gravity, no fall damage) with {@code grip}. */
    public static void hold(ServerPlayer player, EarthGrip grip) {
        EarthGrip before = HELD.put(player.getUUID(), grip);
        player.setNoGravity(true);
        player.resetFallDistance();
        if (before != grip) EarthStatuses.sync(player);
    }

    /** Gives gravity back if earth took it. */
    public static void release(ServerPlayer player) {
        if (HELD.remove(player.getUUID()) != null) {
            player.setNoGravity(false);
            player.resetFallDistance();
            EarthStatuses.sync(player);
        }
    }

    public static boolean holding(ServerPlayer player) {
        return HELD.containsKey(player.getUUID());
    }

    public static EarthGrip grip(ServerPlayer player) {
        return HELD.getOrDefault(player.getUUID(), EarthGrip.NONE);
    }

    static void reset() {
        HELD.clear();
    }
}
