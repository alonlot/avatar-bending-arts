package com.avatarbending.network.combat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to every client tracking the hit entity: "this body renders white for {@code ticks}"
 * (SPEC 1.4). {@code heavy} and {@code attackerId} (-1 = none) let the client hold the poses of
 * both bodies when the player turned hit-stop on.
 */
public record SImpactFlashPacket(int entityId, int ticks, boolean heavy, int attackerId) {

    public static void encode(SImpactFlashPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeVarInt(msg.ticks());
        buf.writeBoolean(msg.heavy());
        buf.writeVarInt(msg.attackerId() + 1);
    }

    public static SImpactFlashPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        int ticks = Math.max(0, Math.min(20, buf.readVarInt()));
        boolean heavy = buf.readBoolean();
        int attacker = buf.readVarInt() - 1;
        return new SImpactFlashPacket(id, ticks, heavy, attacker);
    }

    public static void handle(SImpactFlashPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.combat.ClientImpact.onHit(
                                msg.entityId(), msg.ticks(), msg.heavy(), msg.attackerId())));
        ctx.get().setPacketHandled(true);
    }
}
