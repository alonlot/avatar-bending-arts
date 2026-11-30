package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.AwakeningDrill;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A training target in Pakku's courtyard (water spec 3: "open ice courtyard with training
 * targets"). Each stands for one scroll posture (0..7 in {@code WaterScrollForm.Posture} order);
 * the drill lights the target of the current figure and the student strikes it.
 */
public class TrainingTargetBlock extends Block {

    public static final IntegerProperty POSTURE = IntegerProperty.create("posture", 0, 7);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public TrainingTargetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POSTURE, 0).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POSTURE, LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            AwakeningDrill.onStrike(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }
}
