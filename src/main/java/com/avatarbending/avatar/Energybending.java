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

    /** The light draining off a target that has lost its bending: ticks left. */
    private record Fade(ServerLevel level, int[] ticks) {}
    private static final int FADE_TICKS = 40;
    private static final Map<UUID, Fade> FADES = new HashMap<>();
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.25f, 0.6f, 1f), 1.7f);
    private static final DustParticleOptions BLUE_PALE = new DustParticleOptions(new Vector3f(0.7f, 0.9f, 1f), 1.2f);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1f, 0.42f, 0.08f), 1.7f);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1f, 0.15f, 0.05f), 1.4f);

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
        draw(caster, target);
        CHANNELS.put(caster.getUUID(), new Channel(target.getUUID(), remove, caster.position(), new int[]{0}));
        pose(caster, true);
        caster.level().playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 0.7f);
        return r;
    }

    /** The Avatar's thumb reaches the target's forehead: the subdued target is drawn to arm's length and faces the Avatar. */
    private static void draw(ServerPlayer caster, LivingEntity target) {
        Vec3 look = new Vec3(caster.getLookAngle().x, 0, caster.getLookAngle().z);
        if (look.lengthSqr() < 1.0e-4) return;
        look = look.normalize();
        Vec3 spot = caster.position().add(look.scale(1.05));
        if (target.position().distanceTo(spot) > 0.05
                && caster.level().noCollision(target, target.getBoundingBox().move(spot.subtract(target.position())))) {
            target.moveTo(spot.x, spot.y, spot.z, caster.getYRot() + 180f, 0f);
        }
        target.setYHeadRot(caster.getYRot() + 180f);
        target.setYBodyRot(caster.getYRot() + 180f);
    }

    private static void pose(ServerPlayer caster, boolean on) {
        if (caster.connection == null) return;
        com.avatarbending.network.Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> caster),
                new SEnergyPosePacket(caster.getId(), on));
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
            pose(p, false);
            p.displayClientMessage(Component.translatable("message.avatarbending.energy.broken"), true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Iterator<Map.Entry<UUID, Channel>> it = CHANNELS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            ServerPlayer caster = event.getServer().getPlayerList().getPlayer(e.getKey());
            if (caster == null || !(tickChannel(caster, e.getValue()))) {
                it.remove();
                if (caster != null) pose(caster, false);
            }
        }
        for (Iterator<Map.Entry<UUID, Fade>> it = FADES.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Fade f = e.getValue();
            if (!(f.level().getEntity(e.getKey()) instanceof LivingEntity target) || --f.ticks()[0] <= 0) {
                it.remove();
                continue;
            }
            fadeVfx(f.level(), target, f.ticks()[0]);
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
        draw(caster, target);
        contestVfx(level, caster, target, t / (float) CHANNEL_TICKS);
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

    /**
     * The light between the two figures: the Avatar's blue and the target's orange press against each
     * other along the beam from the Avatar's hands to the target's body; where they meet a white
     * flare burns. The blue wins ground every tick ({@code progress} 0..1) and finally fills the
     * column of light that stands on the target.
     */
    static void contestVfx(ServerLevel level, LivingEntity caster, LivingEntity target, float progress) {
        Vec3 a = caster.position().add(0, caster.getBbHeight() * 0.72, 0);
        Vec3 b = target.position().add(0, target.getBbHeight() * 0.72, 0);
        Vec3 up = new Vec3(0, 1, 0);
        double split = 0.3 + 0.65 * progress; // where the blue meets the orange, from the Avatar (0) to the target (1)
        var r = level.random;
        for (int i = 0; i < 18; i++) {
            double f = r.nextDouble();
            Vec3 p = a.lerp(b, f).add((r.nextDouble() - 0.5) * 0.12, (r.nextDouble() - 0.5) * 0.12, (r.nextDouble() - 0.5) * 0.12);
            level.sendParticles(f < split ? (r.nextInt(4) == 0 ? BLUE_PALE : BLUE) : (r.nextInt(3) == 0 ? RED : ORANGE),
                    p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        Vec3 meet = a.lerp(b, split);
        level.sendParticles(ParticleTypes.END_ROD, meet.x, meet.y, meet.z, 3, 0.1, 0.1, 0.1, 0.03);
        // The column on the target: orange from the ground up, blue from above pressing down; the border sinks (and the blue rises) as the Avatar wins.
        double height = target.getBbHeight() + 1.4;
        double border = height * (0.72 - 0.66 * progress);
        for (int i = 0; i < 14; i++) {
            double y = r.nextDouble() * height;
            double ang = r.nextDouble() * Math.PI * 2;
            double rad = 0.3 + r.nextDouble() * 0.2;
            Vec3 p = target.position().add(Math.cos(ang) * rad, y, Math.sin(ang) * rad);
            level.sendParticles(y > border ? BLUE : (r.nextInt(3) == 0 ? RED : ORANGE), p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + border, target.getZ(), 2, 0.35, 0.05, 0.35, 0.02);
    }

    /** The orange drains out of the target and blue motes settle: the bending is gone. */
    private static void fadeVfx(ServerLevel level, LivingEntity target, int left) {
        float k = left / (float) FADE_TICKS;
        var r = level.random;
        int n = 1 + (int) (14 * k);
        for (int i = 0; i < n; i++) {
            double y = r.nextDouble() * target.getBbHeight();
            level.sendParticles(r.nextInt(3) == 0 ? BLUE_PALE : ORANGE, target.getX() + (r.nextDouble() - 0.5) * 0.7,
                    target.getY() + y, target.getZ() + (r.nextDouble() - 0.5) * 0.7, 0, 0, 0.12, 0, 1);
        }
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
        if (caster.level() instanceof ServerLevel sl) {
            // The final surge: blue floods the target and its own light bursts out and drains away.
            sl.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + target.getBbHeight() * 0.7, target.getZ(), 1, 0, 0, 0, 0);
            sl.sendParticles(remove ? ORANGE : BLUE, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 60, 0.3, 0.6, 0.3, 0.25);
            sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
            FADES.put(target.getUUID(), new Fade(sl, new int[]{FADE_TICKS}));
        }
        caster.level().playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, remove ? 0.5f : 1.4f);
        if (target instanceof ServerPlayer tp && tp.connection != null) BenderCapability.sync(tp);
        if (caster.connection != null) BenderCapability.sync(caster);
        caster.displayClientMessage(Component.translatable(remove ? "message.avatarbending.energy.taken"
                : "message.avatarbending.energy.restored", target.getDisplayName()), true);
    }
}
