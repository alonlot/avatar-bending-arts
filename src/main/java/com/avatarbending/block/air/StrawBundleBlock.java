package com.avatarbending.block.air;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tall narrow bundle of straw ringing the exercise fire (spec 4). BURNING is the exercise's
 * failure state; it never places fire blocks or spreads (air's world edits are limited by
 * ruling R-WORLD) and burns itself out after BURN_TICKS.
 */
public class StrawBundleBlock extends Block {
    public static final BooleanProperty BURNING = BooleanProperty.create("burning");
    public static final int BURN_TICKS = 100;
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public StrawBundleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BURNING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BURNING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public static void ignite(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(BURNING, true), 3);
        level.scheduleTick(pos, state.getBlock(), BURN_TICKS);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                12, 0.15, 0.3, 0.15, 0.01);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(BURNING)) level.setBlock(pos, state.setValue(BURNING, false), 3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BURNING)) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.02, 0);
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.04, 0);
        }
    }
}
