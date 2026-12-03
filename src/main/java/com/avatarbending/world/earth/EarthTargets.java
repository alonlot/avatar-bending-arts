package com.avatarbending.world.earth;

import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Earth-specific aiming on top of {@link Targeting}: where the ground is, what can be lifted, what can be clung to. */
public final class EarthTargets {
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    /** A block to lift and the face it comes out of (UP for the ground, the hit face for a wall). */
    public record Source(BlockPos pos, Direction face) {}

    private EarthTargets() {}

    /** The first block with a collision shape at or below {@code from}, at most {@code maxDepth} below; null if none. */
    @Nullable
    public static BlockPos groundBelow(Level level, BlockPos from, int maxDepth) {
        for (int i = 0; i <= maxDepth; i++) {
            BlockPos p = from.below(i);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return p.immutable();
        }
        return null;
    }

    /** The ground block an entity stands on (or hovers over, within {@code maxDepth}). */
    @Nullable
    public static BlockPos groundUnder(Entity e, int maxDepth) {
        return groundBelow(e.level(), BlockPos.containing(e.getX(), e.getY() - 0.2, e.getZ()), maxDepth);
    }

    /** Unit horizontal look vector; the facing direction when looking straight up or down. */
    public static Vec3 horizontalLook(Entity e) {
        Vec3 look = e.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) {
            Direction d = e.getDirection();
            return new Vec3(d.getStepX(), 0, d.getStepZ());
        }
        return flat.normalize();
    }

    /**
     * Ground cells tried, in order, when the look ray finds nothing to lift: (blocks ahead, blocks
     * to the right) of the block underfoot. Straight ahead first, then beside that, then further
     * out, then right beside the feet - never the block the bender stands on.
     */
    private static final int[][] NEAR_FEET = {
            {1, 0}, {2, 0}, {1, 1}, {1, -1}, {2, 1}, {2, -1}, {3, 0}, {0, 1}, {0, -1}, {3, 1}, {3, -1}};

    /**
     * A block to lift out of the earth: the aimed block (with the face that was hit) if the
     * session may bend it, otherwise bendable ground near the feet, in front first (Hung Gar's
     * rising scoop takes the earth before it), coming out of its top face. A level look across
     * flat ground - whose ray meets the ground far out of reach - still finds its rock here, even
     * when the cell straight ahead is unbendable.
     */
    @Nullable
    public static Source bendableSourceHit(ServerPlayer p, EarthEditSession s, double reach) {
        BlockHitResult hit = Targeting.raycastBlock(p, reach);
        if (hit.getType() == HitResult.Type.BLOCK && s.canBend(hit.getBlockPos())) {
            return new Source(hit.getBlockPos().immutable(), hit.getDirection());
        }
        return bendableNearFeet(p, s);
    }

    /** The bendable ground nearest the feet, straight ahead first (no look ray): see {@link #NEAR_FEET}. */
    @Nullable
    public static Source bendableNearFeet(ServerPlayer p, EarthEditSession s) {
        Level level = p.level();
        Direction facing = p.getDirection();
        Direction right = facing.getClockWise();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        for (int[] o : NEAR_FEET) {
            BlockPos column = under.relative(facing, o[0]).relative(right, o[1]);
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos c = column.above(dy);
                if (s.canBend(c) && level.getBlockState(c.above()).isAir()) return new Source(c.immutable(), Direction.UP);
            }
        }
        return null;
    }

    /** {@link #bendableSourceHit} without the face. */
    @Nullable
    public static BlockPos bendableSource(ServerPlayer p, EarthEditSession s, double reach) {
        Source src = bendableSourceHit(p, s, reach);
        return src == null ? null : src.pos();
    }

    /** Up to {@code max} bendable surface blocks (air above) within {@code radius} of the feet, nearest first; never the one underfoot. */
    public static List<BlockPos> bendableSurfaceAround(ServerPlayer p, EarthEditSession s, int radius, int max) {
        Level level = p.level();
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos c = under.offset(dx, dy, dz);
                    if (s.canBend(c) && level.getBlockState(c.above()).isAir()) {
                        found.add(c.immutable());
                        break;
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(c -> c.distSqr(under)));
        return found.size() > max ? new ArrayList<>(found.subList(0, max)) : found;
    }

    /** Solid, non-metal bendable block with no block entity. */
    public static boolean bendableAt(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || level.getBlockEntity(pos) != null) return false;
        if (s.getCollisionShape(level, pos).isEmpty()) return false;
        return EarthBlockTags.canBend(level, pos, s, false);
    }

    /** The side on which a bendable wall touches the entity (feet or head height), or null. */
    @Nullable
    public static Direction adjacentBendableWall(Entity e) {
        double reach = e.getBbWidth() / 2.0 + 0.2;
        for (Direction d : HORIZONTAL) {
            for (double dy : new double[]{0.5, 1.5}) {
                BlockPos p = BlockPos.containing(e.getX() + d.getStepX() * reach, e.getY() + dy,
                        e.getZ() + d.getStepZ() * reach);
                if (bendableAt(e.level(), p)) return d;
            }
        }
        return null;
    }

    public static boolean bendableCeiling(Entity e) {
        return bendableAt(e.level(), BlockPos.containing(e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ()));
    }

    public static boolean onBendableGround(Entity e) {
        return bendableAt(e.level(), BlockPos.containing(e.getX(), e.getY() - 0.2, e.getZ()));
    }
}
