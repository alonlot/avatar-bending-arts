package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.SpiritOasisRite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
 * The offering stone beneath the Spirit Oasis moon gate (water spec 2.2 / 6: "the tribe makes
 * an offering to the spirits ... by placing food and objects beneath the oasis gate"). Using it
 * with an item in hand on a full-moon night makes the offering.
 */
public class MoonGateThresholdBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public MoonGateThresholdBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            SpiritOasisRite.onOffering(serverLevel, pos, serverPlayer, serverPlayer.getItemInHand(hand));
        }
        return InteractionResult.CONSUME;
    }
}
