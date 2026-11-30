package com.avatarbending.block.air;

import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * An incense burner (spec 4 stage 3: "filled with burning incense"; spec 7: "smoke is
 * bendable"). Right-click lights or snuffs it. Bending its smoke carries it to every wind chime
 * within CHIME_RADIUS and rings them.
 */
public class IncenseBurnerBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int CHIME_RADIUS = 10;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 10, 12);

    public IncenseBurnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(LIT); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide()) level.setBlock(pos, state.cycle(LIT), 3);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Plan 4B hook (any air technique through the smoke); also used by the presiding master. */
    public static boolean bendSmoke(ServerLevel level, BlockPos burner, @Nullable ServerPlayer bender) {
        BlockState state = level.getBlockState(burner);
        if (!(state.getBlock() instanceof IncenseBurnerBlock) || !state.getValue(LIT)) return false;
        int rung = 0;
        int r = CHIME_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(burner.offset(-r, -2, -r), burner.offset(r, 6, r))) {
            if (!(level.getBlockState(p).getBlock() instanceof WindChimesBlock)) continue;
            Vec3 from = Vec3.atCenterOf(burner).add(0, 0.6, 0);
            Vec3 to = Vec3.atCenterOf(p);
            for (int i = 0; i <= 12; i++) {                               // the smoke trail
                Vec3 at = from.add(to.subtract(from).scale(i / 12.0));
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            WindChimesBlock.ringByAir(level, p.immutable(), bender);
            rung++;
        }
        if (rung > 0) TempleSfx.play(level, burner, TempleSfx.Moment.INCENSE_BEND);
        return rung > 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.7,
                    pos.getZ() + 0.5, 0, 0.015, 0);
        }
    }
}
