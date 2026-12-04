package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The earth roster pinned: 41 registrations, 15 families; lavabending (#14) is built (owner ruling, supersedes P-2). */
class EarthRosterTest {
    /** Package-private so EarthLangTest can read the table. */
    record Row(String id, String family, AbilityVariant variant, MasteryTier tier) {}

    private static Row r(String id, String family, AbilityVariant v, MasteryTier t) {
        return new Row("avatarbending:" + id, "avatarbending:" + family, v, t);
    }

    private static final AbilityVariant P = AbilityVariant.PRIMARY, M = AbilityVariant.MODIFIER, S = AbilityVariant.SHIFT;
    private static final MasteryTier N = MasteryTier.NOVICE, A = MasteryTier.ADEPT, X = MasteryTier.MASTER;

    static final List<Row> ROSTER = List.of(
            r("earth_fists", "earth_fists", P, N), r("earth_fists_earth_smash", "earth_fists", M, N),
            r("rock_column", "rock_column", P, N), r("rock_column_ground_shift", "rock_column", M, N),
            r("earth_wall", "earth_wall", P, N), r("earth_wall_rock_shield", "earth_wall", M, N),
            r("earth_wall_earth_shelter", "earth_wall", S, N),
            r("earth_gauntlet", "earth_gauntlet", P, N), r("earth_gauntlet_earth_etching", "earth_gauntlet", M, N),
            r("earth_gauntlet_earth_writing", "earth_gauntlet", S, N),
            r("earthquake_stomp", "earthquake_stomp", P, N), r("earthquake_stomp_earth_bomb", "earthquake_stomp", M, N),
            r("slab_shackles", "slab_shackles", P, A), r("slab_shackles_slab_shackles", "slab_shackles", M, A),
            r("mire", "mire", P, A), r("mire_thick_mud", "mire", M, A), r("mire_mudbending", "mire", S, A),
            r("earth_wave", "earth_wave", P, A), r("earth_wave_outward_surge", "earth_wave", M, A),
            r("earth_wave_earth_elevator", "earth_wave", S, A),
            r("rock_gloves", "rock_gloves", P, A), r("rock_gloves_rock_shoes", "rock_gloves", M, A),
            r("rock_gloves_magnetization", "rock_gloves", S, A),
            r("dust_cloud", "dust_cloud", P, A), r("dust_cloud_summon_the_storm", "dust_cloud", M, A),
            r("dust_cloud_dust_stepping", "dust_cloud", S, A),
            r("sand_spout", "sand_spout", P, A), r("sand_spout_compaction", "sand_spout", M, A),
            r("sand_spout_sail", "sand_spout", S, A),
            r("seismic_sense", "seismic_sense", P, X), r("seismic_sense_truth_seeing", "seismic_sense", M, X),
            r("seismic_sense_cavity_probe", "seismic_sense", S, X),
            r("metalbending", "metalbending", P, X), r("metalbending_creeping_metal", "metalbending", M, X),
            r("metalbending_metal_armor", "metalbending", S, X),
            r("earth_armor", "earth_armor", P, X), r("earth_armor_earth_tunneling", "earth_armor", M, X),
            r("earth_armor_meteor_fall", "earth_armor", S, X),
            r("lavabending", "lavabending", P, X), r("lavabending_lava_moat", "lavabending", M, X),
            r("lavabending_cool_to_stone", "lavabending", S, X));

    @Test
    void theTableHasFortyOneRowsAndFifteenFamilies() {
        assertEquals(41, ROSTER.size());
        Set<String> ids = new HashSet<>();
        Set<String> families = new HashSet<>();
        for (Row row : ROSTER) {
            assertTrue(ids.add(row.id()), "duplicate row " + row.id());
            families.add(row.family());
        }
        assertEquals(15, families.size());
    }

    @Test
    void everyIdIsRegisteredExactlyAsTheTableSays() {
        Abilities.bootstrap();
        for (Row row : ROSTER) {
            Ability a = Abilities.REGISTRY.get(row.id()).orElseThrow(() -> new AssertionError("not registered: " + row.id()));
            assertEquals(row.family(), a.family(), row.id() + " family");
            assertEquals(row.variant(), a.variant(), row.id() + " variant");
            assertEquals(row.tier(), a.requiredTier(), row.id() + " tier");
            assertEquals(Element.EARTH, a.element(), row.id() + " element");
        }
    }

    @Test
    void noEarthAbilityIsRegisteredOutsideTheTable() {
        Abilities.bootstrap();
        Set<String> expected = new HashSet<>();
        for (Row row : ROSTER) expected.add(row.id());
        Set<String> registered = new HashSet<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.EARTH)) registered.add(a.id());
        assertEquals(expected, registered);
    }

    @Test
    void theMasterGateIdsAreFixedIds() {
        Abilities.bootstrap();
        for (String id : List.of("avatarbending:seismic_sense", "avatarbending:earth_armor", "avatarbending:metalbending",
                "avatarbending:lavabending")) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError(id + " is taught by this exact id"));
            assertEquals(MasteryTier.MASTER, a.requiredTier(), id);
        }
    }

    @Test
    void thereAreFifteenEarthFamiliesIncludingLavabending() {
        Abilities.bootstrap();
        Set<String> expected = new HashSet<>();
        for (Row row : ROSTER) expected.add(row.family());
        Set<String> roots = new HashSet<>();
        for (Ability root : Abilities.REGISTRY.familyRoots(Element.EARTH)) {
            roots.add(root.id());
        }
        assertEquals(expected, roots);
        assertEquals(15, roots.size());
        assertTrue(Abilities.REGISTRY.get("avatarbending:lavabending").isPresent(), "lavabending is built");
    }
}
