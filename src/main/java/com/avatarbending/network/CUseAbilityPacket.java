package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.CastAnimationRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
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
    public record Release(boolean fired, float charge) {}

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
        float charge = ChargeClock.chargeAt(state.chargeStart(), abilityId, player.server.getTickCount());
        state.clearChargeStart();

        int emittedBefore = AnimationSync.vfxEmissions(player);
        boolean fired = tryFire(player, state, abilityId, charge);
        boolean emittedVfx = AnimationSync.vfxEmissions(player) != emittedBefore;
        AvatarBending.LOGGER.debug("Release: {} {} fired={} serverCharge={} clientClaimed={} emittedVfx={}",
                player.getName().getString(), abilityId, fired, charge, clientCharge, emittedVfx);

        AnimationPhase phase = CastAnimationRules.phaseAfterRelease(fired, emittedVfx);
        if (phase != null) AnimationSync.broadcastPhase(player, abilityId, phase);
        return new Release(fired, charge);
    }

    private static boolean tryFire(ServerPlayer player, BenderState state, String abilityId,
                                   float serverCharge) {
        if (!state.getElement().isBender()) return false;
        if (!state.hasLearned(abilityId)) return false;
        if (!state.cooldowns().isReady(abilityId)) return false;

        var maybe = Abilities.REGISTRY.get(abilityId);
        if (maybe.isEmpty()) return false;
        if (!(maybe.get() instanceof ServerAbility ability)) return false;
        if (ability.element() != state.getElement()) return false;
        if (!state.getTier().allows(ability.requiredTier())) return false;

        // Defence in depth: the server-clock charge is always finite and in range, but the
        // guard and clamp stay so no future change to its source can reach damage or cost.
        float rawCharge = Float.isFinite(serverCharge) ? serverCharge : 0f;
        float charge = Math.max(0f, Math.min(1f, rawCharge));
        float cost = ability.chiCost() * (1f + charge);
        if (!state.chi().spend(cost)) return false;

        state.cooldowns().set(ability.id(), ability.cooldownTicks());
        ability.execute(new AbilityContext(player, state, charge,
                new ResourceLocation(ability.id())));
        BenderCapability.sync(player);
        return true;
    }
}
