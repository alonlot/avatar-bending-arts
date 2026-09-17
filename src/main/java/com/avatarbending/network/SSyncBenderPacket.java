package com.avatarbending.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the authoritative bender state. */
public record SSyncBenderPacket(CompoundTag data) {

    public static void encode(SSyncBenderPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.data());
    }

    public static SSyncBenderPacket decode(FriendlyByteBuf buf) {
        return new SSyncBenderPacket(buf.readNbt());
    }

    public static void handle(SSyncBenderPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientSyncHandler.apply(msg.data()));
        ctx.get().setPacketHandled(true);
    }
}
