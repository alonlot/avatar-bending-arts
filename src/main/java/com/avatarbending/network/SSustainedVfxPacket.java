package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.SustainedEffects;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Server to client: START, UPDATE or STOP a sustained effect (Plan 1B amendment F, built in Plan
 * 1D task F4). One packet with an op rather than three, so the three share one registration, one
 * bounded decoder and one client entry point.
 *
 * <pre>
 * packet := varint op, varint handleId, [op != STOP:
 *           varint casterId, varint anchorId (-1 = world space), resloc abilityId, VfxSpec]
 * </pre>
 * STOP is id-only (a couple of bytes). START and UPDATE carry the same payload and are BOTH
 * upserts on the client: a viewer that starts tracking the caster mid-effect (and so never saw
 * START) picks the effect up at the next UPDATE, and a duplicate START (the construct emitter
 * may deliver twice to its owner at the tracking-range boundary) is harmless. The op is kept for
 * readability in logs and so the wire format can diverge later without a new packet.
 *
 * <p>Decoding is bounded: unknown ops and anchor ids below -1 are rejected, the spec goes through
 * the one bounded {@link VfxSpecCodec}. Direction is pinned to {@code PLAY_TO_CLIENT} in
 * {@code Net}, and {@link #handle} keeps the same {@code Dist.CLIENT} gate as
 * {@link SPlayVfxPacket}, so a dedicated server never loads the client handler.
 *
 * @param casterId  who produced the effect (the player, or the construct entity itself).
 * @param anchorId  entity whose position the spec is relative to, or
 *                  {@link SustainedEffects#NO_ANCHOR} for world space.
 * @param abilityId which ability produced it; null only for STOP.
 * @param spec      the effect; null only for STOP.
 */
public record SSustainedVfxPacket(Op op, int handleId, int casterId, int anchorId,
                                  ResourceLocation abilityId, VfxSpec spec) {

    public enum Op {
        START(0), UPDATE(1), STOP(2);

        private final int wireId;

        Op(int wireId) { this.wireId = wireId; }

        public int wireId() { return wireId; }

        static Op byWireId(int id) {
            for (Op op : values()) if (op.wireId == id) return op;
            return null;
        }
    }

    public SSustainedVfxPacket {
        Objects.requireNonNull(op, "op");
        if (op != Op.STOP) {
            Objects.requireNonNull(abilityId, "abilityId");
            Objects.requireNonNull(spec, "spec");
        }
    }

    public static SSustainedVfxPacket stop(int handleId) {
        return new SSustainedVfxPacket(Op.STOP, handleId, 0, SustainedEffects.NO_ANCHOR, null, null);
    }

    public static void encode(SSustainedVfxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.op().wireId());
        buf.writeVarInt(msg.handleId());
        if (msg.op() == Op.STOP) return;
        buf.writeVarInt(msg.casterId());
        buf.writeVarInt(msg.anchorId());
        buf.writeResourceLocation(msg.abilityId());
        VfxSpecCodec.write(buf, msg.spec());
    }

    public static SSustainedVfxPacket decode(FriendlyByteBuf buf) {
        Op op = Op.byWireId(buf.readVarInt());
        if (op == null) throw new DecoderException("unknown sustained-vfx op");
        int handleId = buf.readVarInt();
        if (op == Op.STOP) return stop(handleId);
        int casterId = buf.readVarInt();
        int anchorId = buf.readVarInt();
        if (anchorId < SustainedEffects.NO_ANCHOR) throw new DecoderException("invalid anchor id " + anchorId);
        ResourceLocation abilityId = buf.readResourceLocation();
        return new SSustainedVfxPacket(op, handleId, casterId, anchorId, abilityId, VfxSpecCodec.read(buf));
    }

    public static void handle(SSustainedVfxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.vfx.ClientSustainedVfx.handle(msg)));
        ctx.get().setPacketHandled(true);
    }
}
