package com.avatarbending.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * The PUBLIC part of a firebender's look (VFX polish): whether the player with {@code entityId}
 * burns blue. Sent to everyone tracking that player (and the player), because the owner-only
 * bender sync never reaches observers - without it another player's charge glow gathered orange
 * even when their fire is blue. Server effects already carry their own ramp; this only feeds the
 * client-side cues an observer draws by itself.
 */
public record SFireLookPacket(int entityId, boolean blueFire) {

    public static void encode(SFireLookPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeBoolean(msg.blueFire());
    }

    public static SFireLookPacket decode(FriendlyByteBuf buf) {
        return new SFireLookPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(SFireLookPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientFireLookHandler.apply(msg.entityId(), msg.blueFire())));
        ctx.get().setPacketHandled(true);
    }
}
