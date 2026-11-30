package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class AirTuningTest {
    /** Air spec section 2, in table order, plus Yangchen's (R-SUFFOCATE). */
    static final List<String> FAMILIES = List.of(
            "air_blast", "air_ball", "air_shield", "air_swipe", "air_pull",
            "wind_run", "air_bomb", "breath_of_wind", "directed_funnel", "aircupressure",
            "air_scooter", "air_spout", "tornado", "air_blades", "concussive_wake", "spiritual_projection",
            "yangchen_suffocation");

    /**
     * Every spec input of section 2 that is its own registered id (holds fold into the charge,
     * ruling R4B-HOLD; Wind Run's double-tap is a recast, R4B-CANNONBALL). Spec cross-check.
     */
    static final Map<String, List<String>> SPEC_VARIANTS = Map.ofEntries(
            Map.entry("air_blast", List.of("air_blast_kick", "air_blast_push")),
            Map.entry("air_ball", List.of("air_ball_levitate")),
            Map.entry("air_shield", List.of("air_shield_stance", "air_shield_cocoon")),
            Map.entry("air_swipe", List.of("air_swipe_redirect")),
            Map.entry("air_pull", List.of("air_pull_augment", "air_pull_gather")),
            Map.entry("wind_run", List.of("wind_run_wall", "wind_run_water")),
            Map.entry("air_bomb", List.of("air_bomb_shockwave", "air_bomb_explosion")),
            Map.entry("breath_of_wind", List.of("breath_of_wind_amplify", "breath_of_wind_twisting")),
            Map.entry("directed_funnel", List.of("directed_funnel_aim", "directed_funnel_returning")),
            Map.entry("aircupressure", List.of("aircupressure_catch")),
            Map.entry("air_scooter", List.of("air_scooter_passenger", "air_scooter_wheel")),
            Map.entry("air_spout", List.of("air_spout_levitation", "air_spout_cloud")),
            Map.entry("tornado", List.of("tornado_ride", "tornado_merge")),
            Map.entry("air_blades", List.of("air_blades_staff")),
            Map.entry("concussive_wake", List.of("concussive_wake_wide")),
            Map.entry("spiritual_projection", List.of("spiritual_projection_seek")),
            Map.entry("yangchen_suffocation", List.of()));

    /**
     * Drift E1: ids whose body never reads the cast's charge (so {@code usesCharge()} is false,
     * chi is billed flat and the hint panel shows no hold line). Concussive Wake's power is the
     * laps walked (R4B-LAPS), not the engine charge.
     */
    static final Set<String> UNCHARGED = Set.of(
            "air_shield_stance", "air_shield_cocoon", "air_swipe_redirect", "air_pull_augment",
            "breath_of_wind_amplify", "directed_funnel_aim", "aircupressure_catch", "air_spout_cloud",
            "concussive_wake", "concussive_wake_wide");

    @Test
    void theRosterIsSeventeenFamiliesAndFortyThreeIds() {
        assertEquals(43, AirTuning.ROSTER.size());
        Set<String> ids = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) assertTrue(ids.add(e.id()), "duplicate " + e.id());
        assertEquals(FAMILIES.stream().map(f -> AirTuning.NS + f).toList(),
                AirTuning.roots().stream().map(AirTuning.Entry::id).toList(),
                "family roots in spec order");
    }

    @Test
    void everySpecInputIsARegisteredVariantOfItsFamily() {
        assertEquals(Set.copyOf(FAMILIES), SPEC_VARIANTS.keySet());
        int count = 0;
        for (var f : SPEC_VARIANTS.entrySet()) {
            count += 1 + f.getValue().size();
            Set<String> actual = AirTuning.ROSTER.stream()
                    .filter(e -> e.family().equals(AirTuning.NS + f.getKey()) && e.variant() != AbilityVariant.PRIMARY)
                    .map(AirTuning.Entry::path).collect(Collectors.toSet());
            assertEquals(Set.copyOf(f.getValue()), actual, f.getKey() + " variants");
        }
        assertEquals(43, count);
    }

    @Test
    void everyVariantHangsOffAnEarlierRootWithOneSlotEach() {
        Map<String, AirTuning.Entry> seen = new HashMap<>();
        Map<String, Set<AbilityVariant>> slots = new HashMap<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            if (e.variant() == AbilityVariant.PRIMARY) {
                assertEquals(e.id(), e.family(), e.id() + " is a root and must be its own family");
            } else {
                AirTuning.Entry root = seen.get(e.family());
                assertNotNull(root, e.id() + ": its family must be registered first");
                assertEquals(AbilityVariant.PRIMARY, root.variant());
                assertTrue(e.tier().ordinal() >= root.tier().ordinal(), e.id() + " cannot be below its root's tier");
                assertTrue(e.path().startsWith(root.path() + "_"), e.id() + " is named after its family");
            }
            assertTrue(slots.computeIfAbsent(e.family(), k -> new HashSet<>()).add(e.variant()),
                    e.family() + " has two " + e.variant() + " variants");
            seen.put(e.id(), e);
        }
    }

    @Test
    void tiersFollowTheSpecTablesAndRulingRBracketTier() {
        for (String f : List.of("air_blast", "air_ball", "air_shield", "air_swipe", "air_pull"))
            assertEquals(MasteryTier.NOVICE, AirTuning.of(AirTuning.NS + f).tier(), f);
        for (String f : List.of("wind_run", "air_bomb", "breath_of_wind", "directed_funnel", "aircupressure"))
            assertEquals(MasteryTier.ADEPT, AirTuning.of(AirTuning.NS + f).tier(), f);
        // R-BRACKET-TIER: the six master-bracket techniques are castable before the anointing.
        for (String f : List.of("air_scooter", "air_spout", "tornado", "air_blades", "concussive_wake", "spiritual_projection"))
            assertEquals(MasteryTier.ADEPT, AirTuning.of(AirTuning.NS + f).tier(), f + " must be ADEPT (R-BRACKET-TIER)");
        assertEquals(MasteryTier.MASTER, AirTuning.of("avatarbending:yangchen_suffocation").tier());
        // The spec's own "(master)" inputs - and nothing else is MASTER.
        Set<String> master = Set.of("air_shield_cocoon", "wind_run_water", "air_bomb_explosion", "yangchen_suffocation");
        for (AirTuning.Entry e : AirTuning.ROSTER)
            assertEquals(master.contains(e.path()), e.tier() == MasteryTier.MASTER, e.id());
    }

    @Test
    void everyRowHasCostCooldownAndCanon() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            assertTrue(e.chi() > 0f, e.id() + " must cost chi");
            assertTrue(e.cooldown() > 0, e.id() + " must have a cooldown");
            assertTrue(e.drainPerTick() >= 0f, e.id());
            assertFalse(e.name().isBlank(), e.id());
            assertTrue(e.name().length() <= 48, e.id() + " name must fit the lang limit");
            assertFalse(e.canon().isBlank(), e.id() + " must name its canon technique");
            assertTrue(e.id().startsWith(AirTuning.NS));
        }
    }

    @Test
    void variantNamesKeepTheFamilyColonVariantForm() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            if (e.variant() == AbilityVariant.PRIMARY) continue;
            assertTrue(e.name().startsWith(AirTuning.of(e.family()).name() + ": "), e.id() + ": " + e.name());
        }
    }

    @Test
    void theChargedColumnMarksEveryHoldAndEveryChargeReader() {
        // Drift E1 / R4B-HOLD: the spec's "hold" inputs only work when the engine passes the charge.
        for (String hold : List.of("air_blast", "air_ball", "air_swipe", "breath_of_wind", "tornado", "air_scooter",
                "air_spout", "air_shield", "air_blades", "spiritual_projection", "wind_run", "air_bomb"))
            assertTrue(AirTuning.of(AirTuning.NS + hold).charged(), hold + " is held, so it must use the charge");
        for (AirTuning.Entry e : AirTuning.ROSTER)
            assertEquals(!UNCHARGED.contains(e.path()), e.charged(), e.id() + " charged column");
    }

    @Test
    void windRunRecastsFastEnoughForTheCannonball() {
        // R4B-CANNONBALL: the cannonball is a recast while running, so the cooldown must be shorter
        // than the shortest run.
        assertTrue(AirTuning.of("avatarbending:wind_run").cooldown() < 60);
    }

    @Test
    void attacksEndThePassiveStateButMovementAndDefenceDoNot() {
        // 4A AirCombat.markAttacked is called for offensive casts only (an airbender who shields or runs stays a reed).
        for (String id : AirTuning.NON_OFFENSIVE) AirTuning.of(id); // every listed id is a real row
        for (String attack : List.of("air_blast", "air_blast_kick", "air_ball", "air_shield_stance", "air_swipe",
                "air_swipe_redirect", "air_pull", "air_bomb", "breath_of_wind", "directed_funnel", "aircupressure",
                "tornado", "air_blades", "concussive_wake", "yangchen_suffocation"))
            assertTrue(AirTuning.offensive(AirTuning.NS + attack), attack);
        for (String calm : List.of("wind_run", "air_shield", "air_scooter", "air_spout", "spiritual_projection",
                "tornado_ride", "air_ball_levitate"))
            assertFalse(AirTuning.offensive(AirTuning.NS + calm), calm);
        assertThrows(IllegalArgumentException.class, () -> AirTuning.offensive("avatarbending:fire_fists"));
    }

    @Test
    void unknownIdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> AirTuning.of("avatarbending:fire_fists"));
    }
}
