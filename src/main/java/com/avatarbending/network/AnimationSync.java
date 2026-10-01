package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Server-side animation broadcast (Plan 1C Task 5). Never imports {@code dev.kosmx.playerAnim.*}
 * or any client type, so it is safe on a dedicated server.
 *
 * <p>Also owns the per-player VfxSpec emission counter behind ruling P13's fallback: one line in
 * {@link ServerVfxEmitter#play} calls {@link #noteVfxEmitted}, and {@link CUseAbilityPacket}
 * compares the count before and after {@code execute} to learn whether the cast emitted any
 * effect (whose packet then drives the RELEASE clip on every viewer) or needs the fallback
 * RELEASE broadcast. Server thread only. Keyed weakly by the player object, so a player who
 * leaves (or respawns into a new {@code ServerPlayer}) does not leak an entry.
 */
public final class AnimationSync {
    private static final Map<ServerPlayer, int[]> VFX_EMISSIONS = new WeakHashMap<>();

    private AnimationSync() {}

    /**
     * Sends {@code phase} to every client tracking {@code player}, plus the player's own client.
     *
     * <p>Guards {@code player.connection == null} exactly like {@link ServerVfxEmitter}: a
     * GameTest player built outside {@code PlayerList#placeNewPlayer} has no connection, and so
     * can a player mid-disconnect.
     */
    public static void broadcastPhase(ServerPlayer player, String abilityId, AnimationPhase phase) {
        AvatarBending.LOGGER.debug("Animation broadcast: {} {} {}",
                player.getName().getString(), abilityId, phase);
        if (player.connection == null) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SPlayAnimationPacket(player.getId(), abilityId, phase));
    }

    /** Called once per VfxSpec the server emits for {@code player} (ServerVfxEmitter). */
    public static void noteVfxEmitted(ServerPlayer player) {
        VFX_EMISSIONS.computeIfAbsent(player, p -> new int[1])[0]++;
    }

    /** Running count of VfxSpecs emitted for {@code player}; only differences are meaningful. */
    public static int vfxEmissions(ServerPlayer player) {
        int[] count = VFX_EMISSIONS.get(player);
        return count == null ? 0 : count[0];
    }
}
