package com.avatarbending.block.air;

import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.GateCourse;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * A woven start or finish mat for a course trial (spec 4: gates, obstacle course, pole field;
 * spec 5: wind hallways, racetrack). Right-click the start mat to begin your next uncleared
 * level; stand on the finish mat to end it. The mat only reports -- AirTrialTracker decides.
 */
public class TrialMatBlock extends Block {
    public enum Role implements StringRepresentable {
        START, FINISH;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<CourseKind> KIND = EnumProperty.create("kind", CourseKind.class);
    public static final EnumProperty<Role> ROLE = EnumProperty.create("role", Role.class);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public TrialMatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, CourseKind.GATES).setValue(ROLE, Role.START));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, ROLE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (state.getValue(ROLE) != Role.START || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        CourseKind kind = state.getValue(KIND);
        AirTrialTracker.BeginResult r = AirTrialTracker.begin(sp, kind.trial(), pos);
        if (kind == CourseKind.GATES && r == AirTrialTracker.BeginResult.STARTED
                && level instanceof ServerLevel sl) {
            // Ruling R-NPC: the mat is the master who sets the gates spinning for the pupil.
            AirTrialTracker.active(sp).ifPresent(a -> GateCourse.spinAround(
                    sl, pos, a.params().speed(), (int) a.params().limitTicks() + 40));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || state.getValue(ROLE) != Role.FINISH) return;
        if (entity instanceof ServerPlayer sp) AirTrialTracker.onFinish(sp, state.getValue(KIND).trial());
    }
}
