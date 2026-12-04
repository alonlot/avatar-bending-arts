package com.avatarbending.network;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.LoadoutRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: "make this bar slot active". Always answered with a sync carrying ackSeq = seq. */
public record CSelectSlotPacket(int slot, int seq) {

    public static void encode(CSelectSlotPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot());
        buf.writeVarInt(msg.seq());
    }

    public static CSelectSlotPacket decode(FriendlyByteBuf buf) {
        return new CSelectSlotPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(CSelectSlotPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) select(player, msg.slot(), msg.seq());
        });
        ctx.get().setPacketHandled(true);
    }

    /** The server logic, callable from GameTests. */
    public static LoadoutRules.SelectResult select(ServerPlayer player, int slot, int seq) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return LoadoutRules.SelectResult.EMPTY_SLOT;
        var state = data.state();
        var result = LoadoutRules.select(state, slot, state.chargeStart() != null);
        state.loadout().setAckSeq(seq); // accepted or not, so the client can reconcile
        BenderCapability.sync(player);
        return result;
    }
}
