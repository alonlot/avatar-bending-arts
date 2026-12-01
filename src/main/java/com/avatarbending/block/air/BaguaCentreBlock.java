package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The centre stone of a Bagua Circle courtyard (spec 4: canon at the Northern Air Temple, "for
 * circle-walking practice"). Right-click, then walk the ring (2..6 blocks out) around it; laps are
 * counted by net angle, so reversing direction is allowed but shuffling is not circle walking.
 */
public class BaguaCentreBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public BaguaCentreBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, TrialKind.BAGUA_CIRCLE, pos);
        return InteractionResult.CONSUME;
    }
}
