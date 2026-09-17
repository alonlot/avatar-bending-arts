package com.avatarbending.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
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
        // Direction is pinned in Net.register(), but this is kept as a second, independent
        // guard: even if that ever regresses, the client-only class reference here stays
        // behind a Dist.CLIENT gate so a dedicated server can never load it.
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientSyncHandler.apply(msg.data())));
        ctx.get().setPacketHandled(true);
    }
}
