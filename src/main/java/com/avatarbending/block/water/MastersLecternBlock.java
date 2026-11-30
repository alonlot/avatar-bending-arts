package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.AwakeningDrill;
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
 * The master's lectern in Pakku's school (deviation D10 / ruling P-3: the master is a block that
 * speaks in chat, not an NPC). A non-bender who uses it begins the awakening drill; a
 * bloodbender is refused; a water bender hears the master's dialogue.
 */
public class MastersLecternBlock extends WaterFacingBlock {

    public MastersLecternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            AwakeningDrill.onLecternUsed(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    /** The drill's beat. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        AwakeningDrill.onBeat(level, pos);
    }
}
