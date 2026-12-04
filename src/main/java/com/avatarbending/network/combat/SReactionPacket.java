package com.avatarbending.network.combat;

import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.ReactionPhase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to every client tracking the entity: "this body is now in this phase of this reaction"
 * (fight-feel SPEC 1.3). Sent on every phase change; {@code ticks} is the phase length (for
 * AIRBORNE the cap). A {@code NONE} phase ends the reaction. Pinned PLAY_TO_CLIENT in Net.
 */
public record SReactionPacket(int entityId, HitReaction kind, ReactionPhase phase, int ticks) {

    public static void encode(SReactionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeVarInt(msg.kind().ordinal());
        buf.writeVarInt(msg.phase().ordinal());
        buf.writeVarInt(msg.ticks());
    }

    public static SReactionPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        HitReaction kind = HitReaction.byOrdinal(buf.readVarInt());
        if (kind == null) throw new IllegalArgumentException("Unknown hit reaction");
        ReactionPhase phase = ReactionPhase.byOrdinal(buf.readVarInt());
        int ticks = Math.max(0, Math.min(1200, buf.readVarInt()));
        return new SReactionPacket(id, kind, phase, ticks);
    }

    public static void handle(SReactionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.combat.ClientReactions.apply(
                                msg.entityId(), msg.kind(), msg.phase(), msg.ticks())));
        ctx.get().setPacketHandled(true);
    }
}
