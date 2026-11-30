package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.HealingHutTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The head of a healing-hut mannequin. Using it begins the master trial part one (water spec
 * 2.2) over the chi-path nodes carved below it; its scheduled tick enforces the timer.
 */
public class ChiPathMannequinBlock extends WaterFacingBlock {

    public ChiPathMannequinBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            HealingHutTrial.onMannequinUsed(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        HealingHutTrial.onMannequinTick(level, pos);
    }
}
