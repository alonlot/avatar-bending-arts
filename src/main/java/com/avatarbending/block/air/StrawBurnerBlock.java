package com.avatarbending.block.air;

import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.world.air.AirTrialTracker;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The fire at the centre of the straw-bundle exercise (spec 4, canon: developed for Fire Nation
 * Avatars). "Forceful straight-line gusts push the fire into the bundles and fail; only spiral
 * adaptation to the shifting currents works." Right-click (an airbender) to begin; Plan 4B's air
 * techniques call {@link #onAirGust} and decide whether their gust is spiral.
 */
public class StrawBurnerBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int RING_RADIUS = 4;
    public static final int RELIGHT_TICKS = 60;

    public StrawBurnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        AirTrialTracker.begin(sp, TrialKind.STRAW_BUNDLE, pos);
        return InteractionResult.CONSUME;
    }

    /** 4B hook. Returns true when this burner consumed the gust. */
    public static boolean onAirGust(ServerLevel level, BlockPos pos, ServerPlayer bender, Vec3 direction, boolean spiral) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof StrawBurnerBlock) || !state.getValue(LIT)) return false;
        if (spiral) {
            level.setBlock(pos, state.setValue(LIT, false), 3);
            level.scheduleTick(pos, state.getBlock(), RELIGHT_TICKS);
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    16, 0.4, 0.3, 0.4, 0.02);
            TempleSfx.play(level, pos, TempleSfx.Moment.STRAW_EXTINGUISH);
            AirTrialTracker.onPoint(bender, TrialKind.STRAW_BUNDLE);
            return true;
        }
        BlockPos bundle = bundleDownwind(level, pos, direction);
        if (bundle != null) StrawBundleBlock.ignite(level, bundle, level.getBlockState(bundle));
        TempleSfx.play(level, pos, TempleSfx.Moment.STRAW_IGNITE);
        AirTrialTracker.onIgnited(bender);
        return true;
    }

    /** The bundle best aligned with the gust's direction -- where a straight gust drives the fire. */
    private static BlockPos bundleDownwind(ServerLevel level, BlockPos burner, Vec3 direction) {
        Vec3 dir = direction.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : direction.normalize();
        BlockPos best = null;
        double bestDot = -2;
        for (BlockPos p : BlockPos.betweenClosed(burner.offset(-RING_RADIUS, 0, -RING_RADIUS),
                burner.offset(RING_RADIUS, 1, RING_RADIUS))) {
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof StrawBundleBlock) || s.getValue(StrawBundleBlock.BURNING)) continue;
            Vec3 to = new Vec3(p.getX() - burner.getX(), 0, p.getZ() - burner.getZ());
            if (to.lengthSqr() < 1.0e-6) continue;
            double dot = to.normalize().dot(new Vec3(dir.x, 0, dir.z).normalize());
            if (dot > bestDot) { bestDot = dot; best = p.immutable(); }
        }
        return best;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, true), 3); // the next fire
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 1.0, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.03, 0);
        }
    }
}
