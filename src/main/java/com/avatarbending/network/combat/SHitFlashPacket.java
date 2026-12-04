package com.avatarbending.network.combat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to every player within 32 blocks of a bending hit: a screen-flash CANDIDATE (SPEC 1.4).
 * The client decides with the camera position (not the player's body, which the recorder parks
 * behind the camera) whether it flashes, using the pure rule {@code ImpactFlash.screenFlashFor}.
 */
public record SHitFlashPacket(double x, double y, double z, int rgb, int ticks, boolean heavy, float damage,
                              boolean viewerIsTarget) {

    public static void encode(SHitFlashPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x());
        buf.writeDouble(msg.y());
        buf.writeDouble(msg.z());
        buf.writeInt(msg.rgb() & 0xFFFFFF);
        buf.writeVarInt(msg.ticks());
        buf.writeBoolean(msg.heavy());
        buf.writeFloat(msg.damage());
        buf.writeBoolean(msg.viewerIsTarget());
    }

    public static SHitFlashPacket decode(FriendlyByteBuf buf) {
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        int rgb = buf.readInt() & 0xFFFFFF;
        int ticks = Math.max(1, Math.min(20, buf.readVarInt()));
        boolean heavy = buf.readBoolean();
        float damage = buf.readFloat();
        boolean self = buf.readBoolean();
        return new SHitFlashPacket(x, y, z, rgb, ticks, heavy, damage, self);
    }

    public static void handle(SHitFlashPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.combat.ScreenFlash.onHitCandidate(msg)));
        ctx.get().setPacketHandled(true);
    }
}
