package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.RaisePlan;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.EditDropSuppression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The only thing that writes a block for earthbending (earth spec 2.2: "every world change is
 * written through one server-side service, never by an ability class directly"). One session per
 * ability invocation; close it (try-with-resources) to end the journal operation.
 *
 * <p>Every write copies Plan 1D's corrected routine (ruling R-FWE, Amendment 3): place =
 * snapshot, set the block, THEN post {@code ForgeEventFactory.onBlockPlace} with the bender as
 * actor and the real face, {@code snapshot.restore(true, false)} on veto; break = post
 * {@code BlockEvent.BreakEvent} BEFORE removal (a cancellable pre-event), then set air with no
 * drops. Multi-block edits (raise, move) are transactional: one veto rolls the whole edit back to
 * the exact prior states, so a vetoed column never duplicates or loses material.
 *
 * <p>Caps and modes (earth spec 2.2, P-11, P-12): the per-ability cap comes from
 * {@code EarthConfig.capFor}; a cap, the {@code reverting} journal cap or the
 * {@code constructs_only} mode makes the session <i>degraded</i> — no further world writes, and
 * {@link #take} still hands the ability the block's state so it shows a rock that "was not taken
 * from the floor". A cap never refunds: it bounds work attempted. Blocks with a block entity,
 * unbendable/platinum blocks, and metal (unless the session is a metalbender's) are refused.
 */
public final class EarthEditSession implements AutoCloseable {

    public enum Outcome { EDITED, DEGRADED, VETOED, REFUSED }

    /** A block taken out of the world for a construct. */
    public record Take(Outcome outcome, BlockState state) {
        /** The ability should still show a construct for this block. */
        public boolean construct() { return outcome == Outcome.EDITED || outcome == Outcome.DEGRADED; }
        /** The construct must never become a block (the ground was not actually taken). */
        public boolean phantom() { return outcome != Outcome.EDITED; }
    }

    private record Pending(BlockPos pos, BlockState oldState, BlockState newState) {}

    private static final int MAX_SEGMENT = 24;

    private final ServerLevel level;
    private final ServerPlayer actor;
    private final String abilityId;
    private final BlockEditBudget budget;
    private final boolean metalbender;
    private final EarthConfig.WorldEditMode mode;
    private final EarthEditJournal journal;
    private boolean degraded;
    private long op = -1L;
    private Outcome lastOutcome = Outcome.REFUSED;

    EarthEditSession(ServerLevel level, ServerPlayer actor, String abilityId, int cap,
                     boolean metalbender, EarthConfig.WorldEditMode mode) {
        this.level = level;
        this.actor = actor;
        this.abilityId = abilityId;
        this.budget = new BlockEditBudget(cap);
        this.metalbender = metalbender;
        this.mode = mode;
        this.journal = EarthEditJournal.get(level);
    }

    public ServerLevel level() { return level; }
    public ServerPlayer actor() { return actor; }

    /** False once degraded or in constructs_only mode: the ability must not expect world writes. */
    public boolean writesAllowed() {
        return mode != EarthConfig.WorldEditMode.CONSTRUCTS_ONLY && !degraded;
    }

    public boolean degraded() { return !writesAllowed(); }

    public int remaining() { return budget.remaining(); }

    /** The outcome of the last {@link #raise} call. */
    public Outcome lastOutcome() { return lastOutcome; }

    /** Bendable by this session: not air, no block entity, tag rules (P-13), metal only for a metalbender session. */
    public boolean canBend(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        if (level.getBlockEntity(pos) != null) return false;
        return EarthBlockTags.canBend(level, pos, state, metalbender);
    }

    /** True for a block in the metal tag (whether or not this session may bend it). */
    public boolean isMetal(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && EarthBlockTags.of(level, pos, state) == EarthMatter.Bendability.METAL;
    }

    /** Air or a replaceable block (grass, water, snow layer) with no block entity. */
    public boolean isPlaceable(BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) != null) return false;
        return state.isAir() || state.canBeReplaced();
    }

    /** Takes a block out of the world for a construct (remove-to-construct). */
    public Take take(BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (!canBend(pos) || !level.mayInteract(actor, pos)) return new Take(Outcome.REFUSED, state);
        if (!admit(1)) return new Take(Outcome.DEGRADED, state);
        List<Pending> pending = new ArrayList<>(1);
        if (!breakRaw(pos, pending)) return new Take(Outcome.VETOED, state);
        commit(pending);
        return new Take(Outcome.EDITED, state);
    }

    /** Digs a block away (fissures, tunnels, craters). Same rules as {@link #take}. */
    public Outcome remove(BlockPos pos, Direction face) {
        return take(pos, face).outcome();
    }

    /** Places a state into air or a replaceable block (a construct resolving on landing). */
    public Outcome place(BlockPos pos, BlockState state, Direction face) {
        if (!isPlaceable(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (!admit(1)) return Outcome.DEGRADED;
        List<Pending> pending = new ArrayList<>(1);
        if (!placeRaw(pos, state, face, pending)) return Outcome.VETOED;
        commit(pending);
        return Outcome.EDITED;
    }

    /** Changes a bendable block into another state in place (compression, etching, mire, folding). */
    public Outcome convert(BlockPos pos, BlockState to, Direction face) {
        if (!canBend(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (level.getBlockState(pos) == to) return Outcome.REFUSED;
        if (!admit(1)) return Outcome.DEGRADED;
        List<Pending> pending = new ArrayList<>(1);
        if (!placeRaw(pos, to, face, pending)) return Outcome.VETOED;
        commit(pending);
        return Outcome.EDITED;
    }

    /**
     * Pushes the bendable segment behind {@code surface} out along {@code dir} by up to
     * {@code height} (see {@link RaisePlan}). Returns the height actually raised (0 when refused,
     * degraded or vetoed; {@link #lastOutcome()} says which).
     */
    public int raise(BlockPos surface, Direction dir, int height) {
        if (height <= 0) { lastOutcome = Outcome.REFUSED; return 0; }
        int maxSeg = Math.min(2 * height, MAX_SEGMENT);
        int seg = 0;
        while (seg < maxSeg) {
            BlockPos p = surface.relative(dir, -seg);
            if (!canBend(p) || !level.mayInteract(actor, p)) break;
            seg++;
        }
        int free = 0;
        while (free < height) {
            BlockPos p = surface.relative(dir, free + 1);
            if (!isPlaceable(p) || !level.mayInteract(actor, p)) break;
            free++;
        }
        RaisePlan.Plan plan = RaisePlan.plan(seg, free, height);
        if (plan.moves().isEmpty()) { lastOutcome = Outcome.REFUSED; return 0; }
        if (!admit(plan.moves().size() + plan.vacated().size())) { lastOutcome = Outcome.DEGRADED; return 0; }

        BlockState[] states = new BlockState[plan.moves().size()];
        for (RaisePlan.Move m : plan.moves()) {
            states[-m.from()] = level.getBlockState(surface.relative(dir, m.from()));
        }
        List<Pending> pending = new ArrayList<>();
        for (RaisePlan.Move m : plan.moves()) {
            if (!placeRaw(surface.relative(dir, m.to()), states[-m.from()], dir, pending)) {
                rollback(pending);
                lastOutcome = Outcome.VETOED;
                return 0;
            }
        }
        for (int offset : plan.vacated()) {
            if (!breakRaw(surface.relative(dir, offset), pending)) {
                rollback(pending);
                lastOutcome = Outcome.VETOED;
                return 0;
            }
        }
        commit(pending);
        lastOutcome = Outcome.EDITED;
        return plan.height();
    }

    /** Moves one block from {@code from} into the placeable cell {@code to} (ground shift). */
    public Outcome move(BlockPos from, BlockPos to, Direction face) {
        if (!canBend(from) || !isPlaceable(to)) return Outcome.REFUSED;
        if (!level.mayInteract(actor, from) || !level.mayInteract(actor, to)) return Outcome.REFUSED;
        if (!admit(2)) return Outcome.DEGRADED;
        BlockState state = level.getBlockState(from);
        List<Pending> pending = new ArrayList<>(2);
        if (!placeRaw(to, state, face, pending)) return Outcome.VETOED;
        if (!breakRaw(from, pending)) {
            rollback(pending);
            return Outcome.VETOED;
        }
        commit(pending);
        return Outcome.EDITED;
    }

    private boolean admit(int writes) {
        if (!writesAllowed()) return false;
        if (budget.remaining() < writes) { degraded = true; return false; }
        if (mode == EarthConfig.WorldEditMode.REVERTING && journal.atLiveCap(actor.getUUID())) {
            degraded = true;
            return false;
        }
        for (int i = 0; i < writes; i++) budget.take();
        return true;
    }

    /**
     * Mirrors 1D's merged {@code FireWorldEdit.place} (R-FWE as merged at 04408c3, 3B-T1 row D2):
     * capture the block snapshots this one {@code setBlock} produces, post
     * {@code onBlockPlace}/{@code onMultiBlockPlace} with the bender as actor and the real face,
     * restore every captured snapshot newest-first on veto, replay the deferred
     * {@code onPlace}/neighbour updates on success. Drops are suppressed for the edit.
     */
    private boolean placeRaw(BlockPos pos, BlockState state, Direction face, List<Pending> pending) {
        BlockState old = level.getBlockState(pos);
        // Writing a state a cell already holds is not a change: setBlock returns false and
        // captures nothing, which would read as a veto. A raise through uniform stone moves
        // stone onto stone, so this is an expected no-op (deviation from the plan's code,
        // ruled in the 3B-T2 report): nothing posts, nothing is journalled, the edit goes on.
        if (old == state) return true;
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, pos)) {
            List<BlockSnapshot> snapshots;
            boolean wasCapturing = level.captureBlockSnapshots;
            int alreadyCaptured = level.capturedBlockSnapshots.size();
            level.captureBlockSnapshots = true;
            try {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            } finally {
                level.captureBlockSnapshots = wasCapturing;
                // Take only what this edit captured, leaving any enclosing capture intact.
                List<BlockSnapshot> mine = level.capturedBlockSnapshots
                        .subList(alreadyCaptured, level.capturedBlockSnapshots.size());
                snapshots = new ArrayList<>(mine);
                mine.clear();
            }
            if (snapshots.isEmpty()) return false; // the chunk refused the change

            boolean vetoed = snapshots.size() > 1
                    ? ForgeEventFactory.onMultiBlockPlace(actor, snapshots, face)
                    : ForgeEventFactory.onBlockPlace(actor, snapshots.get(0), face);
            if (vetoed) {
                for (int i = snapshots.size() - 1; i >= 0; i--) {
                    level.restoringBlockSnapshots = true;
                    try {
                        snapshots.get(i).restore(true, false); // a protection mod vetoed it
                    } finally {
                        level.restoringBlockSnapshots = false;
                    }
                }
                return false;
            }
            for (BlockSnapshot snap : snapshots) {
                BlockPos p = snap.getPos();
                BlockState oldBlock = snap.getReplacedBlock();
                BlockState newBlock = level.getBlockState(p);
                newBlock.onPlace(level, p, oldBlock, false);
                level.markAndNotifyBlock(p, level.getChunkAt(p), oldBlock, newBlock, snap.getFlag(), 512);
            }
        }
        pending.add(new Pending(pos.immutable(), old, state));
        return true;
    }

    /** BreakEvent before removal (Forge's pre-event contract), then air with no drops
     *  (mirrors the merged {@code FireWorldEdit.breakBlock}). */
    private boolean breakRaw(BlockPos pos, List<Pending> pending) {
        BlockState old = level.getBlockState(pos);
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, old, actor);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, pos)) {
            level.setBlock(pos, air, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        pending.add(new Pending(pos.immutable(), old, air));
        return true;
    }

    /** Restores every write of a failed multi-block edit, newest first, without drops. */
    private void rollback(List<Pending> pending) {
        BlockPos[] touched = pending.stream().map(Pending::pos).toArray(BlockPos[]::new);
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, touched)) {
            for (int i = pending.size() - 1; i >= 0; i--) {
                Pending p = pending.get(i);
                level.setBlock(p.pos(), p.oldState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        pending.clear();
    }

    private void commit(List<Pending> pending) {
        if (pending.isEmpty()) return;
        if (op < 0) op = journal.beginOperation(actor.getUUID(), abilityId);
        for (Pending p : pending) journal.record(op, p.pos(), p.oldState(), null, p.newState());
    }

    @Override
    public void close() {
        if (op >= 0) {
            journal.endOperation(op);
            op = -1L;
        }
    }
}
