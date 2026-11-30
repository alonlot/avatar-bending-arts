package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.PresidingMasterBlockEntity;
import com.avatarbending.core.air.temple.AnointingRules;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import com.avatarbending.world.air.AnointingSite;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The presiding master's dais (R-NPC). The candidate, wearing the anointing robe, right-clicks
 * it; if AnointingRules allow, the presiding master removes the robe and the ceremony waits for
 * the chimes.
 */
public class PresidingMasterBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape DAIS = Block.box(1, 0, 1, 15, 12, 15);

    public PresidingMasterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return DAIS; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PresidingMasterBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, AirBlockEntities.PRESIDING_MASTER.get(), PresidingMasterBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (!(sl.getBlockEntity(pos) instanceof PresidingMasterBlockEntity be)) return InteractionResult.PASS;
        if (be.hasCandidate()) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.anointing.under_way"), true);
            return InteractionResult.CONSUME;
        }
        AnointingSite.Scan hall = AnointingSite.scan(sl, pos);
        AnointingRules.Refusal r = AnointingRules.check(AirAccess.isAirbender(sp), AirAccess.isBarred(sp),
                AirAccess.isTattooed(sp), AirAccess.clearedTierCount(sp),
                AirTempleData.get(sl.getServer()).isInventor(sp.getUUID()), AirAccess.wearsAnointingRobe(sp),
                hall.litIncense(), hall.banners(), hall.chimes());
        if (r != AnointingRules.Refusal.NONE) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.anointing."
                    + r.name().toLowerCase(Locale.ROOT)), false);
            TempleSfx.play(sl, pos, TempleSfx.Moment.REFUSED);
            return InteractionResult.CONSUME;
        }
        AirAccess.removeAnointingRobe(sp);                                // "a presiding master removes the robe"
        be.begin(sp, sl.getGameTime());
        sp.displayClientMessage(Component.translatable("message.avatarbending.anointing.robe_removed"), false);
        return InteractionResult.CONSUME;
    }
}
