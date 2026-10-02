package com.avatarbending.network;

import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/**
 * Server-side {@link VfxEmitter}: the only thing that ever crosses the wire is the
 * {@link VfxSpec} itself, serialised by {@link SPlayVfxPacket}. This class must never import a
 * client-only rendering type - it is constructed and used from {@code ServerAbility.execute},
 * which runs on a dedicated server (see Plan 1B's Amendment 1).
 *
 * <p><b>R-1 review finding:</b> the packet this class sends used to carry only the spec's world-
 * space geometry - no caster, no ability id - so it was anonymous: a receiving client could not
 * follow a moving caster (the geometry is frozen at wherever the caster was 50-100 ms ago), could
 * not tell who cast the effect (blocking Plan 1C, which needs to trigger a remote player's
 * animation clip off this same packet), and nothing about the cast could be addressed after the
 * fact. Fixed by stamping every outgoing packet with the caster's entity id and the ability's id -
 * both populated here, from {@code AbilityContext} (via {@link com.avatarbending.ability.AbilityContext#vfx()}),
 * not by each {@code ServerAbility}, so Plan 1D's dozen new abilities get this for free instead of
 * each one having to remember to plumb it through by hand.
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
public record ServerVfxEmitter(ServerPlayer player, ResourceLocation abilityId) implements VfxEmitter {
    @Override
    public void play(VfxSpec spec) {
        AnimationSync.noteVfxEmitted(player); // Plan 1C (P13): counts casts that emitted an effect
        if (player.connection == null) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SPlayVfxPacket(player.getId(), abilityId, spec));
    }
}
