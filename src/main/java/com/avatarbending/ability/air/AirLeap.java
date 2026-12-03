package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.LeapRules;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.sound.AirCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The air-boosted high leap (show: Aang leaps roof to roof, about three times his height up and
 * several blocks across, body tucked, landing in a wide crouch with a small puff of dust). It is the
 * jump of a Wind Run: while a Wind Run (the primary, not the wall or water run) is running, the jump
 * key launches the leap instead of a hop. {@link LeapRules#LEAP_VY} straight up (about 3.5 blocks
 * against the plain jump's 1.25) and {@link LeapRules#LEAP_FORWARD} along the look (about 7 blocks),
 * for {@link LeapRules#LEAP_CHI} chi and a {@link LeapRules#LEAP_COOLDOWN}-tick wait. The fall is
 * cancelled ({@link LivingFallEvent}), so the landing is soft.
 *
 * <p>Looks: the body tucks for the whole flight (the {@link AirClips#LEAP_POSE} loop, broadcast so every
 * viewer sees it), a small swirl puff under the feet at the take-off and a small dust puff at the landing
 * ({@link AirMobilityVfx#leapTakeoff}, {@link AirMobilityVfx#leapLanding}); the landing clip is the wide
 * crouch with the arms spread, and the run's own pose resumes after it. Sound: the existing
 * {@code air_scooter_start} whirr at the take-off, the soft {@code air_impact_gust} thump at the landing.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirLeap {
    private static final ResourceLocation VFX_ID = new ResourceLocation(AvatarBending.MODID, "wind_run_leap");
    /** CONSTANT: ticks after the landing before the run's own pose is played again (the landing clip is 1 s). */
    static final int RESUME_TICKS = 20;

    private static final class Leap {
        final long start;
        long landedAt = -1;
        Vec3 from = Vec3.ZERO;
        double peak;
        Leap(long start) { this.start = start; }
    }

    private static final Map<UUID, Leap> LEAPS = new HashMap<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private AirLeap() {}

    static void registerPoses(AnimationBinding animations) {
        animations.register(AirClips.LEAP_POSE, AirClips.of(AirClips.LEAP_POSE), 0f);
    }

    // ------------------------------------------------------------------ trigger

    /** The jump key of a runner (Forge fires this on the server when a player's jump starts). */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        BenderState state = com.avatarbending.core.BenderData.of(p).resolve().map(com.avatarbending.core.BenderData::state).orElse(null);
        if (state != null) tryLeap(p, state);
    }

    /** No fall damage from a leap, nor in the few ticks after it lands. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && protectedNow(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) forget(p);
    }

    /**
     * Launches the leap when {@code p} is in a Wind Run and may leap. Server side.
     *
     * @return whether the leap started
     */
    public static boolean tryLeap(ServerPlayer p, BenderState state) {
        if (!state.bends(Element.AIR)) return false;
        var run = AirChannels.find(p, WindRun.RunChannel.class);
        if (run.isEmpty() || run.get().mode() != WindRun.Mode.RUN) return false;
        if (p.isPassenger() || p.isInWater() || p.getAbilities().flying || p.isSpectator()) return false;
        UUID id = p.getUUID();
        long now = p.level().getGameTime();
        boolean free = p.getAbilities().instabuild || state.avatar().inAvatarState();
        long last = LAST.getOrDefault(id, Long.MIN_VALUE / 2);
        if (!LeapRules.mayLeap(state.chi().get(), free, now, last, LEAPS.containsKey(id))) return false;
        if (!free) state.chi().spend(LeapRules.LEAP_CHI);

        Vec3 h = look(p);
        // Not pushed to the client (no hurtMarked): the jumping client applied the same take-off at the tick of the
        // jump (AirLeapClient), and a velocity arriving later would restart the climb from where it already is.
        p.setDeltaMovement(h.x * LeapRules.LEAP_FORWARD, LeapRules.LEAP_VY, h.z * LeapRules.LEAP_FORWARD);
        p.resetFallDistance();
        Leap leap = new Leap(now);
        leap.from = p.position();
        leap.peak = p.getY();
        LEAPS.put(id, leap);
        LAST.put(id, now);
        AnimationSync.broadcastPhase(p, AirClips.LEAP_POSE, AnimationPhase.LOOP);
        ServerVfxEmitter.forEntity(p, p, VFX_ID).play(AirMobilityVfx.leapTakeoff(p.position()));
        AirCues.play(p.level(), p.position(), "air_scooter_start", SoundSource.PLAYERS);
        return true;
    }

    private static Vec3 look(ServerPlayer p) {
        Vec3 l = p.getLookAngle();
        Vec3 h = new Vec3(l.x, 0, l.z);
        return h.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0f, p.getYRot()) : h.normalize();
    }

    // ------------------------------------------------------------------ flight and landing

    /** Every tick for an airbender (AirChannels.tickPlayer): detects the landing. */
    static void tick(ServerPlayer p) {
        Leap l = LEAPS.get(p.getUUID());
        if (l == null) return;
        long now = p.level().getGameTime();
        if (l.landedAt < 0) {
            l.peak = Math.max(l.peak, p.getY());
            boolean down = now - l.start >= LeapRules.MIN_AIR_TICKS && (p.onGround() || p.isInWater());
            if (down || now - l.start > LeapRules.MAX_LEAP_TICKS || !p.isAlive()) land(p, l, now);
        } else if (now - l.landedAt >= RESUME_TICKS) {
            LEAPS.remove(p.getUUID());
            if (AirChannels.find(p, WindRun.RunChannel.class).isPresent()) {
                AnimationSync.broadcastPhase(p, WindRun.ID, AnimationPhase.LOOP); // the run's own stride again
            }
        }
    }

    private static void land(ServerPlayer p, Leap l, long now) {
        l.landedAt = now;
        AvatarBending.LOGGER.debug("Wind Run leap of {}: rose {} blocks, carried {} blocks in {} ticks", p.getName().getString(),
                String.format("%.2f", l.peak - l.from.y), String.format("%.2f", Math.hypot(p.getX() - l.from.x, p.getZ() - l.from.z)), now - l.start);
        p.resetFallDistance();
        AnimationSync.broadcastPhase(p, AirClips.LEAP_POSE, AnimationPhase.RELEASE);
        ServerVfxEmitter.forEntity(p, p, VFX_ID).play(AirMobilityVfx.leapLanding(p.position()));
        AirCues.play(p.level(), p.position(), "air_impact_gust", SoundSource.PLAYERS);
    }

    // ------------------------------------------------------------------ queries and cleanup

    /** True while {@code p} is in a leap (not yet landed). */
    public static boolean leaping(ServerPlayer p) {
        Leap l = LEAPS.get(p.getUUID());
        return l != null && l.landedAt < 0;
    }

    /** True while a leap (or its first landing ticks) cancels {@code p}'s fall damage. */
    public static boolean protectedNow(ServerPlayer p) {
        Leap l = LEAPS.get(p.getUUID());
        return l != null && LeapRules.protects(p.level().getGameTime(), l.start, l.landedAt);
    }

    static void forget(ServerPlayer p) {
        LEAPS.remove(p.getUUID());
        LAST.remove(p.getUUID());
    }
}
