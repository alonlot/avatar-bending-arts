package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.network.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;

/**
 * The Avatar State (spec 3.2): triggers, the 20 s of amplified bending, the exit cost and the
 * death rule. The cast-path half (no chi spent, cooldowns at a quarter) lives in
 * {@code AbilityCaster}; this class owns everything else.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AvatarState {
    /** Config default (spec 3.2): dying in the Avatar State ends the cycle for that player. */
    public static boolean deathEndsCycle = true;

    private AvatarState() {}

    public static AvatarRules.StateTrigger tryEnter(ServerPlayer player, boolean voluntary) {
        BenderState s = BenderData.of(player).map(BenderData::state).orElse(null);
        if (s == null) return AvatarRules.StateTrigger.NOT_UNLOCKED;
        AvatarRules.StateTrigger t = AvatarRules.canEnterState(s, player.level().getGameTime(), voluntary);
        if (t != AvatarRules.StateTrigger.OK) return t;
        s.avatar().setStateTicks(AvatarRules.AVATAR_STATE_TICKS);
        s.chi().setAbsolute(s.chi().getMax());
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 0.6f);
        var shout = com.avatarbending.npc.NpcBarks.avatarStateShout();
        if (shout != null) player.level().playSound(null, player.blockPosition(), shout, SoundSource.PLAYERS, 1.4f, 0.85f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6f, 0.5f);
        broadcast(player, s);
        AvatarStateVfx.awaken(player);
        if (player.connection != null) BenderCapability.sync(player);
        return t;
    }

    /** Clears any Avatar State without the exhaustion (recorder scenes: no state or VFX leaks in from an earlier take). */
    public static void clearForShowcase(ServerPlayer player, BenderState s) {
        AvatarStateVfx.stop(player);
        AvatarBigMoveControl.clearFor(player);
        LAST_POS.remove(player.getUUID());
        endFlight(player);
        s.avatar().setStateTicks(0);
        s.avatar().setStateReadyAt(0);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        broadcast(player, s);
        if (player.connection != null) BenderCapability.sync(player);
    }

    private static void exit(ServerPlayer player, BenderState s) {
        AvatarBigMoveControl.cancel(player);
        LAST_POS.remove(player.getUUID());
        endFlight(player);
        AvatarStateVfx.stop(player);
        s.avatar().setStateTicks(0);
        s.avatar().setStateReadyAt(player.level().getGameTime() + AvatarRules.DAY);
        s.chi().setAbsolute(0);
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 0));
        player.displayClientMessage(Component.translatable("message.avatarbending.avatar_state.exhausted"), true);
        broadcast(player, s);
        if (player.connection != null) BenderCapability.sync(player);
    }

    /** Tells every watcher (and the Avatar) whether to draw the glow, and whether with tattoos. */
    public static void broadcast(ServerPlayer player, BenderState s) {
        if (player.connection == null) return;
        boolean tattoos = s.getElement() == Element.AIR || s.avatar().extraElements().containsKey(Element.AIR);
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SAvatarGlowPacket(player.getId(), s.avatar().inAvatarState(), tattoos));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        tickPlayer(player);
    }

    /** One server tick of the Avatar State for {@code player} (public for GameTests: detached players never tick). */
    public static void tickPlayer(ServerPlayer player) {
        BenderData.of(player).ifPresent(d -> {
            BenderState s = d.state();
            if (!s.avatar().inAvatarState()) return;
            int left = s.avatar().stateTicks() - 1;
            s.avatar().setStateTicks(left);
            if (left <= 0) {
                exit(player, s);
                return;
            }
            s.chi().setAbsolute(s.chi().getMax());
            fly(player, s);
            hover(player, s);
            AvatarStateVfx.orbit(player, s, left);
            if (left % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, false, false));
            }
        });
    }

    // ------------------------------------------------------------------ flight in the bubble

    private static final java.util.Map<java.util.UUID, Float> SAVED_FLY_SPEED = new HashMap<>();
    private static final java.util.Map<java.util.UUID, net.minecraft.world.phys.Vec3> LAST_FLY_POS = new HashMap<>();
    private static final java.util.Map<java.util.UUID, Double> LAST_FLY_SPEED = new HashMap<>();
    private static final java.util.Map<java.util.UUID, Long> LAST_IMPACT = new HashMap<>();
    private static final java.util.Map<java.util.UUID, net.minecraft.world.phys.Vec3> LAST_FLY_DIR = new HashMap<>();

    /** Whether the state's flight grant is on for {@code player} (GameTests). */
    public static boolean flightGranted(ServerPlayer player) {
        return AirMotion.hasFloat(player, FloatGrants.Reason.AVATAR_STATE);
    }

    /**
     * Flight in the wind sphere: an Avatar in the state who bends air gets vanilla flight (mayfly) at
     * {@link AvatarRules#FLY_SPEED}; the earlier flying speed comes back exactly on exit. Creative and
     * spectator players already fly and are never touched. Also shows the trail length and the impact dome.
     */
    private static void fly(ServerPlayer player, BenderState s) {
        boolean air = s.bends(Element.AIR);
        if (!AvatarRules.shouldFly(true, air)) {
            endFlight(player);
            return;
        }
        if (player.isCreative() || player.isSpectator()) return;
        var id = player.getUUID();
        if (!flightGranted(player)) {
            SAVED_FLY_SPEED.put(id, player.getAbilities().getFlyingSpeed());
            AirMotion.grantFloat(player, FloatGrants.Reason.AVATAR_STATE);
        }
        if (player.getAbilities().getFlyingSpeed() != AvatarRules.FLY_SPEED) {
            player.getAbilities().setFlyingSpeed(AvatarRules.FLY_SPEED);
            player.onUpdateAbilities();
        }
        var pos = player.position();
        var last = LAST_FLY_POS.put(id, pos);
        double speed = last == null ? 0 : pos.distanceTo(last);
        Double prev = LAST_FLY_SPEED.put(id, speed);
        if (last != null && speed > 0.2) LAST_FLY_DIR.put(id, pos.subtract(last).normalize());
        AvatarStateVfx.trail(player, speed);
        long now = player.level().getGameTime();
        if (last != null && prev != null && AvatarRules.isImpact(prev, speed)
                && now - LAST_IMPACT.getOrDefault(id, -1000L) >= AvatarRules.IMPACT_COOLDOWN) {
            LAST_IMPACT.put(id, now);
            var dir = LAST_FLY_DIR.getOrDefault(id, net.minecraft.world.phys.Vec3.ZERO);
            var normal = player.onGround() ? new net.minecraft.world.phys.Vec3(0, 1, 0)
                    : new net.minecraft.world.phys.Vec3(-dir.x, -dir.y * 0.5, -dir.z);
            if (normal.lengthSqr() < 1e-6) normal = new net.minecraft.world.phys.Vec3(0, 1, 0);
            com.avatarbending.AvatarBending.LOGGER.info("[avatar] flight impact at {} speed {} -> {}", pos, prev, speed);
            AvatarStateVfx.impact(player, pos.add(0, player.onGround() ? 0.1 : 1.0, 0).add(normal.normalize().scale(player.onGround() ? 0 : 0.5)), normal.normalize());
            AirLinks.playCue(player.level(), pos, "avatarbending:air_bomb_shockwave", "air_bomb", AirLinks.Phase.IMPACT);
        }
    }

    /** Takes the state's flight away and restores the flying speed exactly (exit, death, logout, dimension change, stop). */
    public static void endFlight(ServerPlayer player) {
        var id = player.getUUID();
        LAST_FLY_POS.remove(id);
        LAST_FLY_SPEED.remove(id);
        LAST_IMPACT.remove(id);
        LAST_FLY_DIR.remove(id);
        AirMotion.revokeFloat(player, FloatGrants.Reason.AVATAR_STATE);
        Float saved = SAVED_FLY_SPEED.remove(id);
        if (saved != null) {
            player.getAbilities().setFlyingSpeed(saved);
            player.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { AvatarBigMoveControl.cancel(p); endFlight(p); LAST_POS.remove(p.getUUID()); }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) endFlight(p);
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        for (ServerPlayer p : new java.util.ArrayList<>(event.getServer().getPlayerList().getPlayers())) endFlight(p);
    }

    private static final java.util.Map<java.util.UUID, net.minecraft.world.phys.Vec3> LAST_POS = new java.util.HashMap<>();

    /** The air Avatar's levitation: idle in the state, hold about one block above the ground with a gentle bob. */
    private static void hover(ServerPlayer player, BenderState s) {
        var last = LAST_POS.put(player.getUUID(), player.position());
        boolean air = s.getElement() == Element.AIR || s.avatar().extraElements().containsKey(Element.AIR);
        if (!air || last == null) return;
        double speed = Math.hypot(player.getX() - last.x, player.getZ() - last.z);
        var from = player.position().add(0, 0.1, 0);
        var hit = player.level().clip(new net.minecraft.world.level.ClipContext(from, from.add(0, -2.0, 0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        double height = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 99 : player.getY() - hit.getLocation().y;
        if (!AvatarRules.shouldHover(true, true, speed, height)) return;
        double vy = AvatarRules.hoverVelocityY(height, AvatarRules.hoverTarget(player.level().getGameTime()));
        var v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, vy, v.z);
        player.hurtMarked = true;
        player.fallDistance = 0f;
        keepFromFlyKick(player);
    }

    /** Vanilla kicks a survival player who floats over air for 80 ticks; the hover is intended, so reset that counter. */
    private static void keepFromFlyKick(ServerPlayer player) {
        if (player.connection == null) return;
        try {
            net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(
                    net.minecraft.server.network.ServerGamePacketListenerImpl.class, player.connection, 0, "f_9737_");
        } catch (RuntimeException ignored) {
            // field renamed: no reset, the hover still works (only the vanilla fly check could fire)
        }
    }

    /** Tracking players learn the glow when they start seeing an Avatar mid-state. */
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer) {
            BenderData.of(target).ifPresent(d -> { if (d.state().avatar().inAvatarState()) broadcast(target, d.state()); });
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        // Amplify bending damage dealt by an Avatar in the Avatar State.
        if (event.getSource().getEntity() instanceof Player attacker
                && event.getSource().typeHolder().unwrapKey()
                .map(k -> k.location().getNamespace().equals(AvatarBending.MODID)).orElse(false)) {
            BenderData.of(attacker).ifPresent(d -> {
                if (d.state().avatar().inAvatarState()) event.setAmount(event.getAmount() * AvatarRules.DAMAGE_MULTIPLIER);
            });
        }
        // Involuntary trigger: an attacker drives the Avatar below 20% health.
        if (event.getEntity() instanceof ServerPlayer victim && event.getSource().getEntity() != null) {
            float after = victim.getHealth() - event.getAmount();
            if (after < victim.getMaxHealth() * AvatarRules.INVOLUNTARY_HEALTH_FRACTION && after > 0
                    && tryEnter(victim, false) == AvatarRules.StateTrigger.OK) {
                victim.displayClientMessage(Component.translatable("message.avatarbending.avatar_state.awakened"), true);
            }
        }
    }

    /** Dying in the Avatar State ends the cycle (spec 3.2): the birth element stays. */
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) onDeath(player);
    }

    /** The death rule for {@code player} (public for GameTests). */
    public static void onDeath(ServerPlayer player) {
        BenderData.of(player).ifPresent(d -> {
            BenderState s = d.state();
            if (!s.avatar().inAvatarState()) return;
            AvatarBigMoveControl.cancel(player);
            AvatarStateVfx.stop(player);
            endFlight(player);
            s.avatar().setStateTicks(0);
            if (deathEndsCycle) {
                s.avatar().setAvatar(false);
                AvatarWorldData data = AvatarWorldData.get(player.server);
                if (player.getUUID().equals(data.avatar())) data.setAvatar(null);
                player.server.getPlayerList().broadcastSystemMessage(
                        Component.translatable("message.avatarbending.avatar_cycle_ended", player.getDisplayName()), false);
            }
            broadcast(player, s);
        });
    }
}
