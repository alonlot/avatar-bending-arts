package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The 14 earthbending ability families, by tier (earth spec 3; ids FIXED by
 * .superpowers/sdd/phase-3/interfaces.md, abilities produced by Plan 3B). Lavabending is
 * deferred to Phase 5 (P-2) and has no scroll. Pure: shared by EarthItems and the loot tests.
 */
public final class EarthScrollFamilies {
    /** Common scrolls: Earth Fists, Rock Column, Earth Wall, Earth Gauntlet, Earthquake Stomp. */
    public static final List<String> NOVICE =
            List.of("earth_fists", "rock_column", "earth_wall", "earth_gauntlet", "earthquake_stomp");
    /** Rare scrolls: Slab Shackles, Mire, Earth Wave, Rock Gloves, Dust Cloud, Sand Spout. */
    public static final List<String> ADEPT =
            List.of("slab_shackles", "mire", "earth_wave", "rock_gloves", "dust_cloud", "sand_spout");
    /** Taught by the master only (P-5): registered, never looted. */
    public static final List<String> MASTER = List.of("seismic_sense", "metalbending", "earth_armor");

    private EarthScrollFamilies() {}

    public static List<String> all() {
        List<String> all = new ArrayList<>(NOVICE);
        all.addAll(ADEPT);
        all.addAll(MASTER);
        return Collections.unmodifiableList(all);
    }

    public static String abilityId(String family) {
        return "avatarbending:" + family;
    }

    public static String itemPath(String family) {
        return "scroll_" + family;
    }
}
