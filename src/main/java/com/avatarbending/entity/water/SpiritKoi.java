package com.avatarbending.entity.water;

import com.avatarbending.worldgen.water.SpiritOasisRite;
import com.avatarbending.worldgen.water.WaterWorldVfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tui and La, the moon and ocean spirits, as koi circling the Spirit Oasis pond (water spec
 * section 3: "Tui white with a black forehead marking, La black with a white marking ... two
 * custom koi entities on a fixed circling path").
 *
 * <p>The circle's centre is the koi's spawn point, remembered on its first tick -- the oasis
 * template spawns both fish at the pond's centre, so the path survives any template rotation.
 * Harm from a player triggers {@link SpiritOasisRite#onKoiHarmed}; the spirit itself cannot be
 * killed by mortal hands (only {@code /kill} and the void remove it -- ruling C-10).
 */
public class SpiritKoi extends WaterAnimal {

    public static final int TUI = 0;
    public static final int LA = 1;
    /** Radians per tick: one lap in about six seconds. */
    public static final double ANGULAR_SPEED = 0.05;

    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(SpiritKoi.class, EntityDataSerializers.INT);

    private float radius = 2.5f;
    private float phase = 0f;
    private Vec3 center;

    public SpiritKoi(EntityType<? extends SpiritKoi> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, TUI);
    }

    public int getVariant() { return entityData.get(VARIANT); }

    public void setVariant(int variant) { entityData.set(VARIANT, variant == LA ? LA : TUI); }

    public void setCircle(float radius, float phase) {
        this.radius = radius;
        this.phase = phase;
    }

    public Vec3 center() { return center; }

    public float radius() { return radius; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (center == null) center = position();
        double angle = phase + tickCount * ANGULAR_SPEED;
        setPos(center.x + radius * Math.cos(angle), center.y, center.z + radius * Math.sin(angle));
        setDeltaMovement(Vec3.ZERO);
        // Minecraft yaw faces (-sin, cos); the circle's tangent at angle a is (-sin a, cos a).
        float yaw = (float) Math.toDegrees(angle);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        if (tickCount % WaterWorldVfx.KOI_TRAIL_PERIOD == 0 && level() instanceof ServerLevel serverLevel) {
            WaterWorldVfx.koiTrail(serverLevel, this);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }
        if (!level().isClientSide && level() instanceof ServerLevel serverLevel
                && source.getEntity() instanceof ServerPlayer player) {
            SpiritOasisRite.onKoiHarmed(serverLevel, player);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    @Override
    public boolean canBeLeashed(Player player) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putFloat("Radius", radius);
        tag.putFloat("Phase", phase);
        if (center != null) {
            tag.putDouble("CenterX", center.x);
            tag.putDouble("CenterY", center.y);
            tag.putDouble("CenterZ", center.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("Radius")) radius = Math.max(0.5f, Math.min(8f, tag.getFloat("Radius")));
        if (tag.contains("Phase")) phase = tag.getFloat("Phase");
        if (tag.contains("CenterX")) {
            center = new Vec3(tag.getDouble("CenterX"), tag.getDouble("CenterY"), tag.getDouble("CenterZ"));
        }
    }
}
