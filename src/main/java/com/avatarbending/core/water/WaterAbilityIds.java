package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * The Phase 2 waterbending roster exactly as the architecture contract's "Ability ids" table
 * lists it: sixteen families, each a root (L tap / hold L), an R (MODIFIER chord) variant and a
 * shift (sneak chord) variant — bloodbending has no shift variant. Names are id paths without the
 * namespace, the same form {@code WaterProgression.NOVICE_FAMILIES} uses. Pure: no Minecraft types.
 */
public final class WaterAbilityIds {
    public static final String NAMESPACE = "avatarbending";

    public static final String WATER_BULLET_SNOWBALL = "water_bullet_snowball";
    public static final String WATER_WHIP_KICK = "water_whip_kick";
    public static final String WATER_RINGS_SUSPEND_RAIN = "water_rings_suspend_rain";
    public static final String PHASE_CHANGE = "phase_change";
    public static final String PHASE_CHANGE_COUNTER = "phase_change_counter";
    public static final String PLANTBENDING_LIQUIDS = "plantbending_liquids";
    public static final String BLOODBENDING = "bloodbending";

    /** One row of the contract table. {@code shift} is null only for bloodbending. */
    public record Family(int number, String root, MasteryTier tier, String modifier, String shift) {
        public List<String> names() {
            List<String> out = new ArrayList<>(3);
            out.add(root);
            out.add(modifier);
            if (shift != null) out.add(shift);
            return Collections.unmodifiableList(out);
        }
    }

    public static final List<Family> FAMILIES = List.of(
            new Family(1, "stream_the_water", MasteryTier.NOVICE, "stream_the_water_freeze", "stream_the_water_return"),
            new Family(2, "water_bullet", MasteryTier.NOVICE, "water_bullet_frozen", "water_bullet_snowball"),
            new Family(3, "water_whip", MasteryTier.NOVICE, "water_whip_ice", "water_whip_kick"),
            new Family(4, "water_shield", MasteryTier.NOVICE, "water_shield_ice_wall", "water_shield_sphere"),
            new Family(5, "ice_claws", MasteryTier.NOVICE, "ice_claws_darts", "ice_claws_gauntlet"),
            new Family(6, "water_cloak", MasteryTier.ADEPT, "water_cloak_octopus", "water_cloak_ice_spears"),
            new Family(7, "ice_spear", MasteryTier.ADEPT, "ice_spear_discs", "ice_spear_anchor"),
            new Family(8, "ice_prison", MasteryTier.ADEPT, "ice_prison_encase", "ice_prison_line"),
            new Family(9, "ice_sled", MasteryTier.ADEPT, "ice_sled_ramp", "ice_sled_mist_step"),
            new Family(10, "ice_breath", MasteryTier.ADEPT, "ice_breath_steam", "ice_breath_condense"),
            new Family(11, "water_spout", MasteryTier.ADEPT, "water_spout_drill", "water_spout_maelstrom"),
            new Family(12, "water_rings", MasteryTier.ADEPT, "water_rings_razor", "water_rings_suspend_rain"),
            new Family(13, "phase_change", MasteryTier.MASTER, "phase_change_counter", "phase_change_tunnel"),
            new Family(14, "healing", MasteryTier.MASTER, "healing_ally", "healing_cleanse"),
            new Family(15, "plantbending", MasteryTier.MASTER, "plantbending_drain", "plantbending_liquids"),
            new Family(16, "bloodbending", MasteryTier.MASTER, "bloodbending_marionette", null));

    /**
     * Casts that count as "the next offensive ability" for the push-and-pull passive (spec 2.1):
     * everything that strikes, binds or cuts. Shields and rings OPEN the window; mobility,
     * healing and phase change neither open nor consume it.
     */
    private static final Set<String> OFFENSIVE = Set.of(
            "water_bullet", "water_bullet_frozen", "water_bullet_snowball",
            "water_whip", "water_whip_ice", "water_whip_kick",
            "ice_claws", "ice_claws_darts",
            "water_cloak_octopus", "water_cloak_ice_spears",
            "ice_spear", "ice_spear_discs",
            "ice_prison", "ice_prison_encase", "ice_prison_line",
            "ice_breath",
            "water_spout_drill", "water_spout_maelstrom",
            "water_rings_razor",
            "plantbending", "bloodbending", "bloodbending_marionette");

    private WaterAbilityIds() {}

    public static String id(String name) { return NAMESPACE + ":" + name; }

    /** Strips a namespace if present: {@code avatarbending:ice_sled -> ice_sled}. */
    public static String name(String idOrName) {
        int colon = idOrName.indexOf(':');
        return colon < 0 ? idOrName : idOrName.substring(colon + 1);
    }

    public static Family familyOf(String idOrName) {
        String n = name(idOrName);
        for (Family f : FAMILIES) if (f.names().contains(n)) return f;
        throw new IllegalArgumentException("not a waterbending ability: " + idOrName);
    }

    public static List<String> allNames() {
        List<String> out = new ArrayList<>();
        for (Family f : FAMILIES) out.addAll(f.names());
        return Collections.unmodifiableList(out);
    }

    public static boolean isOffensive(String idOrName) { return OFFENSIVE.contains(name(idOrName)); }
}
