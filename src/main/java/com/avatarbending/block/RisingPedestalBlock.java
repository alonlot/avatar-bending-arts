package com.avatarbending.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * The sunstone chamber's rising pedestal (Fire spec section 3). Lowered until the Dancing
 * Dragon trial (Task 4) succeeds; raised (and taller) afterward.
 */
public class RisingPedestalBlock extends Block {
    public static final BooleanProperty RAISED = BooleanProperty.create("raised");

    private static final VoxelShape LOWERED = Shapes.box(0.125, 0.0, 0.125, 0.875, 0.5, 0.875);
    private static final VoxelShape RAISED_SHAPE = Shapes.box(0.125, 0.0, 0.125, 0.875, 1.0, 0.875);

    public RisingPedestalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RAISED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RAISED);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, BlockGetter level,
                                         BlockPos pos, CollisionContext context) {
        return state.getValue(RAISED) ? RAISED_SHAPE : LOWERED;
    }
}
