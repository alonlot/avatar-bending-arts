package com.avatarbending.network;

import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.SustainedEffects;
import com.avatarbending.primitive.VfxAudience;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The construct emitter (Plan 1D task F4, part 2): VFX for an entity that flies, floats or
 * persists without an {@code AbilityContext} - a {@code BendingConstruct} (the next task's
 * travelling Fire Fists fireball). Built via {@link ServerVfxEmitter#forEntity}. The anchor's
 * entity id is the packets' caster id, and the anchor id of {@link #startAnchored} effects, so
 * the fireball's ember stream and trail ribbon follow the entity client-side.
 *
 * <p><b>Audience:</b> {@code PacketDistributor.TRACKING_ENTITY} (everyone tracking the anchor),
 * plus the owner directly when the owner is not tracking it. Vanilla keeps the tracked set private,
 * so "not tracking" mirrors vanilla's own horizontal range rule ({@link VfxAudience}; same level,
 * {@code Entity#broadcastToPlayer}, the type's server-scaled tracking range capped by the view
 * distance). At the exact boundary the owner may receive a packet twice; sustained ops are
 * idempotent upserts keyed by handle id, so only a one-shot {@link #play} could double there.
 *
 * <p><b>Guards</b> (see {@link ServerVfxEmitter}'s javadoc for why): nothing is sent unless the
 * anchor is in a {@link ServerLevel}; the owner copy is skipped when {@code owner.connection} is
 * null (detached GameTest players, players mid-disconnect). {@code TRACKING_ENTITY} itself only
 * writes to players in the anchor's tracked set, which never contains a detached player, and is a
 * no-op for an entity that was never added to the level.
 */
public final class EntityVfxEmitter implements VfxEmitter {

    private final Entity anchor;
    @Nullable private final ServerPlayer owner;
    private final ResourceLocation abilityId;

    EntityVfxEmitter(Entity anchor, @Nullable ServerPlayer owner, ResourceLocation abilityId) {
        this.anchor = anchor;
        this.owner = owner;
        this.abilityId = abilityId;
    }

    @Override
    public void play(VfxSpec spec) {
        ServerVfxHandle.requirePlayable(spec);
        // Never a cast start (R29): an entity's effects come after the cast, so the caster's
        // animation hook must not see them as one.
        send(SPlayVfxPacket.fromEntity(anchor.getId(), abilityId, spec));
    }

    /** Sustained, world space (e.g. a stationary ring the construct marks out). */
    @Override
    public VfxHandle start(VfxSpec spec) {
        return ServerVfxHandle.start(anchor.getId(), SustainedEffects.NO_ANCHOR, abilityId, spec, this::send);
    }

    /** Sustained, following the anchor entity (e.g. the fireball's ember stream + trail). */
    @Override
    public VfxHandle startAnchored(VfxSpec spec) {
        return ServerVfxHandle.start(anchor.getId(), anchor.getId(), abilityId, spec, this::send);
    }

    private void send(Object msg) {
        if (!(anchor.level() instanceof ServerLevel level)) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> anchor), msg);
        // F-15: TRACKING_ENTITY never includes the entity itself, so a player anchor (forEntity(p, p, id))
        // must be sent its own copy explicitly - exactly once, and the owner branch below skips it.
        if (anchor instanceof ServerPlayer self && self.connection != null) {
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> self), msg);
        }
        if (owner != null && owner != anchor && owner.connection != null && ownerNotTracking(level)) {
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> owner), msg);
        }
    }

    /** True when the owner is in the anchor's level but (by vanilla's own rule) not tracking it.
     *  An owner in another dimension gets nothing: world positions would land in the wrong world. */
    private boolean ownerNotTracking(ServerLevel level) {
        if (owner.level() != level) return false;
        if (!anchor.broadcastToPlayer(owner)) return true;
        int range = level.getServer().getScaledTrackingDistance(anchor.getType().clientTrackingRange() * 16);
        int view = level.getServer().getPlayerList().getViewDistance();
        return !VfxAudience.withinTrackingRange(owner.getX() - anchor.getX(), owner.getZ() - anchor.getZ(), range, view);
    }
}
