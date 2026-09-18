package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: play this {@link VfxSpec}, cast by {@code casterId} using {@code abilityId}.
 * This is the whole VfxSpec seam (Plan 1B's Amendment 1) - the wire only ever carries a
 * description of *what* effect to play (a start point, an end point, a charge fraction, whether a
 * target was hit) plus who cast it and with what ability, never particle counts, ribbon segment
 * counts or post-chain uniforms. Those are decided per-viewer, client-side, by
 * {@code ClientVfxHandler} consulting {@code VfxConfig}/{@code VfxQuality} - deliberately never
 * touched here or by the sender, since a dedicated server must never load those client-only
 * rendering classes, and quality is a per-viewer client setting the server has no business
 * deciding for anyone.
 *
 * <p><b>R-1 review finding:</b> this packet used to carry only {@code VfxSpec spec} - no caster,
 * no ability id - making it anonymous: the client could not resolve who cast the effect (blocking
 * Plan 1C, which needs exactly this to trigger a remote player's animation clip) and nothing
 * about the cast could be addressed after the fact. {@code casterId} and {@code abilityId} live
 * here, on the packet, rather than duplicated onto every {@link VfxSpec} record, since Plan 1D
 * adds a dozen more spec variants that all need this same metadata and none of them should have
 * to carry it themselves. {@link ServerVfxEmitter} populates both server-side, from the
 * {@code AbilityContext} that constructed it, so no {@code ServerAbility} has to remember to.
 *
 * <p>Direction is pinned to {@code PLAY_TO_CLIENT} in {@code Net.register()} - a modified client
 * sending this to a dedicated server must never reach {@code ClientVfxHandler}, since that class
 * touches client-only particle/ribbon/post-chain types. The {@code Dist.CLIENT} gate in
 * {@link #handle} is kept as a second, independent guard, matching the pattern
 * {@code SSyncBenderPacket}/{@code ClientSyncHandler} already established in this project.
 *
 * <p>Encodes with an explicit type tag so future {@link VfxSpec} variants (Plan 1D's water arcs,
 * air bursts, ...) can be added without breaking this packet's wire format for
 * {@link VfxSpec.FlameTrail}.
 *
 * @param casterId  the caster's {@code Entity.getId()}, so the client can resolve
 *                  {@code level.getEntity(casterId)} and follow/address the real entity instead
 *                  of a frozen world-space snapshot.
 * @param abilityId which ability produced this effect.
 */
public record SPlayVfxPacket(int casterId, ResourceLocation abilityId, VfxSpec spec) {

    private static final int TYPE_FLAME_TRAIL = 0;

    public static void encode(SPlayVfxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.casterId());
        buf.writeResourceLocation(msg.abilityId());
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
        int casterId = buf.readVarInt();
        ResourceLocation abilityId = buf.readResourceLocation();
        int type = buf.readVarInt();
        VfxSpec spec = switch (type) {
            case TYPE_FLAME_TRAIL -> new VfxSpec.FlameTrail(
                    readVec3(buf), readVec3(buf), buf.readFloat(), buf.readBoolean(),
                    readVec3(buf), buf.readVarInt());
            default -> throw new IllegalArgumentException("Unknown VfxSpec type id " + type);
        };
        return new SPlayVfxPacket(casterId, abilityId, spec);
    }

    public static void handle(SPlayVfxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.vfx.ClientVfxHandler.play(
                                msg.casterId(), msg.abilityId(), msg.spec())));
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
