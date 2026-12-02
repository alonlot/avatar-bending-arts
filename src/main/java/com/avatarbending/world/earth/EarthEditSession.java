package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthMatter;
import com.avatarbending.core.earth.RaisePlan;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.EditDropSuppression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;

import javax.annotation.Nullable;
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
 * drops. Every edit is transactional: a veto OR an exception rolls the whole edit back to the
 * exact prior states (state + block entity), so a vetoed column never duplicates or loses
 * material. Blocks that break BECAUSE of an edit (a torch on taken stone, tall-grass halves,
 * sugar cane and cactus whose survival is only checked on a scheduled tick) are taken in the same
 * call, without drops, and journalled in the same operation, so undo and borrowed-tier reverts
 * restore them too (3B-T2 review M1-M3).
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

    /** One captured write: where, what was there (state + block entity NBT), what it became. */
    private record Pending(BlockPos pos, BlockState oldState, @Nullable CompoundTag oldBeNbt, BlockState newState,
                           @Nullable BlockSnapshot snapshot) {
        static Pending of(BlockSnapshot snap) {
            return new Pending(snap.getPos().immutable(), snap.getReplacedBlock(), snap.getTag(),
                    snap.getCurrentBlock(), snap);
        }
    }

    private static final int MAX_SEGMENT = 24;
    /** Dependents one write may take with it before the rest is left to the drop window. */
    static final int MAX_DEPENDENTS = 64;
    /** Ticks a drop-suppression window outlives an edit (scheduled-tick dependents; review M3). */
    static final int DROP_LINGER_TICKS = 4;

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
        if (!level.isLoaded(pos)) return false;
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
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) != null) return false;
        return state.isAir() || state.canBeReplaced();
    }

    /** Takes a block out of the world for a construct (remove-to-construct). */
    public Take take(BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (!canBend(pos) || !level.mayInteract(actor, pos)) return new Take(Outcome.REFUSED, state);
        if (!admit(1)) return new Take(Outcome.DEGRADED, state);
        return new Take(transact(pending -> breakRaw(pos, pending)), state);
    }

    /** Digs a block away (fissures, tunnels, craters). Same rules as {@link #take}. */
    public Outcome remove(BlockPos pos, Direction face) {
        return take(pos, face).outcome();
    }

    /**
     * Burns a block away (the lava disc through a wooden door, a plank wall, iron bars). Not for
     * earth: any block without a block entity that is not netherite, taken with no drops and
     * journalled like every other edit. Refused while {@code mobGriefing} is off or in a protected
     * place, and in {@code constructs_only} mode it is {@link Outcome#DEGRADED}.
     */
    public Outcome burnAway(BlockPos pos, Direction face) {
        if (!level.isLoaded(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return Outcome.REFUSED;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || level.getBlockEntity(pos) != null || state.is(EarthBlockTags.PLATINUM)) return Outcome.REFUSED;
        if (!admit(1)) return Outcome.DEGRADED;
        return transact(pending -> breakRaw(pos, pending));
    }

    /** Places a state into air or a replaceable block (a construct resolving on landing). */
    public Outcome place(BlockPos pos, BlockState state, Direction face) {
        if (!isPlaceable(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (level.getBlockState(pos) == state) return Outcome.REFUSED; // nothing would change
        if (!admit(1)) return Outcome.DEGRADED;
        return transact(pending -> placeRaw(pos, state, face, pending));
    }

    /** Changes a bendable block into another state in place (compression, etching, mire, folding). */
    public Outcome convert(BlockPos pos, BlockState to, Direction face) {
        if (!canBend(pos) || !level.mayInteract(actor, pos)) return Outcome.REFUSED;
        if (level.getBlockState(pos) == to) return Outcome.REFUSED;
        if (!admit(1)) return Outcome.DEGRADED;
        return transact(pending -> placeRaw(pos, to, face, pending));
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
        lastOutcome = transact(pending -> {
            for (RaisePlan.Move m : plan.moves()) {
                if (!placeRaw(surface.relative(dir, m.to()), states[-m.from()], dir, pending)) return false;
            }
            for (int offset : plan.vacated()) {
                if (!breakRaw(surface.relative(dir, offset), pending)) return false;
            }
            return true;
        });
        return lastOutcome == Outcome.EDITED ? plan.height() : 0;
    }

    /** Moves one block from {@code from} into the placeable cell {@code to} (ground shift). */
    public Outcome move(BlockPos from, BlockPos to, Direction face) {
        if (!canBend(from) || !isPlaceable(to)) return Outcome.REFUSED;
        if (!level.mayInteract(actor, from) || !level.mayInteract(actor, to)) return Outcome.REFUSED;
        if (!admit(2)) return Outcome.DEGRADED;
        BlockState state = level.getBlockState(from);
        return transact(pending -> placeRaw(to, state, face, pending) && breakRaw(from, pending));
    }

    private boolean admit(int writes) {
        if (!writesAllowed()) return false;
        if (budget.remaining() < writes) { degraded = true; return false; }
        // Count the writes this edit WOULD add: a raise must not overshoot the live cap (minor m2).
        if (mode == EarthConfig.WorldEditMode.REVERTING
                && journal.liveEntries(actor.getUUID()) + writes > EarthConfig.journalCapPerPlayer()) {
            degraded = true;
            return false;
        }
        for (int i = 0; i < writes; i++) budget.take();
        return true;
    }

    /** One all-or-nothing world edit: every write it made is journalled, or none survive. */
    @FunctionalInterface
    private interface Writes {
        boolean apply(List<Pending> pending);
    }

    /**
     * Runs {@code writes}; on a veto OR an exception (a protection listener or a block callback
     * that throws, review M2) every write made so far is rolled back, newest first, and nothing
     * is journalled. On success the writes and every dependent they broke are journalled as one
     * operation and a short drop-suppression window stays open for scheduled-tick dependents.
     */
    private Outcome transact(Writes writes) {
        List<Pending> pending = new ArrayList<>();
        boolean ok;
        try {
            ok = writes.apply(pending);
        } catch (RuntimeException e) {
            AvatarBending.LOGGER.error("Earth edit by {} ({}) threw; rolling back {} write(s)",
                    actor.getGameProfile().getName(), abilityId, pending.size(), e);
            ok = false;
        }
        if (!ok) {
            rollback(pending);
            return Outcome.VETOED;
        }
        commit(pending);
        if (!pending.isEmpty()) {
            EditDropSuppression.linger(level, DROP_LINGER_TICKS,
                    pending.stream().map(Pending::pos).toArray(BlockPos[]::new));
        }
        return Outcome.EDITED;
    }

    /**
     * Place = capture the block snapshots this one {@code setBlock} produces, post
     * {@code onBlockPlace}/{@code onMultiBlockPlace} with the bender as actor and the real face
     * (mirrors 1D's merged {@code FireWorldEdit.place}, R-FWE), restore them on veto; on success
     * replay the deferred {@code onPlace}/neighbour updates and take every dependent with it
     * ({@link #propagate}).
     */
    private boolean placeRaw(BlockPos pos, BlockState state, Direction face, List<Pending> pending) {
        BlockState old = level.getBlockState(pos);
        // Writing a state a cell already holds is not a change: setBlock returns false and
        // captures nothing, which would read as a veto. A raise through uniform stone moves
        // stone onto stone, so this is an expected no-op: nothing posts, nothing is journalled.
        if (old == state) return true;
        int mark = pending.size();
        List<BlockSnapshot> primary = capture(() -> level.setBlock(pos, state, Block.UPDATE_ALL), pending);
        if (primary.isEmpty()) return false; // the chunk refused the change
        for (BlockSnapshot snap : primary) pending.add(Pending.of(snap));
        boolean vetoed = primary.size() > 1
                ? ForgeEventFactory.onMultiBlockPlace(actor, primary, face)
                : ForgeEventFactory.onBlockPlace(actor, primary.get(0), face);
        if (vetoed) {
            // A protection mod vetoed it: undo exactly what this write did (nothing propagated yet).
            rollback(pending.subList(mark, pending.size()));
            return false;
        }
        propagate(primary, pending);
        return true;
    }

    /**
     * Break = post {@code BlockEvent.BreakEvent} BEFORE removal (Forge's cancellable pre-event,
     * the event sees the block still in the world), then air with no drops; dependents follow.
     */
    private boolean breakRaw(BlockPos pos, List<Pending> pending) {
        BlockState old = level.getBlockState(pos);
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, old, actor);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return false;
        List<BlockSnapshot> primary = capture(() -> level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS), pending);
        if (primary.isEmpty()) return false;
        for (BlockSnapshot snap : primary) pending.add(Pending.of(snap));
        propagate(primary, pending);
        return true;
    }

    /**
     * Runs {@code write} with Forge's snapshot capture on and returns exactly what it captured,
     * leaving any enclosing capture intact. If {@code write} throws, what it captured so far is
     * handed to {@code onThrow} first, so the enclosing transaction rolls it back too (M2).
     */
    private List<BlockSnapshot> capture(Runnable write, List<Pending> onThrow) {
        boolean wasCapturing = level.captureBlockSnapshots;
        int already = level.capturedBlockSnapshots.size();
        boolean done = false;
        List<BlockSnapshot> out;
        level.captureBlockSnapshots = true;
        try {
            write.run();
            done = true;
        } finally {
            level.captureBlockSnapshots = wasCapturing;
            List<BlockSnapshot> mine = level.capturedBlockSnapshots.subList(already, level.capturedBlockSnapshots.size());
            out = new ArrayList<>(mine);
            mine.clear();
            if (!done) for (BlockSnapshot snap : out) onThrow.add(Pending.of(snap));
        }
        return out;
    }

    /**
     * Review M1/M3: replays the deferred updates of {@code primary} with capture still ON, so
     * every block that breaks because of the edit (a torch on the taken stone, the other half of
     * tall grass) is itself captured and journalled. A dependent whose survival is only checked
     * on a scheduled tick (sugar cane, cactus) is found by a {@code canSurvive} sweep around each
     * changed cell and taken now, with no drop, instead of popping as an item a tick later.
     * Bounded by {@link #MAX_DEPENDENTS}; anything beyond is left to the lingering drop window.
     */
    private void propagate(List<BlockSnapshot> primary, List<Pending> pending) {
        List<BlockSnapshot> queue = new ArrayList<>(primary);
        int dependents = 0;
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level,
                primary.stream().map(BlockSnapshot::getPos).toArray(BlockPos[]::new))) {
            for (int i = 0; i < queue.size(); i++) {
                BlockSnapshot snap = queue.get(i);
                BlockPos p = snap.getPos();
                List<BlockSnapshot> more = capture(() -> {
                    try (EditDropSuppression.Scope near = EditDropSuppression.open(level, p)) {
                        BlockState oldBlock = snap.getReplacedBlock();
                        BlockState newBlock = level.getBlockState(p);
                        newBlock.onPlace(level, p, oldBlock, false);
                        level.markAndNotifyBlock(p, level.getChunkAt(p), oldBlock, newBlock, snap.getFlag(), 512);
                    }
                }, pending);
                for (BlockSnapshot m : more) {
                    pending.add(Pending.of(m)); // it happened: always journalled / rolled back
                    if (dependents++ < MAX_DEPENDENTS) queue.add(m);
                }
                if (dependents >= MAX_DEPENDENTS) continue;
                for (Direction d : Direction.values()) {
                    BlockPos n = p.relative(d);
                    if (!level.isLoaded(n)) continue;
                    BlockState ns = level.getBlockState(n);
                    if (ns.isAir() || ns.hasBlockEntity() || ns.canSurvive(level, n)) continue;
                    if (dependents >= MAX_DEPENDENTS) break;
                    List<BlockSnapshot> swept = capture(() -> {
                        try (EditDropSuppression.Scope near = EditDropSuppression.open(level, n)) {
                            level.setBlock(n, level.getFluidState(n).createLegacyBlock(),
                                    Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                        }
                    }, pending);
                    for (BlockSnapshot m : swept) {
                        pending.add(Pending.of(m));
                        queue.add(m);
                        dependents++;
                    }
                }
            }
        }
    }

    /** Restores every write of a failed edit, newest first, exactly (state + block entity), no drops. */
    private void rollback(List<Pending> pending) {
        if (pending.isEmpty()) return;
        BlockPos[] touched = pending.stream().map(Pending::pos).toArray(BlockPos[]::new);
        boolean wasRestoring = level.restoringBlockSnapshots;
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, touched)) {
            level.restoringBlockSnapshots = true;
            for (int i = pending.size() - 1; i >= 0; i--) {
                Pending p = pending.get(i);
                try {
                    if (p.snapshot() != null) {
                        p.snapshot().restore(true, false);
                    } else {
                        level.setBlock(p.pos(), p.oldState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
                    }
                } catch (RuntimeException e) {
                    AvatarBending.LOGGER.error("Earth edit rollback failed at {}", p.pos(), e);
                }
            }
        } finally {
            level.restoringBlockSnapshots = wasRestoring;
        }
        pending.clear();
    }

    private void commit(List<Pending> pending) {
        if (pending.isEmpty()) return;
        if (op < 0) op = journal.beginOperation(actor.getUUID(), abilityId);
        for (Pending p : pending) {
            journal.record(op, p.pos(), p.oldState(), p.oldBeNbt(), p.newState());
        }
    }

    @Override
    public void close() {
        if (op >= 0) {
            journal.endOperation(op);
            op = -1L;
        }
    }
}
