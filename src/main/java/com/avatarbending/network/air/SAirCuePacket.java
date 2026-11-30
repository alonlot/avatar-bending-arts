package com.avatarbending.network.air;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: "something is coming from over there" (Hypersensitivity, Air spec line 98).
 * Fixed 9 bytes. Decode is bounded: non-finite floats become 0, yaw is clamped to [-180, 180] and
 * intensity to [0, 1]. Direction is pinned PLAY_TO_CLIENT in Net; the Dist.CLIENT gate in handle
 * is the second guard.
 */
public record SAirCuePacket(float relativeYaw, float intensity, boolean projectile) {

    public static void encode(SAirCuePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.relativeYaw());
        buf.writeFloat(msg.intensity());
        buf.writeBoolean(msg.projectile());
    }

    public static SAirCuePacket decode(FriendlyByteBuf buf) {
        float yaw = buf.readFloat();
        float intensity = buf.readFloat();
        boolean projectile = buf.readBoolean();
        yaw = Float.isFinite(yaw) ? Math.max(-180f, Math.min(180f, yaw)) : 0f;
        intensity = Float.isFinite(intensity) ? Math.max(0f, Math.min(1f, intensity)) : 0f;
        return new SAirCuePacket(yaw, intensity, projectile);
    }

    public static void handle(SAirCuePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.avatarbending.client.air.HypersensitivityHud.push(
                        msg.relativeYaw(), msg.intensity(), msg.projectile())));
        ctx.get().setPacketHandled(true);
    }
}
