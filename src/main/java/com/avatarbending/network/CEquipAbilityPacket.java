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
            if (player != null) equip(player, msg.abilityId());
        });
        ctx.get().setPacketHandled(true);
    }

    /** The server logic, callable from GameTests. @return true if the ability was equipped. */
    public static boolean equip(ServerPlayer player, String abilityId) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return false;
        // Equip family roots only: a variant id is never equippable (it is chosen at
        // cast time from the equipped root), whatever the learned set contains.
        if (!Abilities.REGISTRY.isFamilyRoot(abilityId)) return false;
        // Ruling R-UI-1: refused while a charge is held; still sync so the client reconciles.
        if (data.state().chargeStart() != null) {
            BenderCapability.sync(player);
            return false;
        }
        // equip() refuses anything not learned, so the client cannot equip a stolen id
        boolean ok = data.state().equip(abilityId);
        if (ok) BenderCapability.sync(player);
        return ok;
    }
}
