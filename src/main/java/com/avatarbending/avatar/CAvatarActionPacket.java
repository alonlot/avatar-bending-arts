package com.avatarbending.avatar;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Locale;
import java.util.function.Supplier;

/** Client to server: the Avatar State key (0), the energybending key (1) or the big move key (2). Server decides everything. */
public record CAvatarActionPacket(int action) {
    public static void encode(CAvatarActionPacket m, FriendlyByteBuf buf) { buf.writeVarInt(m.action); }

    public static CAvatarActionPacket decode(FriendlyByteBuf buf) { return new CAvatarActionPacket(buf.readVarInt()); }

    public static void handle(CAvatarActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (m.action == 0) {
                var r = AvatarState.tryEnter(player, true);
                if (r != AvatarRules.StateTrigger.OK) player.displayClientMessage(Component.translatable(
                        "message.avatarbending.avatar_state." + r.name().toLowerCase(Locale.ROOT)), true);
            } else if (m.action == 1) {
                Energybending.startOnLookTarget(player, !player.isShiftKeyDown());
            } else if (m.action == 2) {
                AvatarBigMoveControl.startOnLookTarget(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
