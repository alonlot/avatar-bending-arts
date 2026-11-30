package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterSpoutVfx;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * #11: the water spout (a coiling pillar of water under the bender; it lifts them to its capped
 * height and holds them there with the fall cleared, and it follows them as they move) and the
 * maelstrom (a whirlpool on open water that drags every other body toward its eye and batters
 * those at it).
 *
 * <p>The client reads the synced {@link #kind()} and {@link #columnHeight()} to draw the twisting
 * translucent column ({@code WaterBodyRenderer.column}); the server's spray rides on it
 * ({@link WaterSpoutVfx}).
 */
public class WaterSpoutConstruct extends WaterConstruct {
    public enum Kind { SPOUT, MAELSTROM }

    public static final double MAELSTROM_RADIUS = 6.0;
    /** Blocks per tick the bender rises while the pillar is still growing under them. */
    public static final double RISE_SPEED = 0.35;
    private static final int LOOP_PERIOD_TICKS = 30;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(WaterSpoutConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(WaterSpoutConstruct.class, EntityDataSerializers.FLOAT);

    private int maxHeight;
    private double baseY;

    public WaterSpoutConstruct(EntityType<? extends WaterSpoutConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, Kind.SPOUT.ordinal());
        this.entityData.define(DATA_HEIGHT, 0.6f);
    }

    public void setupSpout(int maxHeight, double baseY) {
        this.entityData.set(DATA_KIND, Kind.SPOUT.ordinal());
        this.maxHeight = Math.max(0, Math.min(SpoutMath.MAX_HEIGHT, maxHeight));
        this.baseY = baseY;
        this.entityData.set(DATA_HEIGHT, 0.6f);
    }

    public void setupMaelstrom() { this.entityData.set(DATA_KIND, Kind.MAELSTROM.ordinal()); }

    public Kind kind() {
        return this.entityData.get(DATA_KIND) == Kind.MAELSTROM.ordinal() ? Kind.MAELSTROM : Kind.SPOUT;
    }

    /** The most blocks this spout can raise its bender: {@link SpoutMath#height} of the water counted. */
    public int maxHeight() { return maxHeight; }

    /** The pillar's current height above its base, synced for the renderer. */
    public float columnHeight() { return this.entityData.get(DATA_HEIGHT); }

    /** The pillar is a mesh and spray: a frozen one is not a block of ice. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (kind() == Kind.SPOUT) {
            spoutTick(level, owner);
        } else {
            maelstromTick(level, owner);
        }
    }

    // ---- the spout -----------------------------------------------------------------------------

    private void spoutTick(ServerLevel level, @Nullable ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner.level() != level) {
            collapse();
            return;
        }
        baseY = groundBelow(level, owner, baseY);
        setPos(owner.getX(), baseY, owner.getZ());
        double top = baseY + maxHeight;
        double feet = owner.getY();
        boolean blocked = ceilingAbove(level, owner);
        Vec3 v = owner.getDeltaMovement();
        double vy = feet < top - 0.2 && !blocked ? RISE_SPEED : 0.0;
        owner.setDeltaMovement(v.x, vy, v.z);
        owner.resetFallDistance();
        owner.hurtMarked = true;
        // The pillar always reaches the bender's feet (and never past the cap).
        float column = (float) Math.max(0.6, Math.min(maxHeight + 0.3, feet - baseY + 0.3));
        this.entityData.set(DATA_HEIGHT, column);
        if (tickCount % LOOP_PERIOD_TICKS == 1) {
            WaterSoundCues.playFamily(level, position(), "water_spout", "loop", 0.8f);
        }
    }

    /** The top of the first solid or liquid block under the bender's feet (within reach), else {@code fallback}. */
    private double groundBelow(ServerLevel level, ServerPlayer owner, double fallback) {
        BlockPos.MutableBlockPos p = owner.blockPosition().mutable();
        for (int i = 0; i <= maxHeight + 3; i++) {
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty() || !s.getFluidState().isEmpty()) return p.getY() + 1.0;
            p.move(0, -1, 0);
        }
        return fallback;
    }

    private static boolean ceilingAbove(ServerLevel level, ServerPlayer owner) {
        BlockPos head = BlockPos.containing(owner.getX(), owner.getY() + owner.getBbHeight() + 0.4, owner.getZ());
        return !level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }

    // ---- the maelstrom ---------------------------------------------------------------------------

    private void maelstromTick(ServerLevel level, @Nullable ServerPlayer owner) {
        Vec3 centre = position();
        for (LivingEntity e : Targeting.sphere(level, centre, MAELSTROM_RADIUS, owner)) {
            if (isOwnedBy(e)) continue;
            Vec3 to = centre.subtract(e.getX(), e.getY(), e.getZ());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double dist = flat.length();
            if (dist < 0.05) continue;
            Vec3 inward = flat.scale(1.0 / dist);
            Vec3 tangent = new Vec3(-inward.z, 0, inward.x);
            double pull = SpoutMath.pull(dist, MAELSTROM_RADIUS);
            double swirl = SpoutMath.swirl(dist, MAELSTROM_RADIUS);
            Vec3 push = inward.scale(pull).add(tangent.scale(swirl));
            e.setDeltaMovement(e.getDeltaMovement().add(push));
            e.hurtMarked = true;
            if (tickCount % 10 == 0 && dist < 1.5) e.hurt(damageSource(), iceDamage(2f));
        }
        if (tickCount % LOOP_PERIOD_TICKS == 1) {
            WaterSoundCues.playFamily(level, centre, "water_spout", "loop", 1f);
        }
    }

    // ---- look ----------------------------------------------------------------------------------------

    @Override
    protected VfxSpec vfxSpec() {
        return kind() == Kind.SPOUT
                ? WaterSpoutVfx.spout(position(), columnHeight(), phase(), tickCount)
                : WaterSpoutVfx.maelstrom(position(), MAELSTROM_RADIUS, phase(), tickCount);
    }

    @Override
    protected void onExpire() {
        vfx().play(WaterSpoutVfx.collapse(position(), kind() == Kind.SPOUT ? columnHeight() : 1f, phase()));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_KIND, tag.getInt("Kind") == 1 ? Kind.MAELSTROM.ordinal() : Kind.SPOUT.ordinal());
        maxHeight = Math.max(0, Math.min(SpoutMath.MAX_HEIGHT, tag.getInt("MaxHeight")));
        baseY = tag.getDouble("BaseY");
        this.entityData.set(DATA_HEIGHT, 0.6f);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind().ordinal());
        tag.putInt("MaxHeight", maxHeight);
        tag.putDouble("BaseY", baseY);
    }
}
