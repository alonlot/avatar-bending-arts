package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Unassisted flight (air spec section 10; ruling R-FLIGHT, R4B-FLIGHT): the highest level of
 * airbending, reached by Guru Laghima and Zaheer by severing the last earthly tether. Never on a
 * scroll: while 4A's zero-attachment predicate holds (no valuable carried or stored, no kill in the
 * window, all thirty-six tiers), the airbender may fly - vanilla's own {@code mayfly}, so the jump key
 * takes off and lands as in creative flight. The instant a valuable is picked up it switches off.
 * DEVIATION in degree (canon: near-unattainable; here: very hard), as R-FLIGHT records.
 *
 * <p>Poses (ruling R4B-POSES): both pose hooks are bound in ANIMATIONS ({@link #registerPoses}); the
 * flight pose (AA-9, Zaheer hovering: legs loosely together, arms out and low, the body upright) is
 * broadcast LOOP on take-off and RECOVER on landing so every viewer sees it, with a quiet sustained
 * wind round the body ({@link AirMobilityVfx#flightAura}). The glide pose is driven client-side by 4A's
 * GlidePoseAnimator from the synced gliding flag (ruling R-MOB-GLIDE): broadcasting it here too would
 * restart the clip on every viewer.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirFlight {
    private static final ResourceLocation FLIGHT_VFX_ID = new ResourceLocation(AvatarBending.MODID, "air_flight");
    /** CONSTANT: how often (ticks) the zero-attachment predicate is re-checked while nothing else asks. */
    static final int EVALUATE_TICKS = 20;
    private static final Set<UUID> FLIGHT_SHOWN = new HashSet<>();
    private static final Map<UUID, VfxHandle> AURA = new HashMap<>();

    private AirFlight() {}

    static void registerPoses(AnimationBinding animations) {
        animations.register(AirClips.GLIDE_POSE, AirClips.of(AirClips.GLIDE_POSE), 0f);
        animations.register(AirClips.FLIGHT_POSE, AirClips.of(AirClips.FLIGHT_POSE), 0f);
    }

    /** Every tick for an airbender (AirChannels.tickPlayer). */
    static void tick(ServerPlayer p) {
        if (p.tickCount % EVALUATE_TICKS == 0) evaluate(p);
        poses(p);
    }

    /** Grants or revokes flight now; tells the player when it changes. @return whether the airbender may fly. */
    public static boolean evaluate(ServerPlayer p) {
        boolean free = AirLinks.canFlyUnassisted(p);
        boolean had = AirMotion.hasFloat(p, FloatGrants.Reason.FLIGHT);
        if (free) AirMotion.grantFloat(p, FloatGrants.Reason.FLIGHT);
        else AirMotion.revokeFloat(p, FloatGrants.Reason.FLIGHT);
        if (free != had && p.connection != null && !p.isCreative() && !p.isSpectator()) {
            p.displayClientMessage(Component.translatable(free ? "message.avatarbending.air.flight_gained"
                    : "message.avatarbending.air.flight_lost"), true);
        }
        return free;
    }

    /** "The instant the player picks up something valuable, it switches off." */
    @SubscribeEvent
    public static void onPickup(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && AirMotion.hasFloat(p, FloatGrants.Reason.FLIGHT)) evaluate(p);
    }

    /** True while the unassisted flight pose should show: granted by R-FLIGHT and actually flying. */
    public static boolean flying(ServerPlayer p) {
        return AirMotion.hasFloat(p, FloatGrants.Reason.FLIGHT) && p.getAbilities().flying;
    }

    /** LOOP on take-off, RECOVER on landing, so every viewer sees it; the aura with it. */
    public static void poses(ServerPlayer p) {
        UUID id = p.getUUID();
        boolean now = flying(p);
        boolean was = FLIGHT_SHOWN.contains(id);
        if (now && !was) {
            FLIGHT_SHOWN.add(id);
            AnimationSync.broadcastPhase(p, AirClips.FLIGHT_POSE, AnimationPhase.LOOP);
            com.avatarbending.ability.VfxEmitter emitter = ServerVfxEmitter.forEntity(p, p, FLIGHT_VFX_ID);
            emitter.play(AirMobilityVfx.flightLaunch(p.position())); // the launch burst
            AURA.put(id, emitter.startAnchored(AirMobilityVfx.flightAura()));
        } else if (!now && was) {
            FLIGHT_SHOWN.remove(id);
            AnimationSync.broadcastPhase(p, AirClips.FLIGHT_POSE, AnimationPhase.RECOVER);
            VfxHandle aura = AURA.remove(id);
            if (aura != null) aura.stop();
        } else if (now && p.tickCount % 100 == 0) {
            VfxHandle aura = AURA.get(id);
            if (aura != null) aura.update(AirMobilityVfx.flightAura()); // renew the lease
        }
    }

    /** The element check failed: ends a showing flight pose and its aura at once (RECOVER for every viewer). */
    static void forget(ServerPlayer p) {
        UUID id = p.getUUID();
        if (FLIGHT_SHOWN.remove(id)) AnimationSync.broadcastPhase(p, AirClips.FLIGHT_POSE, AnimationPhase.RECOVER);
        VfxHandle aura = AURA.remove(id);
        if (aura != null) aura.stop();
    }

    /** Whether {@code pose} is showing for {@code p} (GameTests). Only the flight pose is broadcast here. */
    public static boolean isShowing(ServerPlayer p, String pose) {
        return AirClips.FLIGHT_POSE.equals(pose) && FLIGHT_SHOWN.contains(p.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        FLIGHT_SHOWN.remove(id);
        VfxHandle aura = AURA.remove(id);
        if (aura != null) aura.stop();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        FLIGHT_SHOWN.clear();
        AURA.clear();
    }
}
