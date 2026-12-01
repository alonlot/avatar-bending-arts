package com.avatarbending.block.earth;

import com.avatarbending.world.earth.ChuteLiftTracker;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulseReceiver;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * A loading point of the Omashu delivery chute (earth spec 4; wiki *Omashu delivery system*):
 * "driven up by earthbending and down by gravity, with loading points that also operate by
 * earthbending". It sits under a straight rail; {@link #FACING} is the uphill direction.
 *
 * <p>P-19: an earthbender's RAISE (Rock Column) or WAVE (Earth Wave) pulse on the pad launches
 * every minecart on the rail above it uphill at {@link #LAUNCH_SPEED}, and hands it to
 * {@link ChuteLiftTracker}, which parks it at the next loading point. Downhill needs nothing --
 * gravity on the ascending rails -- so non-benders can ride down but never up, as canon says.
 * Launching is a mechanism, not a terrain edit (no journal, no Forge place/break event).
 */
@SuppressWarnings("deprecation")
public class ChuteLiftPadBlock extends Block implements EarthPulseReceiver {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final double LAUNCH_SPEED = 1.5D;

    public ChuteLiftPadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Placed by hand, the pad points the way the player is looking: that way is uphill. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** Structure templates are rotated by the jigsaw placer; FACING must turn with them. */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender,
                             EarthPulseKind kind) {
        if (!EarthbenderCheck.isEarthbender(bender)) return;
        if (kind != EarthPulseKind.RAISE && kind != EarthPulseKind.WAVE) return;
        BlockPos railPos = pos.above();
        if (!BaseRailBlock.isRail(level.getBlockState(railPos))) return;
        Direction uphill = state.getValue(FACING);
        List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class,
                new AABB(railPos).inflate(0.25D), Entity::isAlive);
        for (AbstractMinecart cart : carts) {
            cart.setDeltaMovement(uphill.getStepX() * LAUNCH_SPEED, 0.0D, uphill.getStepZ() * LAUNCH_SPEED);
            ChuteLiftTracker.track(level, cart);
        }
        if (!carts.isEmpty()) {
            EarthSounds.play(level, null, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    EarthSounds.get("earth.world.chute_launch"), SoundSource.BLOCKS, 1.2F, 1.0F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 12, 0.4D, 0.1D, 0.4D, 0.08D);
        }
    }
}
