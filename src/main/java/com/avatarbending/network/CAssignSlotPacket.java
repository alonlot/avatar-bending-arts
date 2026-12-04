package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.LoadoutRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: put a family into a bar slot (an empty family clears it). The server validates and syncs. */
public record CAssignSlotPacket(String element, int slot, String familyId) {

    public static void encode(CAssignSlotPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.element(), 16);
        buf.writeVarInt(msg.slot());
        buf.writeUtf(msg.familyId(), 128);
    }

    public static CAssignSlotPacket decode(FriendlyByteBuf buf) {
        return new CAssignSlotPacket(buf.readUtf(16), buf.readVarInt(), buf.readUtf(128));
    }

    public static void handle(CAssignSlotPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) assign(player, msg.element(), msg.slot(), msg.familyId());
        });
        ctx.get().setPacketHandled(true);
    }

    /** The server logic, callable from GameTests. */
    public static LoadoutRules.AssignResult assign(ServerPlayer player, String elementName, int slot, String familyId) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return LoadoutRules.AssignResult.NOT_BENT;
        Element element = Element.byName(elementName);
        String id = familyId == null ? "" : familyId;
        boolean isRoot = id.isEmpty() || Abilities.REGISTRY.isFamilyRoot(id);
        Element idElement = id.isEmpty() ? element
                : Abilities.REGISTRY.get(id).map(a -> a.element()).orElse(Element.NONE);
        var result = LoadoutRules.assign(data.state(), element, slot, id, isRoot, idElement,
                data.state().chargeStart() != null);
        BenderCapability.sync(player);
        return result;
    }
}
