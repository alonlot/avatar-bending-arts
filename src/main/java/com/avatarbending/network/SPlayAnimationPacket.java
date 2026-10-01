package com.avatarbending.network;

import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client, sent to every client tracking the entity plus the entity's own client
 * ({@link AnimationSync}): "this player now plays this phase of this ability's animation".
 *
 * <p>Carries WINDUP (from {@code CBeginChargePacket}), RECOVER (a refused release) and, only as a
 * fallback, RELEASE for a successful cast that emitted no VfxSpec (ruling P13). A normal cast's
 * RELEASE rides on the {@code SPlayVfxPacket} every viewer already receives.
 *
 * <p>Direction is pinned to {@code PLAY_TO_CLIENT} in {@code Net.register()}; the
 * {@code Dist.CLIENT} gate in {@link #handle} is the second, independent guard, matching
 * {@code SPlayVfxPacket}/{@code SSyncBenderPacket}. The decoder is bounded (ruling P8): the id is
 * read with a 128-character cap and the phase ordinal is range-checked.
 */
public record SPlayAnimationPacket(int entityId, String abilityId, AnimationPhase phase) {

    static final int MAX_ID_LENGTH = 128;
    private static final AnimationPhase[] PHASES = AnimationPhase.values();

    public static void encode(SPlayAnimationPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeUtf(msg.abilityId(), MAX_ID_LENGTH);
        buf.writeVarInt(msg.phase().ordinal());
    }

    public static SPlayAnimationPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        String abilityId = buf.readUtf(MAX_ID_LENGTH);
        int ordinal = buf.readVarInt();
        if (ordinal < 0 || ordinal >= PHASES.length) {
            throw new IllegalArgumentException("Unknown animation phase ordinal " + ordinal);
        }
        return new SPlayAnimationPacket(entityId, abilityId, PHASES[ordinal]);
    }

    public static void handle(SPlayAnimationPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientAnimationHandler.apply(
                                msg.entityId(), msg.abilityId(), msg.phase())));
        ctx.get().setPacketHandled(true);
    }
}
