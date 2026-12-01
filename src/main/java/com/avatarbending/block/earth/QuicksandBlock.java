package com.avatarbending.block.earth;

import com.avatarbending.ability.earth.MireVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Earthbent quicksand (earth spec #7 Mire, canon <i>quicksand</i>): the ground has no floor any
 * more. Whatever stands on it sinks into it at a crawl and can barely move (a slow, sucking pull:
 * {@link #STUCK}); being inside it cancels a fall, which is Mire's soft landing ("also a soft
 * landing for yourself from a height"). Made only by earthbending (Mire), it has no item and drops
 * nothing. {@link #SANDY} keeps the look of what it was made from: quicksand churned out of sand
 * is pale and grainy, out of soil it is a brown slurry.
 */
public class QuicksandBlock extends Block {
    public static final BooleanProperty SANDY = BooleanProperty.create("sandy");
    /** Movement multiplier while inside: a crawl sideways, a slow sink downward. */
    static final Vec3 STUCK = new Vec3(0.3, 0.3, 0.3);

    public QuicksandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SANDY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SANDY);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, STUCK);
        entity.resetFallDistance(); // the soft landing: sinking into it, not hitting it
        if (level instanceof ServerLevel server && entity.tickCount % 6 == 0) {
            MireVfx.sinking(server, entity.position(), state);
        }
    }
}
