package com.avatarbending.network.combat;

import com.avatarbending.config.CombatConfig;
import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.server.combat.Dodges;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: "I double-tapped a dodge" (SPEC 1.6). The server decides everything: whether the
 * sender is a bender, may use that kind, is off cooldown and able to act, and then moves the body.
 * The kind is the only thing the client says; a bad ordinal is dropped.
 */
public record CDodgePacket(DodgeKind kind) {

    public static void encode(CDodgePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.kind().ordinal());
    }

    public static CDodgePacket decode(FriendlyByteBuf buf) {
        DodgeKind kind = DodgeKind.byOrdinal(buf.readVarInt());
        if (kind == null) throw new IllegalArgumentException("Unknown dodge kind");
        return new CDodgePacket(kind);
    }

    public static void handle(CDodgePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) request(player, msg.kind());
        });
        ctx.get().setPacketHandled(true);
    }

    /** The handler's whole server logic, callable from GameTests. */
    public static boolean request(ServerPlayer player, DodgeKind kind) {
        if (!CombatConfig.dodgesEnabled()) return false;
        return Dodges.perform(player, kind);
    }
}
