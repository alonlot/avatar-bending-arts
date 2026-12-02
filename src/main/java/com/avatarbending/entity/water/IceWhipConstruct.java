package com.avatarbending.entity.water;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * #3 Water Whip, partial ice whip: the frozen far end of the rope as a solid body. The entity sits at the start of the
 * ice segment and carries the vector to its far end ({@link #segment()}); the client draws a chain of faceted ice
 * crystals along it ({@code WaterConstructRenderer}), so the end that grips the target reads as an icicle rope rather
 * than a puff. The ability moves it ({@link #setSegment}) as the haul drags the target in, and it melts after
 * {@link #LIFE_TICKS}. No behaviour of its own: the damage and the haul are the ability's.
 */
public class IceWhipConstruct extends WaterConstruct {
    public static final int LIFE_TICKS = 16;
    private static final EntityDataAccessor<Float> DATA_DX = SynchedEntityData.defineId(IceWhipConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DY = SynchedEntityData.defineId(IceWhipConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DZ = SynchedEntityData.defineId(IceWhipConstruct.class, EntityDataSerializers.FLOAT);

    public IceWhipConstruct(EntityType<? extends IceWhipConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DX, 0f);
        this.entityData.define(DATA_DY, 0f);
        this.entityData.define(DATA_DZ, 1f);
    }

    /** Vector from this entity (the segment's start) to the segment's far end. */
    public Vec3 segment() {
        return new Vec3(this.entityData.get(DATA_DX), this.entityData.get(DATA_DY), this.entityData.get(DATA_DZ));
    }

    /** Places the ice segment from {@code from} to {@code to}. */
    public void setSegment(Vec3 from, Vec3 to) {
        setPos(from.x, from.y, from.z);
        Vec3 d = to.subtract(from);
        this.entityData.set(DATA_DX, (float) d.x);
        this.entityData.set(DATA_DY, (float) d.y);
        this.entityData.set(DATA_DZ, (float) d.z);
    }

    /** The whip's end is drawn as crystals, never as a mass. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected boolean usesConstructVfx() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        // Nothing: the ability moves the segment; the base counts the life down.
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Dx", this.entityData.get(DATA_DX));
        tag.putFloat("Dy", this.entityData.get(DATA_DY));
        tag.putFloat("Dz", this.entityData.get(DATA_DZ));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_DX, tag.getFloat("Dx"));
        this.entityData.set(DATA_DY, tag.getFloat("Dy"));
        this.entityData.set(DATA_DZ, tag.getFloat("Dz"));
    }
}
