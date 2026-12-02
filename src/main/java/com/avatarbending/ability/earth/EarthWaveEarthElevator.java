package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthWaveRules;
import com.avatarbending.core.earth.StairRamp;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStates;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWaveVfx;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Earth Wave's shift variant - canon <i>earth elevator</i>: the chunk of ground the bender stands
 * on breaks loose and grinds up the adjacent vertical face with them on it, to the face's top
 * (Aang and Toph scaling the Ba Sing Se walls), where it sets into the face as a real ledge block
 * flush with the top ({@link EarthWaveConstruct.Mode#ELEVATOR}). The face the bender looks at wins,
 * otherwise the tallest one beside them (2 to 12 blocks, with standing room on top).
 * And <i>stair folding</i> when aimed at a staircase: every connected stair of the flight
 * (26-neighbour flood, at most {@link #FOLD_CAP}) folds into its material's slabs laid as a smooth half-block-per-step ramp
 * ({@link StairRamp}), top step first, the collapse running down the flight into a slide.
 *
 * <p>Animation (Hung Gar): a rooted horse stance, palms turned up and lifting from the hips to the
 * chest as the chunk rises ({@link #ELEVATOR_CLIP}, held by {@link #RIDE_CLIP} while it climbs);
 * the fold is both palms raised and then pressed flat down ({@link #FOLD_CLIP}, the binding's
 * modifier slot, sent a tick after the cast so it replaces the release clip).
 */
public class EarthWaveEarthElevator extends EarthAbility {
    public static final String ELEVATOR_CLIP = "avatarbending:earth_wave_earth_elevator";
    public static final String RIDE_CLIP = "avatarbending:earth_wave_elevator_ride";
    public static final String FOLD_CLIP = "avatarbending:earth_wave_stair_fold";
    /** Ticks into the elevator clip where the palms start lifting: the chunk breaks loose. */
    public static final int LIFT_TICKS = 8;
    public static final float STRIKE_SECONDS = LIFT_TICKS / 20f;
    /** Ticks into the fold clip where the palms press down: the top step folds. */
    public static final int FOLD_TICKS = 9;
    /** Ticks between two steps folding (the collapse running down the flight). */
    public static final int FOLD_EVERY = 4;
    static final int FOLD_CAP = 16;
    static final double AIM_REACH = 6.0;
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    public EarthWaveEarthElevator() {
        super("earth_wave_earth_elevator", "earth_wave", AbilityVariant.SHIFT, MasteryTier.ADEPT, 14f, 60);
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockHitResult hit = Targeting.raycastBlock(player, AIM_REACH);
        BlockPos standing = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        // Standing against a climbable face is an elevator, whatever stairs are in view.
        boolean againstFace = faceToClimb(level, standing, player.getDirection()) != null;
        if (!againstFace && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockState(hit.getBlockPos()).is(BlockTags.STAIRS)) {
            List<BlockPos> flight = flight(level, hit.getBlockPos());
            if (!flight.isEmpty()) {
                fold(player, level, flight);
                return;
            }
        }
        if (player.isPassenger()) return;
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        Direction face = faceToClimb(level, feet, player.getDirection());
        int height = face == null ? 0 : faceHeight(level, feet, face);
        if (face == null || !EarthTargets.bendableAt(level, feet.below())) {
            EarthWaveVfx.fizzle(level, player.position(), EarthWave.groundState(player));
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        EarthWaveVfx.loosen(level, feet.below(), level.getBlockState(feet.below()));
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 0.8f);
        String id = id();
        EarthScheduler.schedule(level, LIFT_TICKS, player.getUUID(), () -> lift(player, level, id, feet, face, height));
    }

    /** On the beat: the chunk under the feet is taken and grinds up the face with the bender on it. */
    static void lift(ServerPlayer player, ServerLevel level, String abilityId, BlockPos feet, Direction face, int height) {
        if (!EarthWave.casterLive(player, level) || player.isPassenger()) return;
        BlockPos chunkCell = feet.below();
        // The bender must still be standing there (a step away cancels the lift).
        if (!BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ()).equals(feet)) return;
        EarthEditSession.Take take;
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, abilityId, 1)) {
            take = s.take(chunkCell, Direction.UP);
        }
        if (take.outcome() != EarthEditSession.Outcome.EDITED) {
            EarthWaveVfx.fizzle(level, player.position(), take.state());
            return;
        }
        EarthWaveConstruct.elevator(level, player, take.state(), chunkCell, face, height, abilityId);
        EarthWaveVfx.loosen(level, chunkCell, take.state());
        EarthSoundCues.play(level, player.position(), "earth_wave", "release", 1.0f, 0.75f);
        EarthSoundCues.hero(level, player.position(), "earth_grind_loop", 0.9f, 0.9f);
    }

    /** The face the elevator climbs from {@code feet}: the looked-at one if climbable, else the tallest; null if none. */
    static Direction faceToClimb(Level level, BlockPos feet, Direction looking) {
        int[] heights = new int[HORIZONTAL.length];
        int looked = -1;
        for (int i = 0; i < HORIZONTAL.length; i++) {
            heights[i] = faceHeight(level, feet, HORIZONTAL[i]);
            if (HORIZONTAL[i] == looking) looked = i;
        }
        int pick = EarthWaveRules.elevatorFace(heights, looked);
        return pick < 0 ? null : HORIZONTAL[pick];
    }

    /**
     * Height of the solid face beside {@code feet} in {@code dir} (blocks stacked from the feet up),
     * or 0 when it is not climbable: taller than the elevator reaches, no standing room on top, or
     * no room for the bender to ride up beside it.
     */
    static int faceHeight(Level level, BlockPos feet, Direction dir) {
        BlockPos column = feet.relative(dir);
        int h = 0;
        while (h <= EarthWaveRules.ELEVATOR_MAX_FACE && solid(level, column.above(h))) h++;
        if (!EarthWaveRules.climbable(h)) return 0;
        if (solid(level, column.above(h + 1))) return 0; // no standing room on top
        for (int y = 0; y <= h + 1; y++) {
            if (solid(level, feet.above(y))) return 0; // no room to ride up beside it
        }
        return h;
    }

    private static boolean solid(Level level, BlockPos p) {
        return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    // ---------------------------------------------------------------- stair folding

    /** Every stair connected to {@code start} (26-neighbour flood, at most {@link #FOLD_CAP}) that folds. */
    static List<BlockPos> flight(Level level, BlockPos start) {
        Deque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        List<BlockPos> found = new ArrayList<>();
        open.add(start.immutable());
        seen.add(start.immutable());
        while (!open.isEmpty() && found.size() < FOLD_CAP) {
            BlockPos p = open.poll();
            BlockState state = level.getBlockState(p);
            if (!state.is(BlockTags.STAIRS)) continue;
            if (EarthStates.folded(state).isPresent()) found.add(p);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = p.offset(dx, dy, dz);
                        if (seen.add(n) && level.getBlockState(n).is(BlockTags.STAIRS)) open.add(n);
                    }
                }
            }
        }
        // The collapse runs down the flight: top step first (then nearest the aim).
        found.sort(Comparator.comparingInt((BlockPos p) -> -p.getY()).thenComparingDouble(p -> p.distSqr(start)));
        return found;
    }

    /**
     * Folds the flight into one smooth ramp of slabs ({@link StairRamp}), top step first: each step
     * becomes a bottom or top slab half a block above the one before, and the stair that stood
     * higher than its ramp cell is ground away.
     */
    private void fold(ServerPlayer player, ServerLevel level, List<BlockPos> flight) {
        String id = id();
        EarthScheduler.schedule(level, 1, player.getUUID(), () -> AnimationSync.broadcastPhase(player, id, AnimationPhase.MODIFIER));
        EarthSoundCues.play(level, Vec3.atCenterOf(flight.get(0)), familyPath(), "windup", 0.9f, 1.0f);
        EarthSoundCues.hero(level, Vec3.atCenterOf(flight.get(0)), "earth_grind_loop", 0.6f, 1.0f);
        int baseY = flight.stream().mapToInt(BlockPos::getY).min().orElse(0);
        List<BlockPos> done = new ArrayList<>();
        List<BlockState> doneWas = new ArrayList<>();
        for (int i = 0; i < flight.size(); i++) {
            BlockPos step = flight.get(i);
            int rank = flight.size() - 1 - i;
            boolean last = i == flight.size() - 1;
            EarthScheduler.schedule(level, FOLD_TICKS + i * FOLD_EVERY, player.getUUID(), () -> {
                if (!EarthWave.casterLive(player, level)) return;
                BlockState was = level.getBlockState(step);
                Optional<BlockState> slab = EarthStates.folded(was);
                if (slab.isPresent() && was.is(BlockTags.STAIRS)) {
                    BlockState half = slab.get();
                    if (half.hasProperty(SlabBlock.TYPE)) {
                        half = half.setValue(SlabBlock.TYPE, StairRamp.topHalf(rank) ? SlabType.TOP : SlabType.BOTTOM);
                    }
                    BlockPos cell = new BlockPos(step.getX(), StairRamp.cellY(baseY, rank), step.getZ());
                    if (rampStep(player, level, id, step, cell, half)) {
                        done.add(step);
                        doneWas.add(was);
                        EarthWaveVfx.fold(level, cell, was);
                        EarthSoundCues.play(level, Vec3.atCenterOf(cell), "earth_wave", "impact", 0.6f,
                                1.3f - 0.03f * done.size());
                    }
                }
                if (last && !done.isEmpty()) {
                    EarthWaveVfx.folded(level, done, doneWas);
                    EarthSoundCues.hero(level, Vec3.atCenterOf(done.get(done.size() - 1)), "earth_grind_loop", 0.7f, 1.2f);
                }
            });
        }
    }

    /** Sets {@code half} in {@code cell} and, when that is not the stair's own cell, grinds the stair away. */
    private static boolean rampStep(ServerPlayer player, ServerLevel level, String id, BlockPos step, BlockPos cell,
                                    BlockState half) {
        int above = Math.max(0, step.getY() - cell.getY());
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id, 2 + above)) {
            EarthEditSession.Outcome set = s.isPlaceable(cell) ? s.place(cell, half, Direction.UP)
                    : s.convert(cell, half, Direction.UP);
            if (set != EarthEditSession.Outcome.EDITED) return false;
            // Everything that stood above the ramp's surface in this column is ground away, so the
            // silhouette is the slope and not the old stepped mass.
            for (int y = cell.getY() + 1; y < step.getY(); y++) {
                BlockPos p = new BlockPos(step.getX(), y, step.getZ());
                if (!level.getBlockState(p).isAir()) s.remove(p, Direction.UP);
            }
            if (!cell.equals(step)) s.remove(step, Direction.UP);
            return true;
        }
    }
}
