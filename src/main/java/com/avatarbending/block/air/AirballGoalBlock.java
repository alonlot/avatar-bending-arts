package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.AirballGoalBlockEntity;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The airball goal (spec 8). FACING points down the court: the ball's home (kick-off) point is
 * HOME_DISTANCE blocks that way and 2 up. An airbender right-clicks the goal to start a match
 * (an AIRBALL tier attempt) and a fresh ball appears at home. The cell has no collision so the
 * ball can pass into it; entering it scores for whoever bent the ball last.
 */
public class AirballGoalBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int HOME_DISTANCE = 10;
    public static final int GOAL_SPIN_TICKS = 60;
    private static final VoxelShape OUTLINE = Block.box(1, 0, 1, 15, 16, 15);

    public AirballGoalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.WEST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return OUTLINE; }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AirballGoalBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, AirBlockEntities.AIRBALL_GOAL.get(), AirballGoalBlockEntity::tick);
    }

    public static BlockPos homeOf(BlockPos goal, Direction facing) {
        return goal.relative(facing, HOME_DISTANCE).above(2);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        AirTrialTracker.BeginResult r = AirTrialTracker.begin(sp, TrialKind.AIRBALL, pos);
        if (r == AirTrialTracker.BeginResult.STARTED && sl.getBlockEntity(pos) instanceof AirballGoalBlockEntity be) {
            if (be.ball() != null) {
                Entity old = sl.getEntity(be.ball());
                if (old != null) old.discard();
            }
            AirballEntity ball = AirEntities.AIRBALL.get().create(sl);
            if (ball != null) {
                ball.resetTo(Vec3.atCenterOf(homeOf(pos, state.getValue(FACING))));
                sl.addFreshEntity(ball);
                be.setBall(ball.getUUID());
            }
        }
        return InteractionResult.CONSUME;
    }

    /** The ball entered the goal: spin the board, credit the last bender, send the ball home. */
    public static void scored(ServerLevel level, BlockPos goal, AirballEntity ball) {
        BlockState state = level.getBlockState(goal);
        if (!(state.getBlock() instanceof AirballGoalBlock)) return;
        if (level.getBlockEntity(goal) instanceof AirballGoalBlockEntity be) be.spin(GOAL_SPIN_TICKS);
        TempleSfx.play(level, goal, TempleSfx.Moment.AIRBALL_GOAL);
        level.sendParticles(ParticleTypes.CLOUD, goal.getX() + 0.5, goal.getY() + 0.5, goal.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
        ball.lastPusher(level).ifPresent(p -> AirTrialTracker.onPoint(p, TrialKind.AIRBALL));
        ball.resetTo(Vec3.atCenterOf(homeOf(goal, state.getValue(FACING))));
    }

    /** Plan 4B hook: air striking the goal spins it (cosmetic; scoring needs the ball). */
    public static boolean spinByAir(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof AirballGoalBlockEntity be) {
            be.spin(GOAL_SPIN_TICKS / 2);
            return true;
        }
        return false;
    }
}
