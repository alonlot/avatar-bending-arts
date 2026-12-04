package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.FlyingIsland;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Rock Column's ground shift on a Jing-full release: the flying island. A 3x3 plate of ground with a cone of two
 * smaller layers under it is cut out and heaved 3 blocks up in half a second, carried 10 to 15 blocks along the
 * horizontal aim at 5 blocks a second with everyone standing on it, then dropped; it breaks where it lands. The rules
 * (layout, timing) are {@link FlyingIsland}.
 *
 * <p>World edits follow the base ability: the nine surface blocks are taken through the edit session (journalled, capped,
 * vetoable) so a 3x3 hole shows where the island was cut, and the same blocks are put back once the island has broken
 * (the ground stays whole, like the base shift). Without write access (cap, constructs-only) the island is drawn as
 * phantom rock and the ground is untouched.
 *
 * <p>Riders: every creature standing on the plate when it leaves is held on it, at its own offset kept within the
 * plate, through the lift and the carry (no fall damage on the way). When the island is dropped they are let go from
 * the carry height and take only the ordinary fall from it (3 blocks: none); the island itself shatters on the ground.
 */
final class RockColumnIsland {
    private static final String ABILITY = "avatarbending:rock_column_ground_shift";
    /** Where the plate is cut, blocks ahead of the bender when no creature stands in the line. */
    static final double AHEAD = 4.5;
    /** Creatures within this many blocks of the aim line (from 2 out to 10) are what the island is cut under. */
    static final double AIM_BAND = 3.0;
    /** Half an entity box: the cube is drawn about the box centre. */
    /** Creatures within this many blocks of the nearest one count as the group the plate is centred on. */
    static final double GROUP = 1.6;
    private static final String WEIGHTLESS = "avatarbending_island_rider";
    private static final double HALF_BOX = 0.49;

    private RockColumnIsland() {}

    static void raise(ServerPlayer player, ServerLevel level) {
        Vec3 ahead = EarthTargets.horizontalLook(player);
        Vec3 spot = chooseSpot(player, level, ahead);
        BlockPos centreGround = EarthTargets.groundBelow(level, BlockPos.containing(spot.x, player.getY() + 1.5, spot.z), 6);
        if (centreGround == null) {
            EarthSoundCues.play(level, player.position(), "rock_column", "windup", 0.5f, 0.6f);
            return;
        }
        double carry = FlyingIsland.carryBlocks(EarthCastContext.range(player, FlyingIsland.DEFAULT_CARRY));
        Vec3 origin = new Vec3(centreGround.getX() + 0.5, centreGround.getY() + 1.0, centreGround.getZ() + 0.5);
        AnimationSync.broadcastPhase(player, RockColumnGroundShift.ISLAND_BINDING, AnimationPhase.RELEASE);
        AnimationSync.noteVfxEmitted(player);
        EarthSoundCues.play(level, player.position(), "rock_column", "windup", 1.0f, 0.7f);
        EarthParticles.ring(level, origin.add(0, 0.05, 0), level.getBlockState(centreGround), 2.2, 16);
        EarthScheduler.schedule(level, FlyingIsland.HEAVE_TICKS, () -> cut(player, level, origin, centreGround, ahead, carry));
    }

    /** Aim: the nearest creature in the aim band 2..10 blocks out, else {@link #AHEAD} blocks along the look. */
    private static Vec3 chooseSpot(ServerPlayer player, ServerLevel level, Vec3 ahead) {
        Vec3 from = player.position();
        LivingEntity best = null;
        double bestAlong = 1.0E9;
        AABB box = player.getBoundingBox().expandTowards(ahead.scale(10.0)).inflate(AIM_BAND, 1.5, AIM_BAND);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator())) {
            Vec3 rel = e.position().subtract(from);
            double along = rel.x * ahead.x + rel.z * ahead.z;
            double across = Math.abs(rel.x * ahead.z - rel.z * ahead.x);
            if (along >= 2.0 && along <= 10.0 && across <= AIM_BAND && along < bestAlong) {
                best = e;
                bestAlong = along;
            }
        }
        if (best == null) return from.add(ahead.scale(AHEAD));
        // everyone standing together with it: the plate is cut under the group's centre
        double sx = 0, sz = 0;
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, best.getBoundingBox().inflate(GROUP, 1.0, GROUP),
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            sx += e.getX();
            sz += e.getZ();
            n++;
        }
        return new Vec3(sx / n, best.getY(), sz / n);
    }

    private record Piece(EarthBlockConstruct cube, FlyingIsland.Cube at) {}

    private record Cell(BlockPos pos, BlockState state, boolean taken) {}

    private static void cut(ServerPlayer player, ServerLevel level, Vec3 origin,
                            BlockPos centreGround, Vec3 dir, double carry) {
        if (!player.isAlive()) return;
        EarthEditSession session = EarthWorldEdit.begin(level, player, ABILITY, 40);
        // the nine surface cells of the plate; cells off the centre's level by more than a block are left in the ground
        List<Cell> cells = new ArrayList<>();
        BlockState topState = level.getBlockState(centreGround);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos g = EarthTargets.groundBelow(level, new BlockPos(centreGround.getX() + dx, centreGround.getY() + 2,
                        centreGround.getZ() + dz), 4);
                if (g == null || Math.abs(g.getY() - centreGround.getY()) > 1) {
                    cells.add(new Cell(centreGround.offset(dx, 0, dz), topState, false));
                    continue;
                }
                EarthEditSession.Take take = session.take(g, Direction.UP);
                cells.add(new Cell(g, take.state().isAir() ? topState : take.state(), take.construct() && !take.phantom()));
            }
        }
        BlockState coneState = level.getBlockState(centreGround.below());
        if (coneState.isAir() || coneState.getCollisionShape(level, centreGround.below()).isEmpty()) coneState = topState;
        List<Piece> pieces = new ArrayList<>();
        int topIndex = 0;
        for (FlyingIsland.Cube c : FlyingIsland.layout()) {
            BlockState state = c.layer() == 0 ? cells.get(topIndex++).state() : coneState;
            EarthBlockConstruct cube = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player,
                    origin.add(c.x(), c.y() - HALF_BOX, c.z()), state, ABILITY, 400);
            cube.phantom().rise(1, 0.0).delayRise(100000).drawScale((float) (c.size() / 0.98));
            pieces.add(new Piece(cube, c));
        }
        List<LivingEntity> riders = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin.x - 1.5, origin.y - 1.0, origin.z - 1.5, origin.x + 1.5, origin.y + 1.2, origin.z + 1.5),
                e -> e.isAlive() && !e.isSpectator()));
        for (LivingEntity r : riders) {
            if (!r.isNoGravity()) { // held on the plate: no gravity tug between the carry's ticks (given back at the drop)
                r.setNoGravity(true);
                r.addTag(WEIGHTLESS);
            }
        }
        EarthSoundCues.play(level, origin, "rock_column", "impact", 1.0f, 0.6f);
        RockColumnVfx.eruptShake(player, ABILITY, origin, 3);
        EarthParticles.ring(level, origin.add(0, 0.1, 0), topState, 1.8, 16);
        EarthParticles.chips(level, origin.add(0, 0.2, 0), topState, 20, 0.35);
        int carryTicks = FlyingIsland.carryTicks(carry);
        step(level, player, session, pieces, riders, cells, origin, origin, dir, topState, coneState, 1, carryTicks);
    }

    /** Tick {@code n} of the flight (1-based): lift for LIFT_TICKS, then carry, then the drop. */
    private static void step(ServerLevel level, ServerPlayer player, EarthEditSession session, List<Piece> pieces,
                             List<LivingEntity> riders, List<Cell> cells, Vec3 origin, Vec3 prevTop, Vec3 dir,
                             BlockState topState, BlockState coneState, int n, int carryTicks) {
        EarthScheduler.schedule(level, 1, () -> {
            int lift = Math.min(n, FlyingIsland.LIFT_TICKS);
            int flown = Math.max(0, n - FlyingIsland.LIFT_TICKS);
            Vec3 top = origin.add(dir.scale(FlyingIsland.carried(flown))).add(0, FlyingIsland.liftHeight(lift), 0);
            if (flown > 0 && (flown > carryTicks || blocked(level, top))) {
                drop(level, player, session, pieces, riders, cells, prevTop, topState);
                return;
            }
            for (Piece p : pieces) {
                if (p.cube().isRemoved()) continue;
                p.cube().setPos(top.x + p.at().x(), top.y + p.at().y() - HALF_BOX, top.z + p.at().z());
            }
            for (LivingEntity r : riders) {
                if (!r.isAlive()) continue;
                double rx = FlyingIsland.clampOffset(r.getX() - prevTop.x);
                double rz = FlyingIsland.clampOffset(r.getZ() - prevTop.z);
                r.fallDistance = 0f;
                r.teleportTo(top.x + rx, top.y, top.z + rz);
                Vec3 m = r.getDeltaMovement();
                r.setDeltaMovement(m.x, 0, m.z);
                r.setOnGround(true);
                r.hurtMarked = true;
            }
            underside(level, top, topState, coneState, n);
            if (n == 1 + FlyingIsland.LIFT_TICKS) EarthSoundCues.play(level, top, "rock_column", "loop", 1.0f, 0.7f);
            step(level, player, session, pieces, riders, cells, origin, top, dir, topState, coneState, n + 1, carryTicks);
        });
    }

    /** True when the plate (or the heads of its riders) would run into solid blocks. */
    private static boolean blocked(ServerLevel level, Vec3 top) {
        AABB box = new AABB(top.x - 1.4, top.y - 0.9, top.z - 1.4, top.x + 1.4, top.y + 2.0, top.z + 1.4);
        return level.getBlockCollisions(null, box).iterator().hasNext();
    }

    /** Chips and dust falling from the underside while the island rises and travels. */
    private static void underside(ServerLevel level, Vec3 top, BlockState topState, BlockState coneState, int n) {
        double drop = FlyingIsland.depth();
        if (n <= FlyingIsland.LIFT_TICKS) {
            EarthParticles.dust(level, top.add(0, -1.0, 0), topState, 4, 1.4);
            EarthParticles.crumble(level, top.add(0, -drop + 0.3, 0), coneState, 4);
        } else {
            EarthParticles.crumble(level, top.add(0, -drop + 0.2, 0), coneState, 2);
            if ((n & 1) == 0) EarthParticles.dust(level, top.add(0, -1.4, 0), coneState, 2, 1.0);
        }
    }

    private static void drop(ServerLevel level, ServerPlayer player, EarthEditSession session, List<Piece> pieces,
                             List<LivingEntity> riders, List<Cell> cells, Vec3 top, BlockState topState) {
        for (LivingEntity r : riders) {
            if (r.getTags().contains(WEIGHTLESS)) {
                r.removeTag(WEIGHTLESS);
                r.setNoGravity(false);
            }
            if (!r.isAlive()) continue;
            r.setOnGround(false);
            r.fallDistance = 0f; // the fall that counts is the one from here
        }
        for (Piece p : pieces) if (!p.cube().isRemoved()) p.cube().fall();
        EarthSoundCues.play(level, top, "rock_column", "windup", 0.8f, 0.6f);
        EarthScheduler.schedule(level, FlyingIsland.DROP_TICKS, () -> {
            EarthSoundCues.play(level, top.add(0, -3.0, 0), "rock_column", "impact", 1.0f, 0.55f);
            for (Piece p : pieces) if (!p.cube().isRemoved()) p.cube().crumble();
            // the cut ground is put back: the island has broken, the field is whole again
            for (Cell c : cells) {
                if (c.taken() && session.isPlaceable(c.pos())) session.place(c.pos(), c.state(), Direction.UP);
            }
            session.close();
        });
    }
}
