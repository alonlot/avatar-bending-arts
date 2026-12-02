package com.avatarbending.network.water;

import com.avatarbending.core.water.WornGear;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: entity {@code entityId} visibly wears the gear in {@code mask} ({@link WornGear} bits). */
public record SWornGearPacket(int entityId, int mask) {
    public static void encode(SWornGearPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeByte(WornGear.sanitize(msg.mask()));
    }

    public static SWornGearPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        return new SWornGearPacket(entityId, WornGear.sanitize(buf.readByte()));
    }

    public static void handle(SWornGearPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.water.WornGearClient.set(msg.entityId(), msg.mask())));
        ctx.get().setPacketHandled(true);
    }
}
