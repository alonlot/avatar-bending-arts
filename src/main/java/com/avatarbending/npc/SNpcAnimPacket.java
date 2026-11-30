package com.avatarbending.npc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: NPC {@code entityId} plays animation clip {@code clipId} (empty: back to neutral). */
public record SNpcAnimPacket(int entityId, String clipId) {
    public static void encode(SNpcAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.clipId, 256);
    }

    public static SNpcAnimPacket decode(FriendlyByteBuf buf) {
        return new SNpcAnimPacket(buf.readVarInt(), buf.readUtf(256));
    }

    public static void handle(SNpcAnimPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.anim.NpcAnimDriver.play(msg.entityId, msg.clipId)));
        ctx.get().setPacketHandled(true);
    }
}
