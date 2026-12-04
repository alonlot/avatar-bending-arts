package com.avatarbending.network.combat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to one client: a flat full-screen flash (SPEC 1.4). {@code strength} is 0-1 before the player's own setting. */
public record SScreenFlashPacket(int rgb, int ticks, float strength) {

    public static void encode(SScreenFlashPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.rgb() & 0xFFFFFF);
        buf.writeVarInt(msg.ticks());
        buf.writeFloat(msg.strength());
    }

    public static SScreenFlashPacket decode(FriendlyByteBuf buf) {
        int rgb = buf.readInt() & 0xFFFFFF;
        int ticks = Math.max(1, Math.min(20, buf.readVarInt()));
        float strength = Math.max(0f, Math.min(1f, buf.readFloat()));
        return new SScreenFlashPacket(rgb, ticks, strength);
    }

    public static void handle(SScreenFlashPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.combat.ScreenFlash.trigger(
                                msg.rgb(), msg.ticks(), msg.strength())));
        ctx.get().setPacketHandled(true);
    }
}
