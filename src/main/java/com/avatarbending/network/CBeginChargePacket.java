package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules.Refusal;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.core.sound.LoopClock;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.server.CastFeedback;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: "I started charging this ability." Sent on BEND key-down, before the hold
 * length is known. The acting client has already started the windup locally (zero latency,
 * master spec 5.1); this packet lets the server
 * <ol>
 *   <li>stamp the server-side charge start that {@link CUseAbilityPacket} measures the charge
 *       from (amendment C / ruling P12) - the client's own charge value is never trusted; and</li>
 *   <li>broadcast WINDUP to every client tracking the player (and the player's own client, whose
 *       {@code WindupEchoFilter} ignores it).</li>
 * </ol>
 */
public record CBeginChargePacket(String abilityId) {

    static final int MAX_ID_LENGTH = 128;

    public static void encode(CBeginChargePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), MAX_ID_LENGTH);
    }

    public static CBeginChargePacket decode(FriendlyByteBuf buf) {
        return new CBeginChargePacket(buf.readUtf(MAX_ID_LENGTH));
    }

    public static void handle(CBeginChargePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) begin(player, msg.abilityId());
        });
        ctx.get().setPacketHandled(true);
    }

    /** A refused hold says why on the action bar (same wording and throttle as a refused cast); always false. */
    private static boolean refuse(ServerPlayer player, BenderState state, CastResult result) {
        CastFeedback.notifyRefusal(player, state, result);
        return false;
    }

    /**
     * The handler's whole server logic, callable from GameTests with a real {@link ServerPlayer}.
     *
     * <p>Every begin replaces the previous start: a valid one re-stamps it at the current server
     * tick, an invalid one clears it. So an abandoned hold, or a begin for something the player
     * cannot use, can never leave a stale start behind for a later tap to cash in.
     *
     * @return true if the start was stamped and WINDUP broadcast
     */
    public static boolean begin(ServerPlayer player, String abilityId) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return false;
        BenderState state = data.state();
        state.clearChargeStart();
        // Any earlier hold loop ends with the start it belonged to (a replacing or invalid begin never stacks one).
        LoopingSounds.stop(player, "charge");

        // A dead/dying player or a spectator cannot start charging (same rule as the cast itself).
        var maybe = Abilities.REGISTRY.get(abilityId);
        if (!AbilityCaster.canAct(player, maybe.map(a -> a.element()).orElse(null))) return false;
        if (!state.getElement().isBender()) return false;
        if (maybe.isEmpty()) return false;
        Ability ability = maybe.get();
        if (!state.hasLearned(abilityId)) return refuse(player, state, CastResult.refused(Refusal.NOT_LEARNED, ability));
        if (!state.bends(ability.element())) return false; // the Avatar charges any opened element
        // Only the equipped family can be charged (m7), the same rule CastRules applies at the cast.
        if (!state.getEquipped().equals(ability.family())) {
            return refuse(player, state, CastResult.refused(Refusal.NOT_EQUIPPED, ability));
        }

        int now = player.server.getTickCount();
        state.stampChargeStart(abilityId, now);
        AvatarBending.LOGGER.debug("Charge begin: {} {} at server tick {}",
                player.getName().getString(), abilityId, now);
        AnimationSync.broadcastPhase(player, abilityId, AnimationPhase.WINDUP);
        // The low draw of gathering flame: only abilities with a charge cue in FireCueTable make a sound; a loop
        // cue (Fire Fists, Lightning) keeps sounding until the release or cancel stops it.
        LoopingSounds.startBeat(player, "charge", abilityId, Beat.CHARGE, LoopClock.DEFAULT_CAP_TICKS);
        return true;
    }
}
