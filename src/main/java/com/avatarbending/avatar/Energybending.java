package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBenderEntity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Energybending, Lion Turtle style (spec 3.3): a five-second channel at arm's reach on a subdued
 * target, a contest each second against a master-tier target, backlash on a lost contest, and
 * strict limits (the Avatar only, blessed, all four mastered, not in the Avatar State, every three
 * days, never on the Avatar).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class Energybending {
    public static final int CHANNEL_TICKS = 100;
    public static final double REACH = 2.5;
    /** Chance the caster wins each contest against a master-tier target. Tests may pin it. */
    public static float contestWinChance = 0.75f;

    private record Channel(UUID target, boolean remove, Vec3 start, int[] ticks) {}

    private static final Map<UUID, Channel> CHANNELS = new HashMap<>();

    private Energybending() {}

    public static void startOnLookTarget(ServerPlayer caster, boolean remove) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(REACH));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster, eye, end,
                caster.getBoundingBox().expandTowards(caster.getLookAngle().scale(REACH)).inflate(1),
                e -> e instanceof LivingEntity && e != caster, REACH * REACH);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) {
            caster.displayClientMessage(Component.translatable("message.avatarbending.energy.no_target"), true);
            return;
        }
        AvatarRules.Energy r = start(caster, target, remove);
        if (r != AvatarRules.Energy.OK) caster.displayClientMessage(Component.translatable(
                "message.avatarbending.energy." + r.name().toLowerCase(Locale.ROOT)), true);
    }

    /** Starts a channel if every limit allows it. */
    public static AvatarRules.Energy start(ServerPlayer caster, LivingEntity target, boolean remove) {
        BenderState cs = stateOf(caster);
        if (cs == null) return AvatarRules.Energy.NOT_AVATAR;
        BenderState ts = stateOf(target);
        Element tElement = ts == null ? Element.NONE : ts.getElement();
        Element tTaken = ts == null ? Element.NONE : ts.avatar().taken();
        boolean targetAvatar = ts != null && ts.avatar().isAvatar();
        AvatarRules.Energy r = AvatarRules.canEnergybend(cs, caster.level().getGameTime(), targetAvatar,
                subdued(target), remove, tElement, tTaken);
        if (r != AvatarRules.Energy.OK) return r;
        if (caster.distanceTo(target) > REACH + 0.5) return AvatarRules.Energy.TARGET_NOT_SUBDUED;
        CHANNELS.put(caster.getUUID(), new Channel(target.getUUID(), remove, caster.position(), new int[]{0}));
        caster.level().playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 0.7f);
        return r;
    }

    public static boolean isChanneling(ServerPlayer caster) { return CHANNELS.containsKey(caster.getUUID()); }

    /** Health at or below a quarter, or held by Slowness IV or stronger (an earth/ice binding). */
    public static boolean subdued(LivingEntity target) {
        var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return target.getHealth() <= target.getMaxHealth() * 0.25f || (slow != null && slow.getAmplifier() >= 3);
    }

    static BenderState stateOf(LivingEntity e) {
        if (e instanceof NpcBenderEntity npc) return npc.state();
        if (e instanceof net.minecraft.world.entity.player.Player p) return BenderData.of(p).map(BenderData::state).orElse(null);
        return null;
    }

    @SubscribeEvent
    public static void casterHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && CHANNELS.remove(p.getUUID()) != null) {
            p.displayClientMessage(Component.translatable("message.avatarbending.energy.broken"), true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || CHANNELS.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Channel>> it = CHANNELS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            ServerPlayer caster = event.getServer().getPlayerList().getPlayer(e.getKey());
            if (caster == null || !(tickChannel(caster, e.getValue()))) it.remove();
        }
    }

    /** One channel tick; false ends the channel. Public for GameTests (detached players never tick). */
    public static boolean tickChannel(ServerPlayer caster, Channel ch) {
        ServerLevel level = caster.serverLevel();
        if (!(level.getEntity(ch.target()) instanceof LivingEntity target) || !target.isAlive()) return false;
        if (caster.position().distanceTo(ch.start()) > 0.6 || caster.distanceTo(target) > REACH + 0.5) {
            caster.displayClientMessage(Component.translatable("message.avatarbending.energy.broken"), true);
            return false;
        }
        int t = ++ch.ticks()[0];
        target.setDeltaMovement(Vec3.ZERO);
        Vec3 from = caster.getEyePosition();
        Vec3 to = target.getEyePosition();
        for (int i = 0; i < 6; i++) {
            Vec3 p = from.lerp(to, level.random.nextDouble());
            level.sendParticles(new DustParticleOptions(new Vector3f(0.55f, 0.8f, 1f), 1.2f), p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
        }
        level.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 2, 0.3, 0.4, 0.3, 0.01);
        BenderState ts = stateOf(target);
        if (t % 20 == 0 && ts != null && (ts.getTier() == MasteryTier.MASTER) && ch.remove()
                && level.random.nextFloat() >= contestWinChance) {
            backlash(caster, target);
            return false;
        }
        if (t < CHANNEL_TICKS) return true;
        complete(caster, target, ch.remove());
        return false;
    }

    private static void backlash(ServerPlayer caster, LivingEntity target) {
        caster.hurt(caster.damageSources().magic(), 12f);
        caster.knockback(1.5, target.getX() - caster.getX(), target.getZ() - caster.getZ());
        caster.displayClientMessage(Component.translatable("message.avatarbending.energy.backlash"), true);
        caster.level().playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    /** Applies the result. Public so GameTests can check the effect without a five-second wait. */
    public static void complete(ServerPlayer caster, LivingEntity target, boolean remove) {
        BenderState cs = stateOf(caster);
        BenderState ts = stateOf(target);
        if (cs == null || ts == null) return;
        if (remove) {
            ts.avatar().setTaken(ts.getElement());
            ts.forceElement(Element.NONE);
            ts.avatar().setTaken(ts.avatar().taken()); // forceElement(NONE) keeps 'taken'
        } else {
            Element back = ts.avatar().taken();
            ts.forceElement(back);
            ts.avatar().setTaken(Element.NONE);
        }
        cs.avatar().setEnergyReadyAt(caster.level().getGameTime() + AvatarRules.ENERGY_COOLDOWN);
        caster.level().playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, remove ? 0.5f : 1.4f);
        if (target instanceof ServerPlayer tp && tp.connection != null) BenderCapability.sync(tp);
        if (caster.connection != null) BenderCapability.sync(caster);
        caster.displayClientMessage(Component.translatable(remove ? "message.avatarbending.energy.taken"
                : "message.avatarbending.energy.restored", target.getDisplayName()), true);
    }
}
