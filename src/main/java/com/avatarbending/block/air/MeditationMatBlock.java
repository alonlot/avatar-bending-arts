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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A meditation mat (spec 4 stage 2 "meditation durations"; spec 2 "cleared by meditating").
 * Right-click and stay still. ZEPHYR marks the mats of the Hanging Temple's Zephyr Yard, whose
 * constant hum "makes it a good meditation spot" (spec 5): attachment falls twice as fast there.
 */
public class MeditationMatBlock extends Block {
    public static final BooleanProperty ZEPHYR = BooleanProperty.create("zephyr");
    public static final float ZEPHYR_RELIEF = 2f;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public MeditationMatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ZEPHYR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ZEPHYR);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, TrialKind.MEDITATION, pos, state.getValue(ZEPHYR) ? ZEPHYR_RELIEF : 1f);
        return InteractionResult.CONSUME;
    }
}
