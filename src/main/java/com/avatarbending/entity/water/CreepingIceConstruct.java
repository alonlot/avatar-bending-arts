package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.IcePrisonVfx;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.IcePrisonRules;
import com.avatarbending.core.water.IceShardRules;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.primitive.BlockEditBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Ice that travels along the ground (#8 Ice Prison). Canon: <i>creeping ice</i>, <i>ice line</i>.
 * <ul>
 *   <li>{@link Kind#CREEP} (L): a frost line racing {@value IcePrisonRules#CREEP_SPEED} blocks a tick
 *       across the ground toward the target, freezing every water surface it crosses into real ice;
 *       on reaching the target it locks the feet - shackles of real ice on the four sides of the feet
 *       block (short-lived) and a crippling slow. A wall stops it.</li>
 *   <li>{@link Kind#LINE} (shift): Unalaq's ice line - one twisting column of real ice rises every
 *       {@value IcePrisonRules#LINE_TICKS_PER_COLUMN} ticks along the line, 2 and 3 blocks tall in
 *       turn; a creature standing where a column rises is struck and thrown.</li>
 * </ul>
 * Always ICE and drawn as frost particles ({@link IcePrisonVfx#creep}), never as a block.
 */
public class CreepingIceConstruct extends WaterConstruct {
    public enum Kind { CREEP, LINE }

    private static final String FAMILY = "ice_prison";
    /** A creeping-ice shard row stands this long (1.5 s). */
    private static final int ROW_TICKS = 30;
    /** The lock ring stands this far from the target's feet. */
    private static final double RING_RADIUS = 1.65;

    private Kind kind = Kind.CREEP;
    private Vec3 heading = new Vec3(0, 0, 1);
    private double travelled;
    private double range = IcePrisonRules.CREEP_RANGE;
    @Nullable private UUID target;
    private int columns;
    @Nullable private BlockPos lastCell;

    public CreepingIceConstruct(EntityType<? extends CreepingIceConstruct> type, Level level) {
        super(type, level);
    }

    /** Kind, horizontal heading, how far it may go, and (CREEP) the creature it hunts. */
    public void setup(Kind kind, Vec3 heading, double range, @Nullable LivingEntity target) {
        this.kind = kind == null ? Kind.CREEP : kind;
        Vec3 flat = heading == null ? Vec3.ZERO : new Vec3(heading.x, 0, heading.z);
        this.heading = flat.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : flat.normalize();
        this.range = Double.isFinite(range) ? Math.max(1, Math.min(32, range)) : IcePrisonRules.CREEP_RANGE;
        this.target = target == null ? null : target.getUUID();
    }

    public Kind kind() { return kind; }

    public int columns() { return columns; }

    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (kind == Kind.LINE) {
            if (tickCount % IcePrisonRules.LINE_TICKS_PER_COLUMN != 0) return;
            if (!advance(level, 1.0) || columns >= IcePrisonRules.LINE_LENGTH) {
                discard();
                return;
            }
            raiseColumn(level, owner);
            return;
        }
        LivingEntity hunted = hunted(level);
        if (hunted != null) {
            Vec3 to = hunted.position().subtract(position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            if (flat.lengthSqr() < 0.8 * 0.8) {
                lock(level, owner, hunted);
                discard();
                return;
            }
            heading = flat.normalize();
        }
        if (travelled >= range || !advance(level, IcePrisonRules.CREEP_SPEED)) {
            vfx().play(IcePrisonVfx.creepEnd(position()));
            discard();
            return;
        }
        BlockPos cell = blockPosition();
        if (!cell.equals(lastCell)) {
            lastCell = cell;
            // A short row of pointed shards stands where the ice has just passed, so the path reads as spikes racing on.
            IceShardsConstruct.spawn(level, owner, abilityId(), IceShardRules.Kind.ROW, position(), 0,
                    Math.atan2(heading.z, heading.x), ROW_TICKS);
            PhaseChangeRules.Freeze freeze = WaterCast.freezeOf(owner);
            BlockEditBudget budget = WaterWorldEdit.budget(2);
            for (BlockPos p : new BlockPos[] {cell, cell.below()}) {
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.WATER) && s.getFluidState().isSource() && level.getBlockState(p.above()).isAir()) {
                    WaterWorldEdit.freeze(level, owner, p, Direction.UP, budget, freeze);
                }
            }
        }
        if (tickCount % 6 == 1) WaterSoundCues.play(level, position(), WaterSoundCues.Cue.CREEPING_ICE, 0.6f);
        if (tickCount % 40 == 1) WaterSoundCues.playFamily(level, position(), FAMILY, "loop", 0.4f);
    }

    @Nullable
    private LivingEntity hunted(ServerLevel level) {
        if (target == null) return null;
        Entity e = level.getEntity(target);
        return e instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /**
     * Moves {@code step} along the heading, hugging the ground: it climbs a one-block step and drops
     * down a one-block ledge; a taller wall (or a drop into the void) stops it.
     */
    private boolean advance(ServerLevel level, double step) {
        Vec3 next = position().add(heading.scale(step));
        BlockPos cell = BlockPos.containing(next);
        Integer y = groundAt(level, cell);
        if (y == null) return false;
        setPos(next.x, y, next.z);
        travelled += step;
        return true;
    }

    /** The y the ice sits at in this column: the top of the ground (water counts as ground), within one block up or down. */
    @Nullable
    private Integer groundAt(ServerLevel level, BlockPos cell) {
        for (int dy : new int[] {0, 1, -1}) {
            BlockPos p = cell.offset(0, dy, 0);
            boolean open = passable(level, p) && !level.getBlockState(p).is(Blocks.WATER);
            BlockState below = level.getBlockState(p.below());
            boolean floor = !passable(level, p.below()) || below.is(Blocks.WATER);
            if (open && floor) return p.getY();
            if (dy == 0 && level.getBlockState(p).is(Blocks.WATER) && passable(level, p.above())) return p.getY() + 1;
        }
        return null;
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private void lock(ServerLevel level, ServerPlayer owner, LivingEntity victim) {
        PhaseChangeRules.Freeze freeze = WaterCast.freezeOf(owner);
        BlockPos feet = victim.blockPosition();
        BlockEditBudget budget = WaterWorldEdit.budget(4);
        for (IcePrisonRules.Offset o : IcePrisonRules.shackles()) {
            BlockPos p = feet.offset(o.dx(), o.dy(), o.dz());
            if (occupied(level, p)) continue;
            WaterWorldEdit.placeIce(level, owner, p, Direction.UP, budget, freeze, false, IcePrisonRules.SHACKLE_ICE_TICKS);
        }
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, IcePrisonRules.LOCK_TICKS, 6));
        victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), victim.getTicksRequiredToFreeze()));
        victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
        victim.hurtMarked = true;
        Vec3 at = Vec3.atBottomCenterOf(feet);
        vfx().play(IcePrisonVfx.lock(at));
        // ...and a ring of tall shards leans in round the target.
        IceShardsConstruct.spawn(level, owner, abilityId(), IceShardRules.Kind.RING, at, RING_RADIUS,
                0, IcePrisonRules.SHACKLE_ICE_TICKS);
        WaterSoundCues.play(level, at, WaterSoundCues.Cue.ICE_FREEZE, 0.9f);
        WaterSoundCues.playFamily(level, at, FAMILY, "impact", 0.9f);
    }

    private void raiseColumn(ServerLevel level, ServerPlayer owner) {
        BlockPos base = blockPosition();
        int height = IcePrisonRules.lineHeight(columns);
        PhaseChangeRules.Freeze freeze = WaterCast.freezeOf(owner);
        BlockEditBudget budget = WaterWorldEdit.budget(height);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(base).expandTowards(0, height - 1, 0),
                e -> e.isAlive() && !isOwnedBy(e) && !e.isSpectator())) {
            if (damageOnce(e, IcePrisonRules.LINE_DAMAGE, damageSource())) {
                Vec3 side = new Vec3(-heading.z, 0, heading.x);
                if (side.dot(e.position().subtract(position())) < 0) side = side.reverse();
                e.setDeltaMovement(side.scale(0.6).add(0, IcePrisonRules.LINE_THROW, 0));
                e.hurtMarked = true;
            }
        }
        int placed = 0;
        for (int y = 0; y < height; y++) {
            BlockPos p = base.above(y);
            if (occupied(level, p)) break;
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && !s.is(Blocks.WATER)) break;
            if (!WaterWorldEdit.placeIce(level, owner, p, Direction.UP, budget, freeze, false, WaterWorldEdit.NO_CAP)) break;
            placed++;
        }
        columns++;
        if (placed > 0) {
            vfx().play(IcePrisonVfx.column(Vec3.atBottomCenterOf(base), placed, columns));
            // A pointed crystal cap over the column: the line reads as spikes, not as posts.
            int melt = Math.max(60, Math.min(6000, WaterWorldEdit.meltDelay(WaterWorldEdit.temperatureAt(level, base), false,
                    freeze, WaterWorldEdit.NO_CAP)));
            IceShardsConstruct.spawn(level, owner, abilityId(), IceShardRules.Kind.COLUMN, Vec3.atBottomCenterOf(base),
                    placed, 0, melt);
            WaterSoundCues.play(level, Vec3.atCenterOf(base), WaterSoundCues.Cue.ICE_FREEZE, 0.6f);
        }
    }

    private static boolean occupied(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty();
    }

    @Override
    protected VfxSpec vfxSpec() {
        return IcePrisonVfx.creep(position(), heading, kind == Kind.LINE);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.LINE : Kind.CREEP;
        double hx = tag.getDouble("HX"), hz = tag.getDouble("HZ");
        Vec3 h = new Vec3(Double.isFinite(hx) ? hx : 0, 0, Double.isFinite(hz) ? hz : 1);
        heading = h.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : h.normalize();
        double t = tag.getDouble("Travelled");
        travelled = Double.isFinite(t) ? Math.max(0, t) : 0;
        double r = tag.getDouble("Range");
        range = Double.isFinite(r) && r > 0 ? Math.min(32, r) : IcePrisonRules.CREEP_RANGE;
        columns = Math.max(0, Math.min(IcePrisonRules.LINE_LENGTH, tag.getInt("Columns")));
        target = tag.hasUUID("Target") ? tag.getUUID("Target") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        tag.putDouble("HX", heading.x);
        tag.putDouble("HZ", heading.z);
        tag.putDouble("Travelled", travelled);
        tag.putDouble("Range", range);
        tag.putInt("Columns", columns);
        if (target != null) tag.putUUID("Target", target);
    }
}
