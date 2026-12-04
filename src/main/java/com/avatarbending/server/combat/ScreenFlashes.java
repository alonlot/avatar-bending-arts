package com.avatarbending.server.combat;

import com.avatarbending.core.combat.ImpactFlash;
import com.avatarbending.network.Net;
import com.avatarbending.network.combat.SScreenFlashPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Server helper for the full-screen flash (SPEC 1.4). The fire lane calls
 * {@link #whiteNear} for the 2-tick pure white flash of a lightning release.
 */
public final class ScreenFlashes {
    private ScreenFlashes() {}

    /** One flash on one player's screen; a player with no connection (detached test player) gets nothing. */
    public static void send(ServerPlayer player, int rgb, int ticks, float strength) {
        if (player.connection == null) return;
        Net.sendToClient(player, new SScreenFlashPacket(rgb, ticks, strength));
    }

    /** The same flash on every player within {@code radius} blocks of {@code pos}. */
    public static void sendNear(ServerLevel level, Vec3 pos, double radius, int rgb, int ticks, float strength) {
        double r2 = radius * radius;
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(pos) <= r2) send(p, rgb, ticks, strength);
        }
    }

    /** Two ticks of pure white at full strength for everyone within {@code radius} (lightning release). */
    public static void whiteNear(ServerLevel level, Vec3 pos, double radius) {
        sendNear(level, pos, radius, ImpactFlash.WHITE, 2, 1.0f);
    }
}
