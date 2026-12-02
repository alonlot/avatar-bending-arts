package com.avatarbending.avatar;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: player {@code entityId} starts (or ends) the energybending stance. */
public record SEnergyPosePacket(int entityId, boolean on) {
    public static void encode(SEnergyPosePacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.on);
    }

    public static SEnergyPosePacket decode(FriendlyByteBuf buf) {
        return new SEnergyPosePacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(SEnergyPosePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.avatar.EnergyPoseClient.set(m.entityId, m.on)));
        ctx.get().setPacketHandled(true);
    }
}
