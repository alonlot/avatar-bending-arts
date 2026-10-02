package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.CastWindow;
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
    /** Casters currently inside {@code ServerAbility.execute} (m1); see {@link CastWindow}. */
    private static final CastWindow<ServerPlayer> CAST_WINDOW = new CastWindow<>();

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

    /**
     * Opens {@code player}'s cast window; {@code AbilityCaster.tryCast} calls it just before
     * {@code execute} and {@link #closeCast} in a finally right after. While it is open the
     * player's emitter marks its specs as the cast start ({@code SPlayVfxPacket.castStart}); a
     * spec emitted on any later tick (a channelled pulse, a delayed detonation) is not one.
     */
    public static void openCast(ServerPlayer player) {
        CAST_WINDOW.open(player);
    }

    public static void closeCast(ServerPlayer player) {
        CAST_WINDOW.close(player);
    }

    /** True only while {@code player}'s ability is executing (the cast moment). */
    public static boolean isCastWindowOpen(ServerPlayer player) {
        return CAST_WINDOW.isOpen(player);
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
