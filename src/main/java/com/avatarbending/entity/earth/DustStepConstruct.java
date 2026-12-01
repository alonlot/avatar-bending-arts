package com.avatarbending.entity.earth;

import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.DustCloudVfx;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * One dust-stepping pillar (earth spec #10, canon <i>dust-stepping</i>, the Flying Opera Company):
 * a thin column of the ground's own block that shoots up from the ground to meet the bender's foot
 * ({@link #RISE_TICKS}), stands under it while the foot is on it, then sinks back into the ground
 * ({@link #SINK_TICKS}) - "thin pillars raised underfoot, so you appear to walk on air".
 *
 * <p>Ruling (dust-step permanence, from the plan): the pillars are constructs that never become
 * blocks (a real column per stride would litter the world with hundreds of columns; the spec's own
 * word is "appear"). The bender is held up by {@code DustSteppingBehaviour}, not by colliding with
 * the pillar, so the step is exact on any connection. Declared deviation from the permanent-by-default
 * rule. Cost if wrong: a borrowed-tier pillar instead.
 *
 * <p>The entity stands at the pillar's base on the ground; {@link #height()} (synced) is how far up
 * the foot is. Drawn by {@code client.earth.DustStepRenderer} with the carried block's own model.
 */
public class DustStepConstruct extends BendingConstruct {
    public static final int RISE_TICKS = 3;
    public static final int SINK_TICKS = 8;
    public static final int LIFE = 30;
    /** The tallest pillar drawn (blocks). */
    public static final float MAX_HEIGHT = 24f;

    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(DustStepConstruct.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(DustStepConstruct.class, EntityDataSerializers.FLOAT);

    private int age;

    public DustStepConstruct(EntityType<? extends DustStepConstruct> type, Level level) {
        super(type, level);
    }

    /** Raises a pillar of {@code state} from {@code base} (top of the ground) up to {@code footY}. */
    public static DustStepConstruct raise(ServerLevel level, EntityType<DustStepConstruct> type, ServerPlayer owner,
                                          String abilityId, Vec3 base, double footY, BlockState state) {
        DustStepConstruct step = BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId), base, LIFE, c -> {
            c.entityData.set(DATA_STATE, state);
            c.entityData.set(DATA_HEIGHT, clampHeight((float) (footY - base.y)));
        });
        DustCloudVfx.pillarRise(level, base, state);
        return step;
    }

    static float clampHeight(float h) {
        return Float.isFinite(h) ? Math.max(0.1f, Math.min(h, MAX_HEIGHT)) : 1f;
    }

    public BlockState carried() {
        return this.entityData.get(DATA_STATE);
    }

    /** From the base to the foot (blocks). */
    public float height() {
        return clampHeight(this.entityData.get(DATA_HEIGHT));
    }

    /**
     * How much of the pillar stands at {@code t} ticks of its life (0..1): it shoots up over
     * {@link #RISE_TICKS}, stands, and sinks over the last {@link #SINK_TICKS}.
     */
    public static float extent(float t) {
        if (!Float.isFinite(t) || t <= 0f) return 0f;
        if (t < RISE_TICKS) {
            float u = t / RISE_TICKS;
            return 1f - (1f - u) * (1f - u);
        }
        float left = LIFE - t;
        if (left < SINK_TICKS) return Math.max(0f, left / SINK_TICKS);
        return 1f;
    }

    @Override
    protected void constructTick() {
        age++;
        ServerLevel level = (ServerLevel) level();
        Vec3 top = position().add(0, height(), 0);
        if (age == RISE_TICKS) DustCloudVfx.footfall(level, top, carried());
        if (age == LIFE - SINK_TICKS) DustCloudVfx.pillarSink(level, top, carried());
    }

    /** The whole pillar, not just its base, decides whether it is on screen. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, height(), 0).inflate(0.2);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.STONE.defaultBlockState());
        this.entityData.define(DATA_HEIGHT, 1f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        age = Math.max(0, tag.getInt("Age"));
        this.entityData.set(DATA_HEIGHT, clampHeight(tag.getFloat("Height")));
        if (tag.contains("Carried")) {
            this.entityData.set(DATA_STATE, NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),
                    tag.getCompound("Carried")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", age);
        tag.putFloat("Height", height());
        tag.put("Carried", NbtUtils.writeBlockState(carried()));
    }
}
