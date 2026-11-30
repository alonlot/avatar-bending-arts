package com.avatarbending.entity.water;

import com.avatarbending.item.water.GearSounds;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sokka's boomerang (water spec 5): a weapon that returns to the thrower. It flies out on a
 * gentle curve, turns on a hit or after {@link #OUTBOUND_TICKS}, swings round onto its thrower and
 * is caught into their inventory. Never deleted: if it cannot get home it drops as an item.
 */
public class BoomerangEntity extends ThrowableItemProjectile {
    public static final int OUTBOUND_TICKS = 10;
    public static final double RETURN_SPEED = 0.8;
    public static final double CATCH_DISTANCE = 1.5;
    public static final int MAX_LIFETIME = 200;
    public static final float DAMAGE = 4.0f;
    /** Outbound curve: the flight bends this many degrees per tick (to the thrower's left). */
    public static final float OUTBOUND_CURVE_DEGREES = 3.0f;
    /** Share of the homing direction blended in per tick on the way back, so the turn is a swing. */
    public static final double RETURN_STEER = 0.35;
    /** After this many ticks of swinging round it flies straight home, so it can never orbit. */
    public static final int SWING_TICKS = 20;

    private int flightTicks;
    private boolean returning;

    public BoomerangEntity(EntityType<? extends BoomerangEntity> type, Level level) {
        super(type, level);
    }

    public BoomerangEntity(Level level, LivingEntity owner) {
        super(WaterEntities.BOOMERANG.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return WaterItems.BOOMERANG.get();
    }

    @Override
    protected float getGravity() {
        return 0.0f;
    }

    public boolean isReturning() {
        return returning;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        flightTicks++;
        if (flightTicks > MAX_LIFETIME) {
            dropAndDiscard();
            return;
        }
        if (!returning && flightTicks >= OUTBOUND_TICKS) returning = true;
        if (!returning) {
            // the carved wing lifts it sideways: a slow yaw of the velocity, speed unchanged
            setDeltaMovement(getDeltaMovement().yRot((float) Math.toRadians(OUTBOUND_CURVE_DEGREES)));
            return;
        }
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            dropAndDiscard();
            return;
        }
        Vec3 toOwner = owner.getEyePosition().subtract(position());
        if (toOwner.length() <= CATCH_DISTANCE) {
            catchBy(owner);
            return;
        }
        Vec3 home = toOwner.normalize();
        Vec3 current = getDeltaMovement();
        Vec3 heading = current.lengthSqr() < 1.0e-6 || flightTicks > OUTBOUND_TICKS + SWING_TICKS ? home
                : current.normalize().scale(1 - RETURN_STEER).add(home.scale(RETURN_STEER));
        if (heading.lengthSqr() < 1.0e-6) heading = home;
        double step = Math.min(RETURN_SPEED, toOwner.length());
        setDeltaMovement(heading.normalize().scale(step));
        hasImpulse = true;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        if (level().isClientSide) return;
        if (target == getOwner()) {
            if (returning) catchBy(target);
            return;
        }
        if (!returning) {
            target.hurt(damageSources().thrown(this, getOwner()), DAMAGE);
            returning = true;
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide) returning = true; // turns back; never sticks, never breaks
    }

    private void catchBy(Entity owner) {
        if (isRemoved()) return;
        ItemStack stack = getItem().copyWithCount(1);
        boolean stored = owner instanceof Player player && player.getInventory().add(stack);
        if (!stored) owner.spawnAtLocation(stack);
        GearSounds.play(owner, GearSounds.BOOMERANG_CATCH);
        discard();
    }

    private void dropAndDiscard() {
        spawnAtLocation(getItem().copyWithCount(1));
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FlightTicks", flightTicks);
        tag.putBoolean("Returning", returning);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flightTicks = tag.getInt("FlightTicks");
        returning = tag.getBoolean("Returning");
    }
}
