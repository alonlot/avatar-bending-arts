package com.avatarbending.network;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.SustainedEffects;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Server half of a sustained effect (Plan 1D task F4). Allocates the handle id and turns
 * start/update/stop into {@link SSustainedVfxPacket}s handed to a sink - the sink decides the
 * audience (the player emitter's tracking-and-self, the construct emitter's tracking-entity plus
 * owner) and carries the {@code connection == null} guards. Keeping the sink abstract makes the
 * whole lifecycle unit-testable without a server.
 *
 * <p>Server-thread only, like everything that calls {@code ServerAbility.execute}.
 */
public final class ServerVfxHandle implements VfxHandle {

    /** Unique per server run (per JVM, in fact: integrated-server restarts keep counting). */
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private final int id;
    private final int casterId;
    private final int anchorId;
    private final ResourceLocation abilityId;
    private final Consumer<SSustainedVfxPacket> sink;
    private boolean stopped;

    private ServerVfxHandle(int id, int casterId, int anchorId, ResourceLocation abilityId,
                            Consumer<SSustainedVfxPacket> sink) {
        this.id = id;
        this.casterId = casterId;
        this.anchorId = anchorId;
        this.abilityId = abilityId;
        this.sink = sink;
    }

    /**
     * Allocates an id, sends START and returns the handle.
     *
     * @param anchorId the anchor entity id, or {@link SustainedEffects#NO_ANCHOR} for world space.
     * @throws IllegalArgumentException if a world-space spec contains an anchor-trail ribbon.
     */
    public static ServerVfxHandle start(int casterId, int anchorId, ResourceLocation abilityId, VfxSpec spec,
                                        Consumer<SSustainedVfxPacket> sink) {
        requireAnchorFor(spec, anchorId);
        ServerVfxHandle handle = new ServerVfxHandle(NEXT_ID.incrementAndGet(), casterId, anchorId, abilityId, sink);
        sink.accept(new SSustainedVfxPacket(SSustainedVfxPacket.Op.START, handle.id, casterId, anchorId,
                abilityId, spec));
        return handle;
    }

    /** One-shot specs have no anchor, so an anchor-trail ribbon in one is a bug in the caller:
     *  fail loudly at cast time (dev/GameTests) rather than silently drawing nothing. */
    public static void requirePlayable(VfxSpec spec) {
        if (spec.hasAnchorTrail()) {
            throw new IllegalArgumentException("anchor-trail ribbons need an anchored sustained effect "
                    + "(VfxEmitter.startAnchored), not a one-shot play");
        }
    }

    private static void requireAnchorFor(VfxSpec spec, int anchorId) {
        if (anchorId == SustainedEffects.NO_ANCHOR && spec.hasAnchorTrail()) {
            throw new IllegalArgumentException("anchor-trail ribbons need an anchored sustained effect "
                    + "(VfxEmitter.startAnchored), not a world-space start");
        }
    }

    @Override
    public int id() {
        return id;
    }

    @Override
    public void update(VfxSpec spec) {
        if (stopped) return;
        requireAnchorFor(spec, anchorId);
        sink.accept(new SSustainedVfxPacket(SSustainedVfxPacket.Op.UPDATE, id, casterId, anchorId, abilityId, spec));
    }

    @Override
    public void stop() {
        if (stopped) return;
        stopped = true;
        sink.accept(SSustainedVfxPacket.stop(id));
    }

    @Override
    public boolean isStopped() {
        return stopped;
    }
}
