package com.avatarbending.network.earth;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: a metalbender's grapple cable is out. The client draws a cable from the bender's
 * hand (entity {@code entityId}) to the anchor for {@code ticks} client ticks (it also ends when the bender
 * reaches the anchor). Decode is bounded: finite coordinates, 1..200 ticks. Pinned PLAY_TO_CLIENT in Net.
 */
public record SMetalCablePacket(int entityId, double x, double y, double z, int ticks) {
    public static final int MAX_TICKS = 200;

    public static void encode(SMetalCablePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeDouble(msg.x());
        buf.writeDouble(msg.y());
        buf.writeDouble(msg.z());
        buf.writeVarInt(msg.ticks());
    }

    public static SMetalCablePacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
        int ticks = Math.max(1, Math.min(buf.readVarInt(), MAX_TICKS));
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            x = 0;
            y = 0;
            z = 0;
            ticks = 1;
        }
        return new SMetalCablePacket(id, x, y, z, ticks);
    }

    public static void handle(SMetalCablePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.earth.MetalCableRenderer.accept(
                        msg.entityId(), msg.x(), msg.y(), msg.z(), msg.ticks())));
        ctx.get().setPacketHandled(true);
    }
}
