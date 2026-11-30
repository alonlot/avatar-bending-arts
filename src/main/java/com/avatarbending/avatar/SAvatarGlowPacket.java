package com.avatarbending.avatar;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: entity {@code entityId} is (or is no longer) glowing in the Avatar State. */
public record SAvatarGlowPacket(int entityId, boolean active, boolean tattoos) {
    public static void encode(SAvatarGlowPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.active);
        buf.writeBoolean(m.tattoos);
    }

    public static SAvatarGlowPacket decode(FriendlyByteBuf buf) {
        return new SAvatarGlowPacket(buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(SAvatarGlowPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.avatar.AvatarGlowClient.set(m.entityId, m.active, m.tattoos)));
        ctx.get().setPacketHandled(true);
    }
}
