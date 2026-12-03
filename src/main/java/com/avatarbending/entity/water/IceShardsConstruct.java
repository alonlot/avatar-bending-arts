package com.avatarbending.entity.water;

import com.avatarbending.core.water.IceShardRules;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import com.avatarbending.registry.WaterEntities;

/**
 * Pointed ice shards that stand over real ice blocks (or over bare ground) so that a move reads as spikes, not as
 * cubes: the iceberg spire of #7 Ice Spear, and the creeping ice row, lock ring and ice-line column caps of #8 Ice
 * Prison. Pure scenery: the server only places it and lets it expire; the client builds the shards from the synced
 * kind / size / heading with {@link IceShardRules} and draws them ({@code client/water/IceShardsRenderer}).
 */
public class IceShardsConstruct extends WaterConstruct {
    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(IceShardsConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PARAM =
            SynchedEntityData.defineId(IceShardsConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEADING =
            SynchedEntityData.defineId(IceShardsConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TOTAL =
            SynchedEntityData.defineId(IceShardsConstruct.class, EntityDataSerializers.INT);

    /** The shards shrink away over this many ticks before the construct expires. */
    public static final int FADE_TICKS = 12;

    public IceShardsConstruct(EntityType<? extends IceShardsConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, 0);
        this.entityData.define(DATA_PARAM, 1f);
        this.entityData.define(DATA_HEADING, 0f);
        this.entityData.define(DATA_TOTAL, 40);
    }

    /** Spawns the shards at {@code pos} (the foot of the thing they stand on) for {@code totalTicks}. */
    public static IceShardsConstruct spawn(ServerLevel level, ServerPlayer owner, ResourceLocation abilityId,
                                           IceShardRules.Kind kind, Vec3 pos, double param, double heading, int totalTicks) {
        IceShardsConstruct s = WaterConstruct.spawnFor(level, WaterEntities.ICE_SHARDS.get(), owner, abilityId, pos,
                totalTicks + 2, WaterPhase.ICE, 1f);
        s.setup(kind, param, heading, totalTicks);
        return s;
    }

    public void setup(IceShardRules.Kind kind, double param, double heading, int totalTicks) {
        this.entityData.set(DATA_KIND, kind.ordinal());
        this.entityData.set(DATA_PARAM, (float) (Double.isFinite(param) ? Math.max(0, Math.min(32, param)) : 1));
        this.entityData.set(DATA_HEADING, (float) (Double.isFinite(heading) ? heading : 0));
        this.entityData.set(DATA_TOTAL, Math.max(FADE_TICKS + 1, Math.min(6000, totalTicks)));
    }

    public IceShardRules.Kind kind() {
        IceShardRules.Kind[] all = IceShardRules.Kind.values();
        return all[Math.max(0, Math.min(all.length - 1, this.entityData.get(DATA_KIND)))];
    }
    public float param() { return this.entityData.get(DATA_PARAM); }
    public float heading() { return this.entityData.get(DATA_HEADING); }
    public int totalTicks() { return this.entityData.get(DATA_TOTAL); }

    @Override public boolean rendersAsBlock() { return false; }

    @Override protected boolean usesConstructVfx() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (tickCount >= totalTicks()) discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShardKind", this.entityData.get(DATA_KIND));
        tag.putFloat("ShardParam", param());
        tag.putFloat("ShardHeading", heading());
        tag.putInt("ShardTotal", totalTicks());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("ShardKind")) return;
        IceShardRules.Kind[] all = IceShardRules.Kind.values();
        setup(all[Math.max(0, Math.min(all.length - 1, tag.getInt("ShardKind")))], tag.getFloat("ShardParam"),
                tag.getFloat("ShardHeading"), tag.getInt("ShardTotal"));
    }
}
