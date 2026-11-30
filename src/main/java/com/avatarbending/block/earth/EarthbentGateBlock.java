package com.avatarbending.block.earth;

import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulseReceiver;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An earthbent gate (earth spec 4): Ba Sing Se's gates "have no hinges or hardware and are opened
 * by earthbending"; Omashu's three gates are "massive blocks of stone ... openable only by skilled
 * earthbenders"; the Omashu Royal Palace "consists entirely of earthbending-operated doors".
 *
 * <p>Phase ruling P-19: any earth ability that hits a gate block delivers an earth pulse (Plan 3A's
 * {@link EarthPulseReceiver}). The whole connected gate -- a 6-neighbour flood fill over gate
 * blocks, capped at {@link #FLOOD_CAP} -- sinks OPEN: no collision and not rendered, i.e. it has
 * gone down into the ground, with a burst of its own dust. After {@link #OPEN_TICKS} it rises
 * again unless an entity stands in it, in which case it retries every {@link #RETRY_TICKS}.
 * Pulses from anyone but an earthbender are ignored.
 *
 * <p>The block never drops (no loot table), cannot be mined in survival (strength -1, like
 * bedrock -- otherwise a pickaxe is the palace key), cannot be pushed, and is
 * outside {@code avatarbending:bendable}, so P-13 classifies it NEVER: earthbending opens it but
 * never moves it as terrain.
 * Opening is a mechanism, like a door, not a terrain edit: no edit journal entry and no Forge
 * place/break event (plan ruling; see "Deviations").
 */
@SuppressWarnings("deprecation")
public class EarthbentGateBlock extends Block implements EarthPulseReceiver {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Omashu's gates are 5 x 9 x 2 = 90 blocks; the cap bounds the fill on a malformed build. */
    public static final int FLOOD_CAP = 96;
    public static final int OPEN_TICKS = 100;
    public static final int RETRY_TICKS = 20;

    public EarthbentGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(OPEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender,
                             EarthPulseKind kind) {
        if (!EarthbenderCheck.isEarthbender(bender)) return;
        List<BlockPos> gate = connectedGate(level, pos);
        if (gate.isEmpty()) return;
        for (BlockPos p : gate) {
            BlockState s = level.getBlockState(p);
            if (!s.getValue(OPEN)) {
                level.setBlock(p, s.setValue(OPEN, Boolean.TRUE), Block.UPDATE_ALL);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s),
                        p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D, 3, 0.3D, 0.3D, 0.3D, 0.05D);
            }
        }
        level.scheduleTick(pos, this, OPEN_TICKS);
        EarthSounds.play(level, null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                EarthSounds.get("earth.world.gate_open"), SoundSource.BLOCKS, 1.4F, 1.0F);
        level.playSound(null, pos, SoundEvents.RAVAGER_STEP, SoundSource.BLOCKS, 0.8F, 0.5F);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        List<BlockPos> gate = connectedGate(level, pos);
        if (obstructed(level, gate)) {
            level.scheduleTick(pos, this, RETRY_TICKS);
            return;
        }
        boolean closedAny = false;
        for (BlockPos p : gate) {
            BlockState s = level.getBlockState(p);
            if (s.getValue(OPEN)) {
                level.setBlock(p, s.setValue(OPEN, Boolean.FALSE), Block.UPDATE_ALL);
                closedAny = true;
            }
        }
        if (closedAny) {
            EarthSounds.play(level, null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    EarthSounds.get("earth.world.gate_close"), SoundSource.BLOCKS, 1.4F, 1.0F);
            level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.8F, 0.5F);
        }
    }

    /**
     * The connected gate containing {@code origin}: breadth-first over the six neighbours, gate
     * blocks only (open or closed), at most {@link #FLOOD_CAP}. Deterministic order, so the close
     * tick finds exactly the set the pulse opened.
     */
    public static List<BlockPos> connectedGate(BlockGetter level, BlockPos origin) {
        List<BlockPos> found = new ArrayList<>();
        if (!(level.getBlockState(origin).getBlock() instanceof EarthbentGateBlock)) return found;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = origin.immutable();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && found.size() < FLOOD_CAP) {
            BlockPos p = queue.poll();
            found.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.getBlockState(n).getBlock() instanceof EarthbentGateBlock) {
                    queue.add(n);
                }
            }
        }
        return found;
    }

    static boolean obstructed(Level level, List<BlockPos> gate) {
        if (gate.isEmpty()) return false;
        AABB bounds = new AABB(gate.get(0));
        for (BlockPos p : gate) bounds = bounds.minmax(new AABB(p));
        List<Entity> near = level.getEntities((Entity) null, bounds, e -> e.isAlive() && !e.isSpectator());
        for (Entity e : near) {
            for (BlockPos p : gate) {
                if (e.getBoundingBox().intersects(new AABB(p))) return true;
            }
        }
        return false;
    }
}
