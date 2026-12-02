package com.avatarbending.network;

import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.SustainedEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;

import org.jetbrains.annotations.Nullable;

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
 *
 * <p><b>Plan 1D task F4:</b> also the player-side implementation of sustained effects
 * ({@link #start}, {@link #startAnchored}) via {@link ServerVfxHandle} and
 * {@link SSustainedVfxPacket}, and the home of the construct emitter factory {@link #forEntity}.
 * The connection guard now runs on every send, since a handle's update/stop can arrive after the
 * caster disconnected.
 */
public record ServerVfxEmitter(ServerPlayer player, ResourceLocation abilityId) implements VfxEmitter {

    /**
     * The construct emitter (Plan 1D task F4, part 2): effects for a {@code BendingConstruct} or
     * any other entity that has no {@code AbilityContext}. Sent to every player tracking
     * {@code anchor}, plus {@code owner} when the owner is not tracking it; the anchor's entity id
     * is the packets' caster and (for {@code startAnchored}) anchor id.
     *
     * @param owner the casting player, or null for an ownerless entity.
     */
    public static VfxEmitter forEntity(Entity anchor, @Nullable ServerPlayer owner, ResourceLocation abilityId) {
        return new EntityVfxEmitter(anchor, owner, abilityId);
    }

    /** {@link #forEntity(Entity, ServerPlayer, ResourceLocation)} without an owner. */
    public static VfxEmitter forEntity(Entity anchor, ResourceLocation abilityId) {
        return new EntityVfxEmitter(anchor, null, abilityId);
    }

    @Override
    public void play(VfxSpec spec) {
        ServerVfxHandle.requirePlayable(spec); // a rejected spec was not emitted, so it is not counted
        AnimationSync.noteVfxEmitted(player); // Plan 1C (P13): counts casts that emitted an effect
        // castStart only inside the cast itself (m1): a later play from a channelled ability that
        // kept its context must not restart the release clip.
        send(SPlayVfxPacket.fromPlayer(player.getId(), abilityId, spec, AnimationSync.isCastWindowOpen(player)));
    }

    /** A follow-up beat of a cast's effect: same packet, but not counted as a cast-time emission. */
    @Override
    public void playFollowUp(VfxSpec spec) {
        ServerVfxHandle.requirePlayable(spec);
        send(SPlayVfxPacket.fromPlayer(player.getId(), abilityId, spec, false));
    }

    /** Sustained, world space (Plan 1D task F4). */
    @Override
    public VfxHandle start(VfxSpec spec) {
        return ServerVfxHandle.start(player.getId(), SustainedEffects.NO_ANCHOR, abilityId, spec, this::send);
    }

    /** Sustained, relative to the casting player's position (e.g. Fire Breathing's held cone). */
    @Override
    public VfxHandle startAnchored(VfxSpec spec) {
        return ServerVfxHandle.start(player.getId(), player.getId(), abilityId, spec, this::send);
    }

    /** Checked at every send, not once: a sustained effect can outlive the caster's connection. */
    private void send(Object msg) {
        if (player.connection == null) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
    }
}
