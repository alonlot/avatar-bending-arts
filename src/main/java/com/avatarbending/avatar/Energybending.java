package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Energybending, Lion Turtle style (spec 3.3): a short (about 2.75 s) channel at arm's reach on a subdued
 * target, a contest each second against a master-tier target, backlash on a lost contest, and
 * strict limits (the Avatar only, blessed, all four mastered, not in the Avatar State, every three
 * days, never on the Avatar).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class Energybending {
    public static final int CHANNEL_TICKS = 55;
    public static final double REACH = 2.5;
    /** Chance the caster wins each contest against a master-tier target. Tests may pin it. */
    public static float contestWinChance = 0.75f;

    /** The light draining off a target that has lost its bending: ticks left. */
    private record Fade(ServerLevel level, int[] ticks) {}
    private static final int FADE_TICKS = 10;
    private static final Map<UUID, Fade> FADES = new HashMap<>();
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.25f, 0.6f, 1f), 1.7f);
    private static final DustParticleOptions BLUE_PALE = new DustParticleOptions(new Vector3f(0.7f, 0.9f, 1f), 1.2f);
    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1f, 0.42f, 0.08f), 1.7f);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1f, 0.15f, 0.05f), 1.4f);

    private record Channel(UUID target, boolean remove, Vec3 start, int[] ticks) {}

    private static final Map<UUID, Channel> CHANNELS = new HashMap<>();

    private Energybending() {}

    /** The living entity {@code caster} looks at within {@code reach} blocks (the first one on the look ray), or null. */
    public static LivingEntity lookTarget(ServerPlayer caster, double reach) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(reach));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster, eye, end,
                caster.getBoundingBox().expandTowards(caster.getLookAngle().scale(reach)).inflate(1),
                e -> e instanceof LivingEntity && e != caster, reach * reach);
        return hit != null && hit.getEntity() instanceof LivingEntity target ? target : null;
    }

    public static void startOnLookTarget(ServerPlayer caster, boolean remove) {
        LivingEntity target = lookTarget(caster, REACH);
        if (target == null) {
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
        Vec3 spot = caster.position().add(look.scale(0.9));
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
        contestVfx(level, caster, target, t / (float) CHANNEL_TICKS, t);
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

    private static final ResourceLocation VFX_ID = new ResourceLocation(AvatarBending.MODID, "energybending");
    /** Eye height: the show's light pours out of the eyes and mouth, not from above the head. */
    static final double COLUMN_BASE = 1.7;
    /** Height of the beams (about 7 body heights, grown over the first {@link #GROW_TICKS} ticks). */
    static final double COLUMN_LEN = 12.0;
    static final int GROW_TICKS = 10;
    /** Core width of the main beam; its glow is {@link #GLOW_SCALE} times wider (about 0.9 blocks). */
    static final float CORE_WIDTH = 0.35f;
    static final float GLOW_SCALE = 2.6f;
    /** Tilt of the fanned side beams from vertical, in radians (about 10 degrees). */
    static final double FAN_TILT = Math.toRadians(10);
    /** Body tint: caster cyan (#62C7EE), target orange-red (#FD5405), as a vertical glow over the whole body. */
    static final float TINT_ALPHA = 0.55f;
    private static final double BODY_TOP = 1.9;
    private static final int PULSE_EVERY = 3;
    private static final int PULSE_LIFE = 7;

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    /** How far the target's orange has climbed into the Avatar's column at {@code progress} 0..1: up, then pushed back to nothing. */
    static double orangeInAvatar(float progress) {
        if (progress < 0.36f) return 0.8 * smooth(progress / 0.36);
        if (progress < 0.62f) return 0.8 * (1 - smooth((progress - 0.36) / 0.26));
        return 0;
    }

    /** How far up the target's column the Avatar's blue has swallowed the orange. */
    static double blueInTarget(float progress) {
        return smooth((progress - 0.3) / 0.55);
    }

    private static List<Vec3> line(Vec3 from, Vec3 to, int n, double wobble, RandomSource r) {
        List<Vec3> pts = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n;
            Vec3 p = from.lerp(to, f);
            if (i > 0 && i < n) p = p.add((r.nextDouble() - 0.5) * wobble, (r.nextDouble() - 0.5) * wobble * 0.3, (r.nextDouble() - 0.5) * wobble);
            pts.add(p);
        }
        return pts;
    }

    /** A bright thin core inside a soft wide glow; the target's light is a true orange-red with an amber edge. */
    private static void beam(VfxSpec.Builder b, Vec3 from, Vec3 to, boolean blue, float width, RandomSource r) {
        beam(b, from, to, blue, width, 1.0f, r);
    }

    private static void beam(VfxSpec.Builder b, Vec3 from, Vec3 to, boolean blue, float width, float glow, RandomSource r) {
        if (from.distanceToSqr(to) < 1.0e-4) return;
        int n = Math.max(4, (int) (from.distanceTo(to) / 1.5));
        double wob = Math.min(0.05, 0.05 * width / 0.1);
        b.ribbon(new VfxSpec.Ribbon(line(from, to, n, wob, r), width * GLOW_SCALE, PULSE_LIFE,
                blue ? VfxRamp.ENERGY_BLUE : VfxRamp.ENERGY_ORANGE_BODY, glow));
        b.ribbon(new VfxSpec.Ribbon(line(from, to, n, wob * 0.4, r), width, PULSE_LIFE,
                blue ? VfxRamp.BLUE_GLOW : VfxRamp.ENERGY_ORANGE_CORE, 1.6f * glow));
    }

    /** Unit directions of the beams of one body: straight up and a fan tilted sideways and back by {@link #FAN_TILT}. */
    static Vec3[] fanDirs(Vec3 right, Vec3 fwd) {
        Vec3 up = new Vec3(0, 1, 0);
        double s = Math.sin(FAN_TILT), c = Math.cos(FAN_TILT);
        return new Vec3[]{up, up.scale(c).add(right.scale(s)), up.scale(c).add(right.scale(-s)),
                up.scale(c).add(fwd.scale(-s)).normalize()};
    }

    /** One body's light: eye column and fan, a face-wide mouth beam, and the full-body tint (cyan or orange). */
    private static void bodyLight(VfxSpec.Builder b, Vec3 pos, Vec3 right, Vec3 fwd, boolean casterSide, double split,
                                  double len, RandomSource r) {
        Vec3 base = pos.add(0, COLUMN_BASE, 0);
        Vec3[] dirs = fanDirs(right, fwd);
        for (int i = 0; i < dirs.length; i++) {
            double l = i == 0 ? len : len * 0.85;
            float w = i == 0 ? CORE_WIDTH : CORE_WIDTH * 0.55f;
            float glow = i == 0 ? 0.75f : 0.55f;
            if (i > 0) { // side beams of the fan keep their own colour (a spec holds at most 16 ribbons)
                beam(b, base, base.add(dirs[i].scale(l)), casterSide, w, glow, r);
                continue;
            }
            Vec3 start = base;
            Vec3 mid = base.add(dirs[i].scale(split * l));
            Vec3 end = base.add(dirs[i].scale(l));
            // The caster's beam is cyan from the foot, then the target's orange climbs in; the target's is the reverse.
            beam(b, start, mid, casterSide ? false : true, w, glow, r);
            beam(b, mid, end, casterSide, w, glow, r);
        }
        // Mouth: a short beam forward and up, and two thin eye ribbons.
        Vec3 mouth = pos.add(fwd.scale(0.2)).add(0, 1.45, 0);
        beam(b, mouth, mouth.add(fwd.scale(0.5)).add(0, 0.55, 0), casterSide, 0.14f, 0.7f, r);
        for (int side : new int[]{-1, 1}) {
            Vec3 eye = pos.add(fwd.scale(0.25)).add(right.scale(0.1 * side)).add(0, 1.65, 0);
            b.ribbon(new VfxSpec.Ribbon(line(eye, eye.add(fwd.scale(0.4)).add(right.scale(0.1 * side)).add(0, 0.5, 0), 3, 0.01, r),
                    0.2f, PULSE_LIFE, casterSide ? VfxRamp.ENERGY_BLUE : VfxRamp.ENERGY_ORANGE_BODY, 0.9f));
        }
        // The whole body glows with its own colour (a vertical glow behind and through the silhouette).
        b.ribbon(new VfxSpec.Ribbon(java.util.List.of(pos.add(0, 0.05, 0), pos.add(0, BODY_TOP, 0)), 1.1f, PULSE_LIFE,
                casterSide ? VfxRamp.ENERGY_BLUE : VfxRamp.ENERGY_ORANGE_BODY, TINT_ALPHA));
    }

    /**
     * The show's light: a column rises from the target (orange-red) and one from the Avatar
     * (blue-white), and a link runs along each arm, right to the forehead, left to the chest. The
     * target's orange climbs into the Avatar's column, then the Avatar's blue pushes it back and
     * fills the target's column from the bottom. {@code progress} runs 0..1 over the channel.
     * Light is thin ribbons above and between the bodies; the torsos and faces stay clear.
     */
    static void contestVfx(ServerLevel level, ServerPlayer caster, LivingEntity target, float progress, int tick) {
        var r = level.random;
        Vec3 c = caster.position();
        Vec3 g = target.position();
        Vec3 f = new Vec3(g.x - c.x, 0, g.z - c.z);
        f = f.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : f.normalize();
        Vec3 right = new Vec3(-f.z, 0, f.x);
        double grow = Math.min(1.0, progress * (CHANNEL_TICKS / (double) GROW_TICKS));
        double len = COLUMN_LEN * grow;
        if (tick % PULSE_EVERY == 1) {
            // One spec per body and one for the links: a spec holds at most 16 ribbons.
            var emitter = new ServerVfxEmitter(caster, VFX_ID);
            var b = VfxSpec.builder();
            // Where the colours meet along each beam: the Avatar's column is orange up to where the target's light has
            // climbed (orangeInAvatar), the target's column is blue up to where the Avatar's light has overtaken.
            bodyLight(b, c, right, f, true, orangeInAvatar(progress), len, r);
            emitter.play(b.build());
            b = VfxSpec.builder();
            bodyLight(b, g, right, f.scale(-1), false, blueInTarget(progress), len, r);
            emitter.play(b.build());
            b = VfxSpec.builder();
            // The arm links: right shoulder to the forehead, left shoulder to the chest.
            double split = 0.3 + 0.65 * progress;
            Vec3 forehead = g.add(f.scale(-0.28)).add(0, 1.72, 0);
            Vec3 chest = g.add(f.scale(-0.18)).add(0, 1.1, 0);
            Vec3 rShoulder = c.add(f.scale(0.5)).add(right.scale(0.22)).add(0, 1.7, 0); // the hand, so the arm stays visible
            Vec3 lShoulder = c.add(f.scale(0.4)).add(right.scale(-0.12)).add(0, 1.15, 0); // the hand
            for (Vec3[] link : new Vec3[][]{{rShoulder, forehead}, {lShoulder, chest}}) {
                Vec3 mid = link[0].lerp(link[1], split);
                beam(b, link[0], mid, true, 0.05f, r);
                beam(b, mid, link[1], false, 0.05f, r);
            }
            // A small bright contact flare where the Avatar's hand meets the forehead, pulsing with the channel.
            float pulse = 0.5f + 0.5f * (float) Math.sin(tick * 0.9);
            b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, forehead).radius(0.15f + 0.06f * pulse).lifetime(PULSE_LIFE)
                    .ramp(VfxRamp.BLUE_GLOW).intensity(2.2f));
            emitter.play(b.build());
        }
        // Sparse accents only: a few white motes rising off the columns.
        if (r.nextInt(3) == 0) {
            double y = COLUMN_BASE + r.nextDouble() * len;
            level.sendParticles(ParticleTypes.END_ROD, g.x + (r.nextDouble() - 0.5) * 0.4, g.y + y, g.z + (r.nextDouble() - 0.5) * 0.4, 1, 0, 0.02, 0, 0.01);
            level.sendParticles(ParticleTypes.END_ROD, c.x + (r.nextDouble() - 0.5) * 0.4, c.y + y, c.z + (r.nextDouble() - 0.5) * 0.4, 1, 0, 0.02, 0, 0.01);
        }
    }

    /** The last orange drains up out of the target's head: a few motes, never over the body. */
    private static void fadeVfx(ServerLevel level, LivingEntity target, int left) {
        float k = left / (float) FADE_TICKS;
        var r = level.random;
        int n = (int) (1 + 2 * k);
        for (int i = 0; i < n; i++) {
            level.sendParticles(BLUE_PALE, target.getX() + (r.nextDouble() - 0.5) * 0.4,
                    target.getY() + target.getBbHeight() + 0.1 + r.nextDouble() * 0.6, target.getZ() + (r.nextDouble() - 0.5) * 0.4, 0, 0, 0.1, 0, 1);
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
        // The target slumps at the end: knees give, head drops.
        if (target instanceof NpcBenderEntity npc) com.avatarbending.npc.NpcAnimations.send(npc, "avatarbending:energy_slump");
        cs.avatar().setEnergyReadyAt(caster.level().getGameTime() + AvatarRules.ENERGY_COOLDOWN);
        if (caster.level() instanceof ServerLevel sl) {
            // The final flash: both columns burst white and the light is gone.
            Vec3 cp = caster.position(), tp = target.position();
            var fl = VfxSpec.builder();
            fl.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, new Vec3(tp.x, tp.y + COLUMN_BASE + 0.8, tp.z)).radius(1.6f).lifetime(8).ramp(VfxRamp.BLUE_GLOW).intensity(2f));
            fl.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, new Vec3(cp.x, cp.y + COLUMN_BASE + 0.8, cp.z)).radius(1.2f).lifetime(8).ramp(VfxRamp.BLUE_GLOW).intensity(1.6f));
            new ServerVfxEmitter(caster, VFX_ID).play(fl.build());
            sl.sendParticles(ParticleTypes.END_ROD, tp.x, tp.y + COLUMN_BASE + 0.8, tp.z, 6, 0.2, 0.4, 0.2, 0.1);
            FADES.put(target.getUUID(), new Fade(sl, new int[]{FADE_TICKS}));
        }
        caster.level().playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, remove ? 0.5f : 1.4f);
        if (target instanceof ServerPlayer tp && tp.connection != null) BenderCapability.sync(tp);
        if (caster.connection != null) BenderCapability.sync(caster);
        caster.displayClientMessage(Component.translatable(remove ? "message.avatarbending.energy.taken"
                : "message.avatarbending.energy.restored", target.getDisplayName()), true);
    }
}
