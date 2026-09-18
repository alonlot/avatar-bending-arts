package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: play this {@link VfxSpec}. This is the whole VfxSpec seam (Plan 1B's
 * Amendment 1) - the wire only ever carries a description of *what* effect to play (a start
 * point, an end point, a charge fraction, whether a target was hit), never particle counts,
 * ribbon segment counts or post-chain uniforms. Those are decided per-viewer, client-side, by
 * {@code ClientVfxHandler} consulting {@code VfxConfig}/{@code VfxQuality} - deliberately never
 * touched here or by the sender, since a dedicated server must never load those client-only
 * rendering classes, and quality is a per-viewer client setting the server has no business
 * deciding for anyone.
 *
 * <p>Direction is pinned to {@code PLAY_TO_CLIENT} in {@code Net.register()} - a modified client
 * sending this to a dedicated server must never reach {@code ClientVfxHandler}, since that class
 * touches client-only particle/ribbon/post-chain types. The {@code Dist.CLIENT} gate in
 * {@link #handle} is kept as a second, independent guard, matching the pattern
 * {@code SSyncBenderPacket}/{@code ClientSyncHandler} and {@code SSpawnRibbonPacket} already
 * established in this project.
 *
 * <p>Encodes with an explicit type tag so future {@link VfxSpec} variants (Plan 1D's water arcs,
 * air bursts, ...) can be added without breaking this packet's wire format for
 * {@link VfxSpec.FlameTrail}.
 */
public record SPlayVfxPacket(VfxSpec spec) {

    private static final int TYPE_FLAME_TRAIL = 0;

    public static void encode(SPlayVfxPacket msg, FriendlyByteBuf buf) {
        if (msg.spec() instanceof VfxSpec.FlameTrail t) {
            buf.writeVarInt(TYPE_FLAME_TRAIL);
            writeVec3(buf, t.start());
            writeVec3(buf, t.end());
            buf.writeFloat(t.charge());
            buf.writeBoolean(t.hitTarget());
            writeVec3(buf, t.impactPoint());
            buf.writeVarInt(t.ribbonLifeTicks());
        } else {
            throw new IllegalArgumentException("Unknown VfxSpec implementation: " + msg.spec());
        }
    }

    public static SPlayVfxPacket decode(FriendlyByteBuf buf) {
        int type = buf.readVarInt();
        return switch (type) {
            case TYPE_FLAME_TRAIL -> new SPlayVfxPacket(new VfxSpec.FlameTrail(
                    readVec3(buf), readVec3(buf), buf.readFloat(), buf.readBoolean(),
                    readVec3(buf), buf.readVarInt()));
            default -> throw new IllegalArgumentException("Unknown VfxSpec type id " + type);
        };
    }

    public static void handle(SPlayVfxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.vfx.ClientVfxHandler.play(msg.spec())));
        ctx.get().setPacketHandled(true);
    }

    private static void writeVec3(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 readVec3(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
}
