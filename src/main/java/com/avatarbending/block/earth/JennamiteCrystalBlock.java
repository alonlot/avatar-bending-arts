package com.avatarbending.block.earth;

import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Jennamite, the creeping crystal (earth spec 1, 6): bendable growing crystal, a trap and a
 * building material. GROWTH is the generation from the seed; each block creeps at most once.
 */
public class JennamiteCrystalBlock extends Block {
    public static final IntegerProperty GROWTH = IntegerProperty.create("growth", 0, 3);
    public static final int MAX_GROWTH = 3;
    public static final int SLOW_TICKS = 40;

    public JennamiteCrystalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GROWTH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GROWTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        return defaultBlockState().setValue(GROWTH, player != null && player.isShiftKeyDown() ? MAX_GROWTH : 0);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(GROWTH) < MAX_GROWTH;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        creep(state, level, pos, random);
    }

    /** One creep attempt; returns true when the crystal grew into a neighbour. */
    public static boolean creep(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int growth = state.getValue(GROWTH);
        if (growth >= MAX_GROWTH) return false;
        BlockPos target = pos.relative(Direction.getRandom(random));
        if (!level.getBlockState(target).isAir() || !hasSupport(level, target, pos)) return false;
        level.setBlock(target, state.setValue(GROWTH, growth + 1), Block.UPDATE_ALL);
        level.setBlock(pos, state.setValue(GROWTH, MAX_GROWTH), Block.UPDATE_ALL);
        EarthSounds.play(level, null, target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5,
                EarthSounds.JENNAMITE_CREEP, SoundSource.BLOCKS, 0.5f, 1.0f);
        return true;
    }

    static boolean hasSupport(LevelReader level, BlockPos target, BlockPos parent) {
        for (Direction d : Direction.values()) {
            BlockPos n = target.relative(d);
            if (n.equals(parent)) continue;
            if (level.getBlockState(n).isFaceSturdy(level, n, d.getOpposite())) return true;
        }
        return false;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living && !living.isSteppingCarefully()) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1));
        }
        super.stepOn(level, pos, state, entity);
    }
}
