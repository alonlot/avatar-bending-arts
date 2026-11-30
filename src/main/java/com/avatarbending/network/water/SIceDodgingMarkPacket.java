package com.avatarbending.network.water;

import com.avatarbending.core.water.IceDodgingScoring;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: entity {@code entityId} wears ice-dodging mark {@code mark} ("" = none). */
public record SIceDodgingMarkPacket(int entityId, String mark) {
    public static final int MAX_MARK_LENGTH = 16;

    public static void encode(SIceDodgingMarkPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeUtf(msg.mark(), MAX_MARK_LENGTH);
    }

    public static SIceDodgingMarkPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        String mark = IceDodgingScoring.sanitizeMarkId(buf.readUtf(MAX_MARK_LENGTH));
        return new SIceDodgingMarkPacket(entityId, mark);
    }

    public static void handle(SIceDodgingMarkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.water.IceDodgingMarkClient.set(msg.entityId(), msg.mark())));
        ctx.get().setPacketHandled(true);
    }
}
