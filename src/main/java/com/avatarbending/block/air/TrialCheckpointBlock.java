package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * A numbered trial marker. POLE_CAP tops a bamboo pole (stand on it; unordered, R-POLE);
 * WIND_RING hangs in a wind hallway (fly through it on a glider, in order); TRACK_GATE marks the
 * racetrack (run through it, in order). INDEX is baked in by the structure scripts.
 */
public class TrialCheckpointBlock extends Block {
    public enum Marker implements StringRepresentable {
        POLE_CAP, WIND_RING, TRACK_GATE;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Marker> MARKER = EnumProperty.create("marker", Marker.class);
    public static final IntegerProperty INDEX = IntegerProperty.create("index", 0, 15);
    private static final VoxelShape FRAME = Block.box(0, 0, 7, 16, 16, 9);

    public TrialCheckpointBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MARKER, Marker.POLE_CAP).setValue(INDEX, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MARKER, INDEX);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(MARKER) == Marker.POLE_CAP ? Shapes.block() : FRAME;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(MARKER) == Marker.POLE_CAP ? Shapes.block() : Shapes.empty();
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && state.getValue(MARKER) == Marker.POLE_CAP && entity instanceof ServerPlayer sp) {
            AirTrialTracker.onCheckpoint(sp, TrialKind.POLE_FIELD, state.getValue(INDEX));
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer sp)) return;
        switch (state.getValue(MARKER)) {
            case WIND_RING -> AirTrialTracker.onCheckpoint(sp, TrialKind.WIND_HALLWAY_GLIDE, state.getValue(INDEX));
            case TRACK_GATE -> AirTrialTracker.onCheckpoint(sp, TrialKind.RACETRACK, state.getValue(INDEX));
            default -> { }
        }
    }
}
