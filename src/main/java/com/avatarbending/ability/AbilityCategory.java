package com.avatarbending.ability;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * How the loadout screen groups abilities. Pure (no Minecraft types). {@link #of(String)} is the
 * hand-made role of a family root; {@link #forAbility(Ability)} is what the screen shows: any root
 * that needs the MASTER tier is grouped under {@link #MASTER}, computed from the tier, never listed.
 */
public enum AbilityCategory {
    ATTACK, DEFENCE, MOBILITY, UTILITY, MASTER;

    private static final Map<String, AbilityCategory> TABLE = new HashMap<>();

    private static void put(AbilityCategory c, String... paths) {
        for (String p : paths) TABLE.put(p, c);
    }

    static {
        put(ATTACK,
                // fire
                "fire_fists", "fire_stream", "fire_blade", "fireball_barrage", "fire_whip", "fire_breathing",
                "flame_knives", "lightning", "leg_forms", "combustion",
                // water
                "water_bullet", "water_whip", "ice_spear", "ice_claws", "ice_breath", "water_rings", "bloodbending",
                // earth
                "earth_fists", "earth_gauntlet", "rock_gloves", "rock_column", "earthquake_stomp", "earth_wave",
                "lavabending",
                // air
                "air_blast", "air_ball", "air_swipe", "air_blades", "air_bomb", "concussive_wake", "tornado",
                "yangchen_suffocation");
        put(DEFENCE,
                "flame_shield", "blazing_ring", "water_shield", "water_cloak", "earth_wall", "earth_armor",
                "dust_cloud", "air_shield");
        put(MOBILITY,
                "jet_propulsion", "flame_charge", "water_spout", "ice_sled", "sand_spout", "wind_run",
                "air_scooter", "air_spout");
        put(UTILITY,
                "healing", "plantbending", "phase_change", "stream_the_water", "ice_prison", "seismic_sense",
                "metalbending", "mire", "slab_shackles", "air_pull", "aircupressure", "breath_of_wind",
                "directed_funnel", "spiritual_projection");
    }

    /** The hand-made role of a family root by id path (e.g. {@code fire_fists}); null when unknown. */
    public static AbilityCategory of(String familyPath) {
        if (familyPath == null) return null;
        int colon = familyPath.indexOf(':');
        return TABLE.get(colon >= 0 ? familyPath.substring(colon + 1) : familyPath);
    }

    /** The group the screen files this root under: MASTER for a MASTER-tier root, else its role (UTILITY if unlisted). */
    public static AbilityCategory forAbility(Ability root) {
        if (root.requiredTier() == com.avatarbending.core.MasteryTier.MASTER) return MASTER;
        AbilityCategory c = of(root.translationKey());
        return c == null ? UTILITY : c;
    }

    /** Read-only view of the table, for tests. */
    public static Map<String, AbilityCategory> table() { return Collections.unmodifiableMap(TABLE); }

    public String langKey() { return "gui.avatarbending.category." + name().toLowerCase(java.util.Locale.ROOT); }
}
