package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongToIntFunction;
import java.util.function.Predicate;

/**
 * The earth edit journal's bookkeeping (earth spec 2.2, phase ruling P-12), with no Minecraft
 * types: operations (one per cast) group entries; each entry is an opaque position key, chunk
 * key and payload. Insertion order of {@link #ops} is age order. Not thread-safe: server thread.
 */
public final class EditJournalModel<P> {
    /** Expiry of a permanent operation: it is never restored by time, unload or shutdown. */
    public static final long NEVER = -1L;

    /** {@code abilityId} is diagnostic only (which cast made the edit); null when unknown. */
    public record Entry<P>(long pos, long chunk, P payload, String abilityId) {
        public Entry(long pos, long chunk, P payload) {
            this(pos, chunk, payload, null);
        }
    }

    /**
     * Restore order for a group of entries given newest-first: lowest Y first (supports return
     * before the gravity blocks they carry), stable, so entries at the same Y - and in particular
     * every entry at one position - stay newest-first.
     */
    public static <P> List<Entry<P>> supportsFirst(List<Entry<P>> newestFirst, LongToIntFunction yOf) {
        List<Entry<P>> sorted = new ArrayList<>(newestFirst);
        sorted.sort(Comparator.comparingInt(e -> yOf.applyAsInt(e.pos()))); // List.sort is stable
        return sorted;
    }

    public static final class Op<P> {
        private final long id;
        private final UUID owner;
        private final String abilityId;
        private final long expiryTick;
        private boolean complete;
        private final List<Entry<P>> entries = new ArrayList<>();

        Op(long id, UUID owner, String abilityId, long expiryTick, boolean complete) {
            this.id = id;
            this.owner = owner;
            this.abilityId = abilityId;
            this.expiryTick = expiryTick < 0 ? NEVER : expiryTick;
            this.complete = complete;
        }

        public long id() { return id; }
        public UUID owner() { return owner; }
        public String abilityId() { return abilityId; }
        public long expiryTick() { return expiryTick; }
        public boolean complete() { return complete; }
        public boolean reverting() { return expiryTick != NEVER; }
        public List<Entry<P>> entries() { return Collections.unmodifiableList(entries); }

        /** Newest entry first — the order an operation must be unwound in. */
        public List<Entry<P>> restoreOrder() {
            List<Entry<P>> r = new ArrayList<>(entries);
            Collections.reverse(r);
            return r;
        }

        /** The order this operation must be unwound in: newest first, then supports before what they carry. */
        public List<Entry<P>> restoreOrder(LongToIntFunction yOf) {
            return supportsFirst(restoreOrder(), yOf);
        }
    }

    private final LinkedHashMap<Long, Op<P>> ops = new LinkedHashMap<>();
    private final Map<UUID, Integer> entryCounts = new HashMap<>();
    private final Map<UUID, Integer> liveCounts = new HashMap<>();
    private long nextId = 1L;

    public long begin(UUID owner, String abilityId, long expiryTick) {
        long id = nextId++;
        ops.put(id, new Op<>(id, owner, abilityId, expiryTick, false));
        return id;
    }

    /** Adds an entry to an open operation; false if the operation is unknown or already ended. */
    public boolean record(long opId, long pos, long chunk, P payload, int capPerPlayer) {
        Op<P> op = ops.get(opId);
        if (op == null || op.complete) return false;
        op.entries.add(new Entry<>(pos, chunk, payload, op.abilityId));
        adjust(op, 1);
        evictPermanent(op.owner, Math.max(0, capPerPlayer), opId);
        return true;
    }

    public void end(long opId) {
        Op<P> op = ops.get(opId);
        if (op == null) return;
        op.complete = true;
        if (op.entries.isEmpty()) ops.remove(opId);
    }

    public List<Op<P>> takeNewest(UUID owner, int count) {
        List<Op<P>> taken = new ArrayList<>();
        if (count <= 0) return taken;
        for (Op<P> op : newestFirst()) {
            if (taken.size() >= count) break;
            if (op.complete && op.owner.equals(owner)) taken.add(op); // never an op still being recorded
        }
        taken.forEach(this::remove);
        return taken;
    }

    public List<Op<P>> takeExpired(long now) {
        if (liveCounts.isEmpty()) return new ArrayList<>(); // no reverting entries anywhere
        return select(op -> op.complete && op.reverting() && op.expiryTick <= now);
    }

    public List<Op<P>> takeAllReverting() {
        return select(Op::reverting);
    }

    public List<Op<P>> takeForRecovery() {
        return select(op -> !op.complete || op.reverting());
    }

    /** Removes and returns every reverting entry in one chunk, in {@link #supportsFirst} order. */
    public List<Entry<P>> takeRevertingInChunk(long chunk, LongToIntFunction yOf) {
        List<Entry<P>> taken = new ArrayList<>();
        if (liveCounts.isEmpty()) return taken; // no reverting entries anywhere
        for (Op<P> op : newestFirst()) {
            if (!op.reverting()) continue;
            for (int i = op.entries.size() - 1; i >= 0; i--) {
                Entry<P> e = op.entries.get(i);
                if (e.chunk() == chunk) {
                    taken.add(e);
                    op.entries.remove(i);
                    adjust(op, -1);
                }
            }
            if (op.complete && op.entries.isEmpty()) ops.remove(op.id);
        }
        return supportsFirst(taken, yOf);
    }

    public Set<Long> revertingChunks() {
        Set<Long> chunks = new LinkedHashSet<>();
        for (Op<P> op : ops.values()) {
            if (!op.reverting()) continue;
            for (Entry<P> e : op.entries) chunks.add(e.chunk());
        }
        return chunks;
    }

    public int entries(UUID owner) { return entryCounts.getOrDefault(owner, 0); }
    public int liveEntries(UUID owner) { return liveCounts.getOrDefault(owner, 0); }
    public int opCount() { return ops.size(); }

    /** Oldest first, for serialization. */
    public List<Op<P>> ops() { return List.copyOf(ops.values()); }

    public long nextId() { return nextId; }

    /** Load path: re-inserts an operation exactly as saved. */
    public void restore(long id, UUID owner, String abilityId, long expiryTick, boolean complete,
                        List<Entry<P>> entries) {
        nextId = Math.max(nextId, id + 1);
        if (complete && entries.isEmpty()) return; // nothing to keep; matches end()'s discard of empty ops
        Op<P> op = new Op<>(id, owner, abilityId, expiryTick, complete);
        for (Entry<P> e : entries) op.entries.add(new Entry<>(e.pos(), e.chunk(), e.payload(), abilityId));
        ops.put(id, op);
        adjust(op, op.entries.size());
    }

    public void restoreNextId(long saved) {
        nextId = Math.max(nextId, saved);
    }

    private void evictPermanent(UUID owner, int cap, long protectedOp) {
        if (entries(owner) <= cap) return;
        Iterator<Op<P>> it = ops.values().iterator();
        while (it.hasNext() && entries(owner) > cap) {
            Op<P> op = it.next();
            if (!op.owner.equals(owner) || op.id == protectedOp || !op.complete || op.reverting()) continue;
            it.remove();
            adjust(op, -op.entries.size());
        }
    }

    private void adjust(Op<P> op, int delta) {
        bump(entryCounts, op.owner, delta);
        if (op.reverting()) bump(liveCounts, op.owner, delta);
    }

    private static void bump(Map<UUID, Integer> counts, UUID owner, int delta) {
        counts.compute(owner, (k, v) -> {
            int n = (v == null ? 0 : v) + delta;
            return n <= 0 ? null : n;
        });
    }

    private void remove(Op<P> op) {
        ops.remove(op.id);
        adjust(op, -op.entries.size());
    }

    private List<Op<P>> newestFirst() {
        List<Op<P>> l = new ArrayList<>(ops.values());
        Collections.reverse(l);
        return l;
    }

    private List<Op<P>> select(Predicate<Op<P>> which) {
        List<Op<P>> taken = new ArrayList<>();
        for (Op<P> op : newestFirst()) if (which.test(op)) taken.add(op);
        taken.forEach(this::remove);
        return taken;
    }
}
