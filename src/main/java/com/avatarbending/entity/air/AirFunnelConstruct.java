package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirAreaVfx;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Directed Funnel's barrel (air spec ability 9; Aang's coal cannon): a spiral of air hanging in
 * place, wide at the intake, narrow at the muzzle. Items, falling blocks, projectiles and air
 * currents that drift into the intake are fired out of the muzzle along {@link #axis()} at
 * {@link #LAUNCH_SPEED}; for {@link #SHOT_TICKS} a fired item or block strikes the first living
 * thing it touches ({@link #SHOT_DAMAGE}, knocked along the shot). A server-side construct; its look
 * is {@link AirAreaVfx#funnelBarrel}, anchored to it and re-aimed when the bender steers it.
 */
public class AirFunnelConstruct extends BendingConstruct {
    /** CONSTANT: barrel length, intake reach, muzzle speed, a shot's damage and how long it stays live. */
    public static final double LENGTH = 3.0;
    public static final double MOUTH_RADIUS = 1.0;
    public static final double LAUNCH_SPEED = 1.8;
    public static final float SHOT_DAMAGE = 3f;
    public static final int SHOT_TICKS = 20;
    /** CONSTANT: ticks between the loop cue's replays. */
    static final int LOOP_PERIOD = 30;

    private Vec3 axis = new Vec3(0, 0, 1);
    @Nullable private VfxHandle vfx;
    private final Map<UUID, Integer> shots = new HashMap<>();

    public AirFunnelConstruct(EntityType<? extends AirFunnelConstruct> type, Level level) { super(type, level); }

    public static AirFunnelConstruct place(ServerPlayer owner, ResourceLocation abilityId, Vec3 centre, Vec3 axis, int lifeTicks) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.AIR_FUNNEL.get(), owner, abilityId, centre, lifeTicks,
                e -> e.axis = axis.lengthSqr() > 1e-6 ? axis.normalize() : new Vec3(0, 0, 1));
    }

    public Vec3 axis() { return axis; }
    public Vec3 intake() { return position().subtract(axis.scale(LENGTH / 2)); }
    public Vec3 muzzle() { return position().add(axis.scale(LENGTH / 2)); }

    /** Directed Funnel's modifier: steer the mouth. */
    public void aim(Vec3 direction) {
        if (direction.lengthSqr() < 1e-6 || !Double.isFinite(direction.lengthSqr())) return;
        axis = direction.normalize();
        if (vfx != null) vfx.update(AirAreaVfx.funnelBarrel(axis, (float) LENGTH));
    }

    private static boolean feedable(Entity e) {
        // An ender pearl would teleport its new owner and a fishing hook reels in its angler: neither is ammunition.
        if (e instanceof ThrownEnderpearl || e instanceof FishingHook) return false;
        return e.isAlive() && !e.isSpectator()
                && (e instanceof ItemEntity || e instanceof FallingBlockEntity || e instanceof Projectile
                    || e instanceof AirProjectileConstruct);
    }

    /** True while {@code e} is a shot this funnel fired and its strike window is open. */
    public boolean isLiveShot(Entity e) { return shots.containsKey(e.getUUID()); }

    @Override
    protected void constructTick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (vfx == null) vfx = vfx().startAnchored(AirAreaVfx.funnelBarrel(axis, (float) LENGTH));
        ServerPlayer owner = owner();
        Vec3 in = intake();
        for (Entity e : level.getEntities(this, new AABB(in, in).inflate(MOUTH_RADIUS), AirFunnelConstruct::feedable)) {
            if (shots.containsKey(e.getUUID())) continue;
            fire(e, owner);
        }
        Iterator<Map.Entry<UUID, Integer>> it = shots.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> shot = it.next();
            Entity e = level.getEntity(shot.getKey());
            if (e == null || !e.isAlive() || shot.getValue() <= 0) {
                it.remove();
                continue;
            }
            shot.setValue(shot.getValue() - 1);
            if (e instanceof Projectile || e instanceof AirProjectileConstruct) continue; // they hit on their own
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().expandTowards(e.getDeltaMovement()).expandTowards(e.getDeltaMovement().scale(-1)).inflate(0.3), // swept both ways: a fast shot must not tunnel
                    t -> t.isAlive() && !t.isSpectator() && !isOwner(t))) {
                // Each shot strikes once (it is spent below), so no construct-lifetime dedupe: a later shot at the
                // same target hurts again once vanilla's invulnerability frames allow, and always knocks back.
                if (AirForce.mayAffect(owner, target)) target.hurt(AirDamage.source(level, this, owner), SHOT_DAMAGE);
                AirForce.push(owner, target, AirForce.along(axis, 0.6, 0.2), AirLinks.Hit.SPIRAL); // along the barrel: a coal sliding on the floor has already slowed to a crawl
                shot.setValue(0); // spent on the first thing it struck
                break;
            }
        }
        if (tickCount % LOOP_PERIOD == 1) {
            ResourceLocation id = abilityId();
            if (id != null) AirLinks.playCue(level, position(), id.toString(), AirLinks.familyOf(id.toString()), AirLinks.Phase.LOOP);
        }
        if (vfx != null) AirVfx.keepAlive(vfx, AirAreaVfx.funnelBarrel(axis, (float) LENGTH), tickCount);
    }

    /** Fires {@code e} out of the muzzle along the barrel. */
    private void fire(Entity e, @Nullable ServerPlayer owner) {
        Vec3 m = muzzle();
        // Never through a wall: a barrel blocked between intake and muzzle holds the thing at the intake.
        if (level().clip(new ClipContext(intake(), m, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
                != HitResult.Type.MISS) return;
        e.setPos(m.x, m.y - e.getBbHeight() / 2, m.z);
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(axis, owner); // even the bender's own blast: the cannon aims it
        } else {
            AirMotion.velocity(e, axis.scale(Math.max(LAUNCH_SPEED, e.getDeltaMovement().length())));
            if (e instanceof AbstractHurtingProjectile h) {
                // Its own acceleration would curve it back toward whoever shot it: re-aim that too.
                double mag = Math.sqrt(h.xPower * h.xPower + h.yPower * h.yPower + h.zPower * h.zPower);
                if (!(mag > 1e-6) || !Double.isFinite(mag)) mag = 0.1;
                h.xPower = axis.x * mag;
                h.yPower = axis.y * mag;
                h.zPower = axis.z * mag;
            }
            if (e instanceof Projectile p && owner != null && !(e instanceof ThrownTrident)) p.setOwner(owner);
        }
        shots.put(e.getUUID(), SHOT_TICKS);
        vfx().play(AirAreaVfx.funnelShot(m, axis));
        ResourceLocation id = abilityId();
        if (id != null) AirLinks.playCue(level(), m, id.toString(), AirLinks.familyOf(id.toString()), AirLinks.Phase.IMPACT);
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (vfx != null) vfx.stop();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("AxisX", axis.x);
        tag.putDouble("AxisY", axis.y);
        tag.putDouble("AxisZ", axis.z);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Vec3 a = new Vec3(tag.getDouble("AxisX"), tag.getDouble("AxisY"), tag.getDouble("AxisZ"));
        axis = Double.isFinite(a.lengthSqr()) && a.lengthSqr() > 1e-6 ? a.normalize() : new Vec3(0, 0, 1);
        vfx = null;
    }
}
