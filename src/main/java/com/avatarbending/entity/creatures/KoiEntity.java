package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Koi (creatures spec 3.10): temple-pond fish. Four patterns ({@link Pattern}); schools; caught in
 * a bucket ({@code koi_bucket}); drop nothing (ruling C-8). An optional CIRCLING ANCHOR makes a koi
 * swim a fixed circle around a point; other lanes can read {@link #isCircling()}.
 */
public class KoiEntity extends AbstractSchoolingFish {
    public enum Pattern {
        RED_WHITE, GOLD,
        /** Black with white markings. */
        BLACK_WHITE,
        /** White with a black crown mark. */
        WHITE_CROWN;

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

        public static Pattern byId(int i) { return values()[Math.floorMod(i, values().length)]; }
    }

    private static final EntityDataAccessor<Integer> PATTERN =
            SynchedEntityData.defineId(KoiEntity.class, EntityDataSerializers.INT);

    public final AnimationState swimState = new AnimationState();
    public final AnimationState flopState = new AnimationState();

    @Nullable private BlockPos anchor;
    private double radius = 2.5;
    private double angle;

    public KoiEntity(EntityType<? extends KoiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PATTERN, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new CircleAnchor(this));
        super.registerGoals();
    }

    public Pattern pattern() { return Pattern.byId(entityData.get(PATTERN)); }

    public void setPattern(Pattern p) { entityData.set(PATTERN, p.ordinal()); }

    /** Makes this koi circle {@code centre} at {@code r} blocks (null: free swimming). */
    public void setCirclingAnchor(@Nullable BlockPos centre, double r) {
        this.anchor = centre == null ? null : centre.immutable();
        this.radius = Math.max(0.8, r);
    }

    public boolean isCircling() { return anchor != null; }

    @Override
    public int getMaxSchoolSize() { return 4; }

    @Override
    public ItemStack getBucketItemStack() { return new ItemStack(CreatureItems.KOI_BUCKET.get()); }

    @Override
    public void saveToBucketTag(ItemStack bucket) {
        super.saveToBucketTag(bucket);
        bucket.getOrCreateTag().putInt("KoiPattern", pattern().ordinal());
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        if (tag.contains("KoiPattern")) setPattern(Pattern.byId(tag.getInt("KoiPattern")));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (reason != MobSpawnType.BUCKET) {
            int r = random.nextInt(10); // red-and-white and gold are common, the other two rare
            setPattern(r < 5 ? Pattern.RED_WHITE : r < 8 ? Pattern.GOLD : r < 9 ? Pattern.BLACK_WHITE : Pattern.WHITE_CROWN);
        }
        return out;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            swimState.animateWhen(isInWater(), tickCount);
            flopState.animateWhen(!isInWater(), tickCount);
        }
    }

    @Override
    protected SoundEvent getFlopSound() { return SoundEvents.COD_FLOP; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KoiPattern", pattern().ordinal());
        if (anchor != null) {
            tag.putInt("AnchorX", anchor.getX());
            tag.putInt("AnchorY", anchor.getY());
            tag.putInt("AnchorZ", anchor.getZ());
            tag.putDouble("Radius", radius);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPattern(Pattern.byId(tag.getInt("KoiPattern")));
        if (tag.contains("AnchorX")) {
            setCirclingAnchor(new BlockPos(tag.getInt("AnchorX"), tag.getInt("AnchorY"), tag.getInt("AnchorZ")),
                    tag.contains("Radius") ? tag.getDouble("Radius") : 2.5);
        }
    }

    /** Swims a fixed circle round the anchor, forever. */
    static final class CircleAnchor extends Goal {
        private final KoiEntity koi;

        CircleAnchor(KoiEntity koi) {
            this.koi = koi;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() { return koi.anchor != null && koi.isInWater(); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            // vanilla's fish move control only acts while a path is followed, so steer through navigation:
            // aim a little ahead on the circle and re-aim every few ticks
            koi.angle += 0.05 / Math.max(1.0, koi.radius / 2.5);
            if (koi.tickCount % 5 == 0 || koi.getNavigation().isDone()) {
                double ahead = koi.angle + 0.5;
                double x = koi.anchor.getX() + 0.5 + Mth.cos((float) ahead) * koi.radius;
                double z = koi.anchor.getZ() + 0.5 + Mth.sin((float) ahead) * koi.radius;
                koi.getNavigation().moveTo(x, koi.anchor.getY() + 0.3, z, 1.2);
            }
        }
    }

    /** Angle on the circle (radians), for GameTests. */
    public double circleAngle() { return angle; }
}
