package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Due-time queue of placed ice (D2). One live entry per block position (packed as
 * {@code BlockPos.asLong}); re-scheduling a position replaces its entry and the stale heap node is
 * skipped when it surfaces. Pure: no Minecraft types, so the ordering rules are unit tested.
 */
public final class MeltQueue {
    /**
     * @param revertToWater true when the ice froze a water source and must melt back to one
     * @param packed        the ice placed was packed ice (the ticker melts only the exact block it placed)
     */
    public record Entry(long pos, long dueTick, boolean revertToWater, boolean packed) {
        public Entry(long pos, long dueTick, boolean revertToWater) { this(pos, dueTick, revertToWater, false); }
    }

    private final Map<Long, Entry> byPos = new HashMap<>();
    private final PriorityQueue<Entry> byDue = new PriorityQueue<>(Comparator.comparingLong(Entry::dueTick));

    public void schedule(long pos, long dueTick, boolean revertToWater) {
        schedule(pos, dueTick, revertToWater, false);
    }

    public void schedule(long pos, long dueTick, boolean revertToWater, boolean packed) {
        Entry e = new Entry(pos, dueTick, revertToWater, packed);
        byPos.put(pos, e);
        byDue.add(e);
    }

    public boolean cancel(long pos) { return byPos.remove(pos) != null; }

    public boolean isScheduled(long pos) { return byPos.containsKey(pos); }

    /** Removes and returns at most {@code max} live entries whose due tick is at or before {@code now}. */
    public List<Entry> pollDue(long now, int max) {
        List<Entry> out = new ArrayList<>();
        while (out.size() < max && !byDue.isEmpty() && byDue.peek().dueTick() <= now) {
            Entry e = byDue.poll();
            if (byPos.get(e.pos()) == e) {
                byPos.remove(e.pos());
                out.add(e);
            }
        }
        return out;
    }

    public int size() { return byPos.size(); }

    public void clear() {
        byPos.clear();
        byDue.clear();
    }

    public List<Entry> entries() { return new ArrayList<>(byPos.values()); }
}
