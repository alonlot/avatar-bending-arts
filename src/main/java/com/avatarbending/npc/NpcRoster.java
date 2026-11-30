package com.avatarbending.npc;

import com.avatarbending.core.MasteryTier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Picks which families an NPC knows (spec 1.1): {@link NpcRank#familiesAt} families of each tier
 * from the nation's pool, chosen deterministically from a seed (the entity's UUID bits) so the same
 * NPC always fights with the same set. Pure: the caller supplies the pool with each family's tier
 * and whether it has any selectable (non-movement) id.
 */
public final class NpcRoster {
    private NpcRoster() {}

    /** One family root the nation can teach, with the tier its root requires. */
    public record PoolEntry(String familyId, MasteryTier tier, boolean selectable) {}

    public static Set<String> pick(List<PoolEntry> pool, NpcRank rank, long seed) {
        Random random = new Random(seed);
        Set<String> picked = new LinkedHashSet<>();
        for (MasteryTier tier : MasteryTier.values()) {
            List<PoolEntry> atTier = new ArrayList<>();
            for (PoolEntry e : pool) if (e.tier() == tier && e.selectable()) atTier.add(e);
            atTier.sort(Comparator.comparing(PoolEntry::familyId)); // stable before shuffling
            java.util.Collections.shuffle(atTier, random);
            int n = Math.min(rank.familiesAt(tier), atTier.size());
            for (int i = 0; i < n; i++) picked.add(atTier.get(i).familyId());
        }
        return picked;
    }
}
