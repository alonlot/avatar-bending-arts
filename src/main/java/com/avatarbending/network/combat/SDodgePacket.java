package com.avatarbending.network.combat;

import com.avatarbending.core.combat.dodge.DodgeKind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to every client tracking the dodger (and the dodger): "this body dodges now, this way" (SPEC 1.6).
 * Carries the unit direction of the move on the ground plane so the client can aim the dust and the air
 * stroke. Pinned PLAY_TO_CLIENT in Net.
 */
public record SDodgePacket(int entityId, DodgeKind kind, float dirX, float dirZ) {

    public static void encode(SDodgePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeVarInt(msg.kind().ordinal());
        buf.writeFloat(msg.dirX());
        buf.writeFloat(msg.dirZ());
    }

    public static SDodgePacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        DodgeKind kind = DodgeKind.byOrdinal(buf.readVarInt());
        if (kind == null) throw new IllegalArgumentException("Unknown dodge kind");
        return new SDodgePacket(id, kind, buf.readFloat(), buf.readFloat());
    }

    public static void handle(SDodgePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.combat.ClientDodges.apply(
                                msg.entityId(), msg.kind(), msg.dirX(), msg.dirZ())));
        ctx.get().setPacketHandled(true);
    }
}
