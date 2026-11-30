package com.avatarbending.entity.fire;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ran (red) or Shaw (blue), the two dragon masters of the Sun-Blessed Peak. A scripted, invulnerable,
 * non-colliding visitor: {@code RanShawRite} moves it every server tick along
 * {@code RanShawChoreography}; it has no AI and is never saved (a rite interrupted by a restart simply
 * ends). Clients keep a short trail of past head positions so the long serpentine body follows the
 * head's path ({@link #trail}).
 */
public class SunDragonEntity extends Entity {

    public static final int RAN = 0;
    public static final int SHAW = 1;

    private static final EntityDataAccessor<Byte> VARIANT =
            SynchedEntityData.defineId(SunDragonEntity.class, EntityDataSerializers.BYTE);

    /** Client trail: one head position per client tick, newest first. */
    public static final int TRAIL = 64;
    private final Vec3[] trail = new Vec3[TRAIL];
    private int trailCount;

    public SunDragonEntity(EntityType<? extends SunDragonEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public int variant() { return entityData.get(VARIANT); }

    public void setVariant(int variant) { entityData.set(VARIANT, (byte) variant); }

    @Override
    protected void defineSynchedData() { entityData.define(VARIANT, (byte) RAN); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            System.arraycopy(trail, 0, trail, 1, TRAIL - 1);
            trail[0] = position();
            trailCount = Math.min(TRAIL, trailCount + 1);
        }
    }

    /** The head position {@code ticksAgo} client ticks ago (clamped to the oldest known). */
    public Vec3 trail(int ticksAgo) {
        if (trailCount == 0) return position();
        return trail[Math.min(Math.max(ticksAgo, 0), trailCount - 1)];
    }

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { setVariant(tag.getByte("Variant")); }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { tag.putByte("Variant", (byte) variant()); }
}
