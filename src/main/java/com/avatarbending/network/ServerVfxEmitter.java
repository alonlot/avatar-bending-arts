package com.avatarbending.network;

import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxSpec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/**
 * Server-side {@link VfxEmitter}: the only thing that ever crosses the wire is the
 * {@link VfxSpec} itself, serialised by {@link SPlayVfxPacket}. This class must never import a
 * client-only rendering type - it is constructed and used from {@code ServerAbility.execute},
 * which runs on a dedicated server (see Plan 1B's Amendment 1).
 *
 * <p>Sent to {@link PacketDistributor#TRACKING_ENTITY_AND_SELF} so every player who can
 * currently see the caster (plus the caster) sees the effect - never broadcast to the whole
 * server, and never decided on the server: {@code VfxConfig}/{@code VfxQuality} are consulted
 * only by the client-side handler, once per viewer, since quality is a per-viewer client
 * setting and the server has no business deciding it for anyone.
 *
 * <p>Guards on {@code player.connection == null} before sending. In real play this is always
 * non-null - a packet can only originate from {@code CUseAbilityPacket.handle}, whose sender is
 * a genuinely connected {@code ServerPlayer} - but {@code FireFistsGameTests} exercises
 * {@code ServerAbility.execute} directly against a detached {@code ServerPlayer} built outside
 * {@code PlayerList#placeNewPlayer} (see that class's javadoc), whose {@code connection} field
 * is never set. Without this guard, Forge's {@code PacketDistributor.TRACKING_ENTITY_AND_SELF}
 * (via {@code ChunkMap#broadcastAndSend}) unconditionally writes to
 * {@code ((ServerPlayer) entity).connection}, which NPEs for that player. This is a legitimate
 * defensive check even outside tests: a player mid-disconnect can reach ability code with a
 * stale connection reference.
 */
public record ServerVfxEmitter(ServerPlayer player) implements VfxEmitter {
    @Override
    public void play(VfxSpec spec) {
        if (player.connection == null) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SPlayVfxPacket(spec));
    }
}
