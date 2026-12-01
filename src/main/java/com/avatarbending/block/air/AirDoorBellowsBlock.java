package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A hand bellows wired to the nearest pipe ring: the mechanist's "physics and clever mechanics"
 * (spec 5, R-DOORS). Anyone may pump it; four bellows pumped within five seconds open the door.
 */
public class AirDoorBellowsBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int SEARCH = 8;

    public AirDoorBellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        BlockPos lock = nearestLock(sl, pos);
        if (lock == null) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.air_door.no_lock"), true);
            return InteractionResult.CONSUME;
        }
        sl.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 4, 0.1, 0.1, 0.1, 0.01);
        AirDoorLockBlockEntity.receiveMechanical(sl, lock, pos, sp);
        return InteractionResult.CONSUME;
    }

    private static BlockPos nearestLock(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-SEARCH, -SEARCH, -SEARCH), from.offset(SEARCH, SEARCH, SEARCH))) {
            if (level.getBlockEntity(p) instanceof AirDoorLockBlockEntity) {
                double d = p.distSqr(from);
                if (d < bestD) { bestD = d; best = p.immutable(); }
            }
        }
        return best;
    }
}
