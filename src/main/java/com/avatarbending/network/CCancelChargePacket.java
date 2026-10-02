package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: "my hold of this ability was abandoned without a release" (Plan 1C Task 6,
 * ruling P19). Sent when a screen opens mid-hold ({@code Minecraft.setScreen} calls
 * {@code KeyMapping.releaseAll()}, which the client must not mistake for a release - see
 * {@code ChargeInput}). The server
 * <ol>
 *   <li>clears the charge start {@link CBeginChargePacket} stamped, so a later tap can never cash
 *       it in as a charged cast; and</li>
 *   <li>broadcasts RECOVER to every client tracking the player (and their own), so a bystander
 *       is not left holding the windup or loop pose forever.</li>
 * </ol>
 * It never casts, spends chi or touches a cooldown. Nothing the client sends decides the charge:
 * the ability id only has to match the start the server already holds, and the RECOVER broadcast
 * names the server's own start, so a stray or hostile cancel is a no-op.
 */
public record CCancelChargePacket(String abilityId) {

    static final int MAX_ID_LENGTH = 128;

    public static void encode(CCancelChargePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), MAX_ID_LENGTH);
    }

    public static CCancelChargePacket decode(FriendlyByteBuf buf) {
        return new CCancelChargePacket(buf.readUtf(MAX_ID_LENGTH));
    }

    public static void handle(CCancelChargePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) cancel(player, msg.abilityId());
        });
        ctx.get().setPacketHandled(true);
    }

    /**
     * The handler's whole server logic, callable from GameTests with a real {@link ServerPlayer}.
     *
     * @return true if a start existed for {@code abilityId}, was cleared and RECOVER was broadcast
     */
    public static boolean cancel(ServerPlayer player, String abilityId) {
        LoopingSounds.stop(player, "charge"); // whatever the start was, the hold is abandoned: end its sound
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return false;
        ChargeClock.Start cancelled = data.state().cancelCharge(abilityId);
        if (cancelled == null) return false;
        AvatarBending.LOGGER.debug("Charge cancelled: {} {}", player.getName().getString(), cancelled.abilityId());
        AnimationSync.broadcastPhase(player, cancelled.abilityId(), AnimationPhase.RECOVER);
        return true;
    }
}
