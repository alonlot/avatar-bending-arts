package com.avatarbending.network;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.LoadoutRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: the Avatar chooses which element's bar shows. The server validates and syncs. */
public record CSetBarElementPacket(String element) {

    public static void encode(CSetBarElementPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.element(), 16);
    }

    public static CSetBarElementPacket decode(FriendlyByteBuf buf) {
        return new CSetBarElementPacket(buf.readUtf(16));
    }

    public static void handle(CSetBarElementPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) setBar(player, msg.element());
        });
        ctx.get().setPacketHandled(true);
    }

    /** The server logic, callable from GameTests. */
    public static boolean setBar(ServerPlayer player, String elementName) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return false;
        boolean ok = LoadoutRules.setBarElement(data.state(), Element.byName(elementName));
        BenderCapability.sync(player);
        return ok;
    }
}
