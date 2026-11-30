package com.avatarbending.network.earth;

import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.EarthStatus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client (Plan 3B Task 13): a player's active earth statuses ({@link EarthStatus#bit()}
 * mask) and how earth is holding them ({@link EarthGrip}), sent to the player and everyone
 * tracking them whenever either changes. The client uses it for the rock-shoes / magnetization
 * hanging poses. Decode is bounded: the mask is clamped to declared statuses and an unknown grip
 * reads as NONE. Pinned PLAY_TO_CLIENT in Net; the Dist.CLIENT gate in handle is the second guard.
 */
public record SEarthStatusPacket(int entityId, int mask, EarthGrip grip) {

    public static void encode(SEarthStatusPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeVarInt(EarthStatus.clampMask(msg.mask()));
        buf.writeByte(msg.grip().ordinal());
    }

    public static SEarthStatusPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int mask = EarthStatus.clampMask(buf.readVarInt());
        EarthGrip grip = EarthGrip.of(buf.readByte());
        return new SEarthStatusPacket(entityId, mask, grip);
    }

    public static void handle(SEarthStatusPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.earth.ClientEarthStatuses.accept(
                        msg.entityId(), msg.mask(), msg.grip())));
        ctx.get().setPacketHandled(true);
    }
}
