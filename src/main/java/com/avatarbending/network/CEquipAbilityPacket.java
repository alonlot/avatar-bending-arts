package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: "equip this ability." Server re-validates that it was actually learned. */
public record CEquipAbilityPacket(String abilityId) {

    public static void encode(CEquipAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
    }

    public static CEquipAbilityPacket decode(FriendlyByteBuf buf) {
        return new CEquipAbilityPacket(buf.readUtf(128));
    }

    public static void handle(CEquipAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            BenderData.of(player).ifPresent(data -> {
                // Equip family roots only: a variant id is never equippable (it is chosen at
                // cast time from the equipped root), whatever the learned set contains.
                if (!Abilities.REGISTRY.isFamilyRoot(msg.abilityId())) return;
                // equip() refuses anything not learned, so the client cannot equip a stolen id
                if (data.state().equip(msg.abilityId())) BenderCapability.sync(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
