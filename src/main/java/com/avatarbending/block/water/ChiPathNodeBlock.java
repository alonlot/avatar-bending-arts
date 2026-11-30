package com.avatarbending.block.water;

import com.avatarbending.worldgen.water.HealingHutTrial;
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
 * One node of a chi path carved into a healing-hut mannequin (water spec section 3: "mannequins
 * with human chi paths carved into them ... custom blocks with glowing line textures").
 * {@code step} orders the route; {@code branch} marks a dead-end offshoot that fails the trial;
 * {@code lit} glows as the student's water traces the path.
 */
public class ChiPathNodeBlock extends Block {

    public static final int MAX_STEPS = 12;
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, MAX_STEPS - 1);
    public static final BooleanProperty BRANCH = BooleanProperty.create("branch");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public ChiPathNodeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STEP, 0).setValue(BRANCH, false)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STEP, BRANCH, LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            HealingHutTrial.onNodeTouched(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }
}
