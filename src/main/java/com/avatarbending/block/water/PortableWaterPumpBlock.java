package com.avatarbending.block.water;

import com.avatarbending.item.water.GearSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The portable water pump (water spec 5): a Roku-era anti-firebender device that suppresses
 * fire in a radius. Always on (ruling B-14, no redstone): every {@link #PULSE_TICKS} it removes
 * every fire block within {@link #RADIUS} (spherical) and puts out burning entities there.
 *
 * <p>World edit rules (master 5.4, ruling B-14): this is a placed device, not bending, so there is
 * no player actor and no break event is posted. It only ever removes {@link BaseFireBlock}s, never
 * a block with a block entity (a lit campfire stays lit), and removing fire drops nothing.
 */
public class PortableWaterPumpBlock extends HorizontalDirectionalBlock {
    public static final int RADIUS = 6;
    public static final int PULSE_TICKS = 20;

    /** Skid, barrel and the handle post: a barrel-sized shape, not a full cube. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15),
            Block.box(3, 2, 3, 13, 13, 13),
            Block.box(6.5, 13, 6.5, 9.5, 16, 9.5));

    public PortableWaterPumpBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The spout turns toward the player who sets it down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) level.scheduleTick(pos, this, PULSE_TICKS);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int suppressed = suppress(level, pos);
        if (suppressed > 0) {
            Direction d = state.getValue(FACING);
            level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5 + d.getStepX() * 0.7, pos.getY() + 0.75,
                    pos.getZ() + 0.5 + d.getStepZ() * 0.7, 30, 0.5, 0.3, 0.5, 0.2);
            GearSounds.play(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    GearSounds.PUMP_SPRAY, 0.8f, 1.0f);
        }
        level.scheduleTick(pos, this, PULSE_TICKS);
    }

    /** Always on: a fine spray drifts from the spout (client only, every frame tick). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction d = state.getValue(FACING);
        double x = pos.getX() + 0.5 + d.getStepX() * 0.62;
        double y = pos.getY() + 0.62;
        double z = pos.getZ() + 0.5 + d.getStepZ() * 0.62;
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.SPLASH, x + (random.nextDouble() - 0.5) * 0.15, y,
                    z + (random.nextDouble() - 0.5) * 0.15, d.getStepX() * 0.15, 0.1, d.getStepZ() * 0.15);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.FALLING_WATER, x, y - 0.05, z, 0, 0, 0);
        }
    }

    /**
     * Puts out every fire within {@link #RADIUS} of the pump: removes fire blocks (no break event,
     * no drops, never a block with a block entity) and extinguishes burning entities. Returns how
     * many fires it put out.
     */
    public static int suppress(ServerLevel level, BlockPos pump) {
        int count = 0;
        int r2 = RADIUS * RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pump.offset(-RADIUS, -RADIUS, -RADIUS), pump.offset(RADIUS, RADIUS, RADIUS))) {
            if (p.distSqr(pump) > r2) continue;
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof BaseFireBlock && !s.hasBlockEntity()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5,
                        6, 0.25, 0.15, 0.25, 0.01);
                count++;
            }
        }
        double cx = pump.getX() + 0.5, cy = pump.getY() + 0.5, cz = pump.getZ() + 0.5;
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(pump).inflate(RADIUS), Entity::isOnFire)) {
            if (e.distanceToSqr(cx, cy, cz) > r2) continue;
            e.clearFire();
            count++;
        }
        return count;
    }
}
