package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthChiConditions;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.EarthRules;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the earth cast gate knows at the moment an earth ability executes: the neutral-jing
 * release multiplier it consumed, and the ground the bender stood on. Set by the gate's commit
 * step (after the chi spend, immediately before {@code execute}) and cleared when the ability's
 * {@code execute} returns (server thread only). Outside a cast every accessor falls back to a
 * neutral value, so abilities and constructs can always call it.
 */
public final class EarthCastContext {

    public record Cast(float release, EarthGround ground) {}

    private static final Map<UUID, Cast> CURRENT = new HashMap<>();

    private EarthCastContext() {}

    public static void begin(ServerPlayer player, Cast cast) {
        CURRENT.put(player.getUUID(), cast);
    }

    public static void end(ServerPlayer player) {
        CURRENT.remove(player.getUUID());
    }

    /** The neutral-jing release multiplier for the cast in progress, clamped to [1, 3]; 1 outside a cast. */
    public static float release(ServerPlayer player) {
        Cast c = CURRENT.get(player.getUUID());
        return c == null ? 1f : EarthRules.clampRelease(c.release());
    }

    public static EarthGround ground(ServerPlayer player) {
        Cast c = CURRENT.get(player.getUUID());
        return c != null ? c.ground() : EarthGroundSampler.sample(player);
    }

    /** Earth spec passive "Ground contact": full range only on bendable ground. */
    public static double range(ServerPlayer player, double base) {
        return base * EarthChiConditions.rangeMultiplier(ground(player));
    }
}
