package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Which water roots have scrolls, and at what tier (architecture contract ability table; water
 * spec section 2). Twelve Novice/Adept roots get a {@code scroll_<root>} item (registered by lane-npc-avatar's
 * ElementScrolls, coordinator ruling N-5; this table places them in loot and checks the sites); the three
 * trial-taught masters (healing, phase_change, plantbending) are never placed in Plan C loot; bloodbending's only
 * scroll is Hama's (ruling C-3). Pure: {@link MasteryTier} is the mod's own enum.
 *
 * <p>Ruling C-4: scrolls learn through this table rather than {@code Abilities.REGISTRY}, so they
 * work (and are GameTested) before Plan D registers the abilities. AM-10: the roots and tiers are
 * read from {@link WaterAbilityIds#FAMILIES} (the contract table), never re-typed, so the scroll
 * tier and Plan D's {@code requiredTier()} come from one source.
 */
public final class WaterScrollCatalog {

    public static final String BLOODBENDING = WaterAbilityIds.BLOODBENDING;
    /** Hama's scroll is the only bloodbending scroll (ruling C-3). */
    public static final String HAMA_SCROLL = "hama_scroll";

    private static final Set<String> TRIAL_TAUGHT = Set.of("healing", WaterAbilityIds.PHASE_CHANGE, "plantbending");

    private static final Map<String, MasteryTier> SCROLLS;

    static {
        Map<String, MasteryTier> m = new LinkedHashMap<>();
        for (WaterAbilityIds.Family family : WaterAbilityIds.FAMILIES) {
            if (!TRIAL_TAUGHT.contains(family.root())) m.put(family.root(), family.tier());
        }
        SCROLLS = Collections.unmodifiableMap(m);
    }

    private WaterScrollCatalog() {}

    /** Every root that has a scroll, bloodbending included, in contract order. */
    public static Map<String, MasteryTier> all() { return SCROLLS; }

    public static MasteryTier tierOf(String root) {
        MasteryTier tier = SCROLLS.get(root);
        if (tier == null) throw new IllegalArgumentException("no water scroll for " + root);
        return tier;
    }

    public static List<String> ofTier(MasteryTier tier) {
        return SCROLLS.entrySet().stream().filter(e -> e.getValue() == tier)
                .map(Map.Entry::getKey).collect(Collectors.toList());
    }

    /** The masters taught only by trials (healing hut, full-moon rite, banyan elder). */
    public static boolean trialTaught(String root) {
        return TRIAL_TAUGHT.contains(root);
    }

    /** The registry name of the one scroll item that teaches {@code root}. */
    public static String itemName(String root) {
        tierOf(root);
        return BLOODBENDING.equals(root) ? HAMA_SCROLL : "scroll_" + root;
    }

    public static String abilityId(String root) {
        return WaterAbilityIds.id(root);
    }
}
