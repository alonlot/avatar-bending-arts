package com.avatarbending.entity.earth;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthBlockTags;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.LavabendingBlocks;
import com.avatarbending.world.earth.LavabendingVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The lava disc (earth spec #14, canon Ghazan's flung lava): a heavy glob of molten rock (the class keeps
 * the disc's name) lobbed along the aim at {@link LavabendingRules#DISC_SPEED} blocks a tick that arcs under
 * {@link LavabendingRules#GLOB_GRAVITY}, out to {@link LavabendingRules#DISC_RANGE}. It burns through up to {@link LavabendingRules#PIERCE_LIMIT}
 * blocks of the {@code lava_disc_burnable} tag (journalled edits through {@link EarthEditSession};
 * protection and mobGriefing respected; the burnable blocks right beside each one across the flight go
 * with it, so the hole is as wide as the disc), stops and splashes on any other block (netherite always),
 * and on a creature deals damage and sets it alight and splashes. It never drops items. Its look is
 * {@link LavabendingVfx}.
 */
public class LavaDiscConstruct extends BendingConstruct implements LavaConstruct {
    private static final int STEPS = 3;

    private Vec3 dir = new Vec3(0, 0, 1);
    /** Velocity in blocks per tick: along the aim at first, then pulled down by {@link LavabendingRules#GLOB_GRAVITY}. */
    private Vec3 vel = new Vec3(0, 0, LavabendingRules.DISC_SPEED);
    private float damage = LavabendingRules.DISC_DAMAGE;
    private int pierced;
    private String abilityPath = LavabendingRules.FAMILY;
    /** The anchored look (the tumbling lava glob and its drips); started on the first tick, stopped on any removal. */
    private VfxHandle flight;

    public LavaDiscConstruct(EntityType<? extends LavaDiscConstruct> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static LavaDiscConstruct fling(ServerLevel level, EntityType<LavaDiscConstruct> type, ServerPlayer owner,
                                          String abilityId, Vec3 from, Vec3 aim, float damage) {
        return BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId), from,
                LavabendingRules.discLifeTicks() + 1, c -> {
                    c.dir = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
                    c.vel = c.dir.scale(LavabendingRules.DISC_SPEED).add(0, LavabendingRules.GLOB_LOFT, 0);
                    c.damage = damage;
                    c.abilityPath = abilityId;
                });
    }

    /** Blocks this disc has burned through so far. */
    public int pierced() { return pierced; }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        if (flight == null) flight = vfx().startAnchored(LavabendingVfx.discFlight(dir));
        Vec3 start = position();
        vel = vel.add(0, -LavabendingRules.GLOB_GRAVITY, 0);
        dir = vel.normalize();
        Vec3 step = vel.scale(1.0 / STEPS);
        BlockPos lastCell = null;
        Vec3 p = start;
        for (int i = 0; i < STEPS; i++) {
            Vec3 before = p;
            p = p.add(step);
            BlockPos cell = BlockPos.containing(p);
            if (!cell.equals(lastCell)) {
                lastCell = cell;
                if (blockedAt(level, cell)) {
                    LavabendingVfx.Face face = LavabendingVfx.faceHit(before, dir, cell);
                    splash(level, face.point(), face.normal());
                    return;
                }
            }
            if (hitCreature(level, p)) return;
        }
        setPos(p.x, p.y, p.z);
    }

    /** True if the disc ends at {@code cell}; burns through it when it can. */
    private boolean blockedAt(ServerLevel level, BlockPos cell) {
        BlockState state = level.getBlockState(cell);
        if (state.isAir()) return false;
        boolean burnable = LavabendingBlocks.burnable(state);
        if (!burnable && state.getCollisionShape(level, cell).isEmpty()) return false; // grass, torches, water
        boolean platinum = state.is(EarthBlockTags.PLATINUM);
        boolean mayBurn = !platinum && burnable && pierced < LavabendingRules.PIERCE_LIMIT && burn(level, cell);
        if (LavabendingRules.discStops(burnable, platinum, pierced, mayBurn)) return true;
        pierced++;
        return false;
    }

    /**
     * Burns {@code cell} and, since the disc is a blade about two blocks wide, the burnable blocks right
     * beside it across its flight (above, below and to the sides), so the wall is left with a hole you can
     * see and not a pin prick. The neighbours are not counted against the pierce limit; each still goes
     * through protection, mobGriefing and the journal.
     */
    private boolean burn(ServerLevel level, BlockPos cell) {
        ServerPlayer owner = owner();
        if (owner == null) return false;
        List<BlockPos> burned = new ArrayList<>();
        try (EarthEditSession s = EarthWorldEdit.begin(level, owner, abilityPath, 8)) {
            if (s.burnAway(cell, Direction.UP) != EarthEditSession.Outcome.EDITED) return false;
            burned.add(cell);
            for (BlockPos side : bladeNeighbours(cell)) {
                BlockState st = level.getBlockState(side);
                if (st.isAir() || !LavabendingBlocks.burnable(st) || st.is(EarthBlockTags.PLATINUM)) continue;
                if (s.burnAway(side, Direction.UP) == EarthEditSession.Outcome.EDITED) burned.add(side);
            }
        }
        for (BlockPos b : burned) {
            List<Direction> solid = new ArrayList<>();
            for (Direction d : Direction.values()) {
                BlockPos n = b.relative(d);
                if (burned.contains(n)) continue;
                BlockState st = level.getBlockState(n);
                if (!st.isAir() && !st.getCollisionShape(level, n).isEmpty()) solid.add(d);
            }
            LavabendingVfx.burn(level, b, dir, solid);
        }
        EarthSoundCues.play(level, Vec3.atCenterOf(cell), "lavabending", "impact", 0.6f, 1.2f);
        return true;
    }

    /** The four cells next to {@code cell} across the disc's flight (the plane normal to its dominant axis). */
    private List<BlockPos> bladeNeighbours(BlockPos cell) {
        Direction.Axis main = Direction.getNearest(dir.x, dir.y, dir.z).getAxis();
        List<BlockPos> out = new ArrayList<>(4);
        for (Direction d : Direction.values()) {
            if (d.getAxis() != main) out.add(cell.relative(d));
        }
        return out;
    }

    private boolean hitCreature(ServerLevel level, Vec3 at) {
        AABB box = new AABB(at, at).inflate(0.55);
        List<LivingEntity> in = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e));
        if (in.isEmpty()) return false;
        LivingEntity target = in.get(0);
        if (damageOnce(target, damage, EarthDamage.projectile(level, this, owner()))) {
            target.setSecondsOnFire(LavabendingRules.DISC_FIRE_SECONDS);
        }
        splash(level, at, null);
        return true;
    }

    private void splash(ServerLevel level, Vec3 at, Vec3 normal) {
        LavabendingVfx.discImpact(level, at, normal);
        EarthSoundCues.play(level, at, "lavabending", "impact", 0.9f, 1.0f);
        discard();
    }

    @Override
    protected void onExpire() {
        if (level() instanceof ServerLevel level) LavabendingVfx.discImpact(level, position(), null);
    }

    @Override
    public void coolNow(ServerPlayer cooler) {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) LavabendingVfx.cool(level, position());
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (flight != null) flight.stop();
        super.remove(reason);
    }

    @Override
    public double distanceTo(Vec3 point) {
        return position().distanceTo(point);
    }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }
}
