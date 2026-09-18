package com.avatarbending.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server to client: render a ribbon mesh along these control points (fire whip, water arc, ...).
 * Direction is pinned to PLAY_TO_CLIENT in Net.register() - a modified client sending this to a
 * dedicated server must never reach RibbonRenderer, since that class touches client-only GL
 * types. The Dist.CLIENT gate here is kept as a second, independent guard, matching the pattern
 * SSyncBenderPacket/ClientSyncHandler already established in this project.
 */
public record SSpawnRibbonPacket(List<Vec3> points, int lifeTicks, float r, float g, float b) {

    public static void encode(SSpawnRibbonPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.points().size());
        for (Vec3 p : msg.points()) {
            buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z);
        }
        buf.writeVarInt(msg.lifeTicks());
        buf.writeFloat(msg.r()); buf.writeFloat(msg.g()); buf.writeFloat(msg.b());
    }

    public static SSpawnRibbonPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<Vec3> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        int life = buf.readVarInt();
        float r = buf.readFloat(), g = buf.readFloat(), b = buf.readFloat();
        return new SSpawnRibbonPacket(points, life, r, g, b);
    }

    public static void handle(SSpawnRibbonPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.vfx.RibbonRenderer.spawn(msg)));
        ctx.get().setPacketHandled(true);
    }
}
