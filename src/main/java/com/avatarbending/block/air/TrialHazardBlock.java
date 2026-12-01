package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * Things a trial forbids touching (spec 4). SANDBAG: the obstacle course's "suspended sand bags
 * to avoid" -- no collision, a push and a failed attempt on contact. POLE_GROUND: the floor of
 * the bamboo pole field -- solid, but stepping on it ends a pole-field attempt.
 */
public class TrialHazardBlock extends Block {
    public enum Hazard implements StringRepresentable {
        SANDBAG, POLE_GROUND;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Hazard> HAZARD = EnumProperty.create("hazard", Hazard.class);
    private static final VoxelShape BAG = Block.box(3, 0, 3, 13, 16, 13);

    public TrialHazardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HAZARD, Hazard.SANDBAG));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAZARD);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HAZARD) == Hazard.SANDBAG ? BAG : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HAZARD) == Hazard.SANDBAG ? Shapes.empty() : Shapes.block();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || state.getValue(HAZARD) != Hazard.SANDBAG) return;
        if (!(entity instanceof LivingEntity living)) return;
        living.knockback(0.5, pos.getX() + 0.5 - living.getX(), pos.getZ() + 0.5 - living.getZ());
        living.hurtMarked = true; // send the new velocity to the client
        if (living instanceof ServerPlayer sp) AirTrialTracker.onContact(sp, TrialKind.OBSTACLE_COURSE);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && state.getValue(HAZARD) == Hazard.POLE_GROUND
                && entity instanceof ServerPlayer sp) {
            AirTrialTracker.onContact(sp, TrialKind.POLE_FIELD);
        }
        super.stepOn(level, pos, state, entity);
    }
}
