package com.avatarbending.npc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Bounded record of an NPC's cast attempts (spec 1.3 step 4): read by GameTests and the debug command. */
public final class NpcCastLog {
    public record Entry(long gameTime, String abilityId, boolean fired, String refusal) {}

    private static final int CAPACITY = 64;
    private final Deque<Entry> entries = new ArrayDeque<>();

    public void add(Entry e) {
        if (entries.size() == CAPACITY) entries.removeFirst();
        entries.addLast(e);
    }

    public List<Entry> entries() { return new ArrayList<>(entries); }

    public void clear() { entries.clear(); }
}
