package com.avatarbending.avatar;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: entity {@code entityId} (a player or an NPC bender) plays the big-move clip {@code clipId}
 * (windup, hold, carried or pressed pose); an empty id fades back to neutral.
 */
public record SAvatarMovePosePacket(int entityId, String clipId) {
    public static void encode(SAvatarMovePosePacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeUtf(m.clipId, 128);
    }

    public static SAvatarMovePosePacket decode(FriendlyByteBuf buf) {
        return new SAvatarMovePosePacket(buf.readVarInt(), buf.readUtf(128));
    }

    public static void handle(SAvatarMovePosePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.avatar.AvatarMovePoseClient.play(m.entityId, m.clipId)));
        ctx.get().setPacketHandled(true);
    }
}
