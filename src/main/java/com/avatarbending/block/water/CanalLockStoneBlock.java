package com.avatarbending.block.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.CanalLockCycle;
import com.avatarbending.core.water.CanalLockGeometry;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.worldgen.water.WaterWorldVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.Locale;

/**
 * The canal lock stone of Agna Qel'a (water spec section 3; ruling P-8): "Opening it is a
 * bending-only interaction: it responds to a water ability being cast at the lock stone.
 * Non-benders cannot enter the city by water." Bloodbenders are refused (spec 2.3: "the ice
 * city's canal locks refuse to open").
 *
 * <p>The chamber is found from the stone alone ({@link #cellPos}, geometry in
 * {@link CanalLockGeometry}); its cycle is {@link CanalLockCycle}, one layer per scheduled tick.
 * The only block the bender changes directly is this stone (its stage), so that change goes
 * through snapshot, set, Forge place event with the bender as actor, restore on veto (rules §6);
 * a veto refuses the whole cycle. Chamber cells are only ever air, water or gate blocks and
 * never hold a block entity; nothing drops.
 */
public class CanalLockStoneBlock extends WaterFacingBlock implements WaterBendingTarget {

    public enum Stage implements StringRepresentable {
        LOW, RISING, HIGH, FALLING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public CanalLockCycle.Stage cycle() { return CanalLockCycle.Stage.valueOf(name()); }

        public static Stage of(CanalLockCycle.Stage stage) { return valueOf(stage.name()); }
    }

    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, CanalLockGeometry.LAYERS);

    public CanalLockStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STAGE, Stage.LOW).setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE, LEVEL);
    }

    /** A chamber cell in the world: inward = away from the carved face, along = its clockwise. */
    public static BlockPos cellPos(BlockPos stone, Direction facing, CanalLockGeometry.Cell cell) {
        return stone.relative(facing.getOpposite(), cell.inward())
                .relative(facing.getClockWise(), cell.along())
                .above(cell.up());
    }

    @Override
    public void onWaterBending(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(this)) return;
        BenderState bending = benderState(bender);
        if (bending == null || bending.getElement() != Element.WATER) {
            say(bender, "lock_needs_waterbender");
            return;
        }
        if (WaterProfiles.get(bender).isBloodbender()) {
            say(bender, "lock_refuses_bloodbender");
            return;
        }
        Stage stage = state.getValue(STAGE);
        CanalLockCycle.Stage next = CanalLockCycle.onBend(stage.cycle());
        if (next == stage.cycle()) return;
        Direction facing = state.getValue(FACING);
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state.setValue(STAGE, Stage.of(next)), Block.UPDATE_ALL);
        if (ForgeEventFactory.onBlockPlace(bender, snapshot, facing)) {
            snapshot.restore(true, false);
            say(bender, "lock_protected");
            return;
        }
        // close the gate on the side the water is leaving
        setGate(level, pos, facing, next == CanalLockCycle.Stage.FALLING, WaterWorldBlocks.CANAL_LOCK_GATE.get().defaultBlockState());
        play(level, pos, SoundEvents.PLAYER_SPLASH, 0.6f);
        WaterWorldVfx.lockBent(level, bender, pos, facing);
        level.scheduleTick(pos, this, CanalLockCycle.STEP_TICKS);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        CanalLockCycle.Step step = CanalLockCycle.step(state.getValue(STAGE).cycle(), state.getValue(LEVEL));
        switch (step.action()) {
            case FILL_LAYER -> {
                setLayer(level, pos, facing, step.layer(), Blocks.WATER.defaultBlockState());
                WaterWorldVfx.lockSurface(level, layerCells(pos, facing, step.layer()), true);
            }
            case DRAIN_LAYER -> {
                setLayer(level, pos, facing, step.layer(), Blocks.AIR.defaultBlockState());
                WaterWorldVfx.lockSurface(level, layerCells(pos, facing, step.layer()), false);
            }
            case OPEN_UPPER -> setGate(level, pos, facing, true, Blocks.WATER.defaultBlockState());
            case OPEN_LOWER -> setGate(level, pos, facing, false, Blocks.AIR.defaultBlockState());
            case NONE -> { }
        }
        level.setBlock(pos, state.setValue(STAGE, Stage.of(step.stage())).setValue(LEVEL, step.level()),
                Block.UPDATE_ALL);
        if (step.action() == CanalLockCycle.Action.FILL_LAYER || step.action() == CanalLockCycle.Action.DRAIN_LAYER) {
            play(level, pos, SoundEvents.BUCKET_EMPTY, 0.7f + 0.1f * step.layer());
        }
        if (CanalLockCycle.moving(step.stage())) level.scheduleTick(pos, this, CanalLockCycle.STEP_TICKS);
    }

    private static void setLayer(ServerLevel level, BlockPos stone, Direction facing, int layer, BlockState to) {
        for (CanalLockGeometry.Cell cell : CanalLockGeometry.layer(layer)) setCell(level, cellPos(stone, facing, cell), to);
    }

    private static java.util.List<BlockPos> layerCells(BlockPos stone, Direction facing, int layer) {
        java.util.List<BlockPos> cells = new java.util.ArrayList<>();
        for (CanalLockGeometry.Cell cell : CanalLockGeometry.layer(layer)) cells.add(cellPos(stone, facing, cell));
        return cells;
    }

    private static void setGate(ServerLevel level, BlockPos stone, Direction facing, boolean upper, BlockState to) {
        for (CanalLockGeometry.Cell cell : CanalLockGeometry.gate(upper)) setCell(level, cellPos(stone, facing, cell), to);
    }

    /** Only air, water and gate cells are ever changed; anything else (or a block entity) is left alone. */
    private static void setCell(ServerLevel level, BlockPos pos, BlockState to) {
        if (level.getBlockEntity(pos) != null) return;
        BlockState current = level.getBlockState(pos);
        boolean ours = current.isAir() || current.is(Blocks.WATER) || current.is(WaterWorldBlocks.CANAL_LOCK_GATE.get());
        if (ours && current != to) level.setBlock(pos, to, Block.UPDATE_ALL);
    }

    // Task 3's WaterTrials (state/say/play) is written in a parallel lane; these three private
    // copies keep this block independent of it. After the merge they can be folded into it.
    private static BenderState benderState(ServerPlayer player) {
        return BenderData.of(player).resolve().map(BenderData::state).orElse(null);
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.avatarbending." + key), false);
    }

    private static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0f, pitch);
    }
}
