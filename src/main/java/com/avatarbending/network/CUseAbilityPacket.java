package com.avatarbending.network;

import com.avatarbending.core.BenderData;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: "I want to fire this ability." Everything is re-checked server side. */
public record CUseAbilityPacket(String abilityId, float charge) {

    public static void encode(CUseAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
        buf.writeFloat(msg.charge());
    }

    public static CUseAbilityPacket decode(FriendlyByteBuf buf) {
        return new CUseAbilityPacket(buf.readUtf(128), buf.readFloat());
    }

    public static void handle(CUseAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            // Validation, chi, cooldown, execute and sync all live in AbilityCaster (R-CAST).
            BenderData.of(player).ifPresent(data ->
                    AbilityCaster.tryCast(player, data.state(), msg.abilityId(), msg.charge()));
        });
        ctx.get().setPacketHandled(true);
    }
}
