package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.combat.timing.CastBuffer;
import com.avatarbending.server.combat.timing.CastGate;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.CastAnimationRules;
import com.avatarbending.server.AbilityCaster;
import com.avatarbending.server.CastFeedback;
import com.avatarbending.sound.LoopingSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: "I want to fire this ability." Everything is re-checked server side.
 *
 * <p>{@code charge} stays on the wire for compatibility but is IGNORED (Plan 1C Task 5,
 * amendment C / ruling P12): the server computes the charge from its own tick clock and the
 * start {@link CBeginChargePacket} stamped, via {@link ChargeClock}.
 */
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
            if (player != null) release(player, msg.abilityId(), msg.charge());
        });
        ctx.get().setPacketHandled(true);
    }

    /** Outcome of one release attempt: whether it fired, and the server-clock charge it used. */
    public record Release(boolean fired, float charge, CastResult result) {
        public Release(boolean fired, float charge) {
            this(fired, charge, CastResult.refused(CastRules.Refusal.UNKNOWN_ABILITY, ""));
        }
    }

    /**
     * The handler's whole server logic, callable from GameTests with a real {@link ServerPlayer}.
     *
     * @param clientCharge what the client claimed; never used for gameplay (see class javadoc)
     */
    public static Release release(ServerPlayer player, String abilityId, float clientCharge) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return new Release(false, 0f);
        BenderState state = data.state();

        // Server-authoritative charge: measured from the begin this server stamped, 0 with no
        // begin or a begin for another ability. The start is consumed by EVERY release attempt,
        // fired or refused, so a second release can never re-use it.
        //
        // The begin stamped the ability the player was holding (the family root, KeyBinds), but the
        // id sent at release may be a MODIFIER/SHIFT variant of it (F5, R-INPUT): the registry
        // measures the charge against the family root so a variant cast keeps the charge it was
        // held for (AbilityRegistry.chargeAt, unit-tested).
        float charge = Abilities.REGISTRY.chargeAt(state.chargeStart(), abilityId, player.server.getTickCount());
        state.clearChargeStart();
        LoopingSounds.stop(player, "charge"); // the hold is over: its sustained sound ends with it

        // Fight-feel cast lock (spec 1.1): only this player input path is gated, never AbilityCaster.cast,
        // so NPCs and tests that call the caster keep their behaviour. A queued press fires later through
        // CastGate's tick handler, with the charge measured here.
        CastBuffer.Result gate = CastGate.onPress(player, abilityId, charge);
        if (gate != CastBuffer.Result.FIRE) {
            return new Release(false, charge, CastResult.refused(CastRules.Refusal.CANNOT_ACT, ""));
        }
        return perform(player, abilityId, charge, clientCharge);
    }

    /**
     * The cast half of a release: the press half (charge measurement, the cast lock) has already happened.
     * Also what {@link CastGate} runs for a queued press on its cancel tick. Records the lock when it fires.
     */
    public static Release perform(ServerPlayer player, String abilityId, float charge, float clientCharge) {
        BenderData data = BenderData.of(player).resolve().orElse(null);
        if (data == null) return new Release(false, 0f);
        BenderState state = data.state();
        String chargeId = Abilities.REGISTRY.chargeId(abilityId);

        int emittedBefore = AnimationSync.vfxEmissions(player);
        // The single server cast path (R-CAST): validation, chi, cooldown, execute, sync. It also
        // clamps the (already server-computed, always finite) charge.
        CastResult result = AbilityCaster.cast(player, state, abilityId, charge);
        boolean fired = result.fired();
        if (fired) CastGate.onFired(player, abilityId);
        // A refused cast the player asked for says why, on the action bar (throttled per player).
        if (!fired) CastFeedback.notifyRefusal(player, state, result);
        boolean emittedVfx = AnimationSync.vfxEmissions(player) != emittedBefore;
        AvatarBending.LOGGER.debug("Release: {} {} fired={} serverCharge={} clientClaimed={} emittedVfx={}",
                player.getName().getString(), abilityId, fired, charge, clientCharge, emittedVfx);

        AnimationPhase phase = CastAnimationRules.phaseAfterRelease(fired, emittedVfx);
        // A charged cast of an ability with its own charged clip (Fire Fists' double-palm thrust)
        // broadcasts CHARGED_RELEASE instead: only the server knows the authoritative charge, and
        // this one packet reaches the caster and every bystander alike.
        // The clip is resolved by the CAST id when that variant has its own binding (its own release
        // clip), else by the family root; the charge stays measured against the root (chargeId).
        String animationId = Abilities.ANIMATIONS.animationIdFor(abilityId, chargeId);
        if (phase == AnimationPhase.RELEASE) phase = Abilities.ANIMATIONS.releasePhase(animationId, charge);
        if (phase != null) AnimationSync.broadcastPhase(player, animationId, phase);
        return new Release(fired, charge, result);
    }
}
