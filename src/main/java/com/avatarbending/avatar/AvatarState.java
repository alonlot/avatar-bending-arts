package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.network.Net;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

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
        if (player.serverLevel() != null) {
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(),
                    60, 0.6, 1.0, 0.6, 0.25);
        }
        broadcast(player, s);
        AvatarStateVfx.awaken(player);
        if (player.connection != null) BenderCapability.sync(player);
        return t;
    }

    /** Clears any Avatar State without the exhaustion (recorder scenes: no state or VFX leaks in from an earlier take). */
    public static void clearForShowcase(ServerPlayer player, BenderState s) {
        AvatarStateVfx.stop(player);
        s.avatar().setStateTicks(0);
        s.avatar().setStateReadyAt(0);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        broadcast(player, s);
        if (player.connection != null) BenderCapability.sync(player);
    }

    private static void exit(ServerPlayer player, BenderState s) {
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
            if (left % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, false, false));
                player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0,
                        player.getZ(), 3, 1.2, 0.9, 1.2, 0.02); // few, wide: the caster stays visible
            }
        });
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
            AvatarStateVfx.stop(player);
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
