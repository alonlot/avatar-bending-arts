package com.avatarbending.block.water;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The two ends of an ice-dodging lane (water spec 6): a carved bone post on an ice footing with a
 * banner (blue for the start, white for the finish). Unbreakable fixtures placed beside the
 * Southern Water Tribe village's iceberg lane; {@link com.avatarbending.culture.water.IceDodgingRuns}
 * looks for them around a passing boat.
 */
public class IceDodgingMarkerBlock extends Block {
    public enum Kind { START, FINISH }

    private static final VoxelShape SHAPE = Block.box(1, 0, 4, 15, 16, 12);

    private final Kind kind;

    public IceDodgingMarkerBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }
}
