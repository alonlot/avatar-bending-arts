package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The pipe ring set in an airbending door's face (spec 5). MASTER_ONLY marks the sanctuary
 * door ("in the Northern temple only a master airbender could open the sanctum door").
 * Ruling R-MANUALDOOR: an airbender may also drive it by hand-bending into the pipes at a real
 * chi cost; Plan 4B's sustained Air Blast is the intended, faster route.
 */
public class AirDoorLockBlock extends BaseEntityBlock {
    public static final BooleanProperty MASTER_ONLY = BooleanProperty.create("master_only");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final float MANUAL_CHI = 8f;

    public AirDoorLockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MASTER_ONLY, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(MASTER_ONLY, FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AirDoorLockBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, AirBlockEntities.AIR_DOOR_LOCK.get(), AirDoorLockBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (!AirAccess.isAirbender(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.air_door.silent"), true);
            return InteractionResult.CONSUME;
        }
        boolean paid = AirAccess.bender(sp).map(s -> s.chi().spend(MANUAL_CHI)).orElse(false);
        if (!paid) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.gates.no_chi"), true);
            return InteractionResult.CONSUME;
        }
        if (!AirDoorLockBlockEntity.receiveAirbending(sl, pos, sp, 1f)) {
            AirAccess.bender(sp).ifPresent(s -> s.chi().refund(MANUAL_CHI)); // refused: no charge for trying
        }
        return InteractionResult.CONSUME;
    }
}
