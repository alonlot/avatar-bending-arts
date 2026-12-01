package com.avatarbending.showcase;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ShowcaseRosterTest {

    @BeforeAll
    static void boot() {
        Abilities.bootstrap();
    }

    @Test
    void aChargedFamilyRootGetsATapAndAFullHold() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists");
        assertEquals(2, takes.size(), takes.toString());
        assertEquals("tap", takes.get(0).holdKind());
        assertEquals(ShowcaseRoster.TAP_TICKS, takes.get(0).holdTicks());
        assertEquals("full", takes.get(1).holdKind());
        assertTrue(ShowcaseRoster.FULL_TICKS > com.avatarbending.core.ChargeClock.MAX_CHARGE_TICKS);
        assertEquals("fire_fists", takes.get(0).familyDir());
        assertEquals("primary_tap", takes.get(0).variantDir());
        assertEquals(Element.FIRE, takes.get(0).element());
    }

    @Test
    void aFamilyListsEveryVariantItHasAndNoOther() {
        for (Ability root : Abilities.REGISTRY.familyRoots(Element.FIRE)) {
            List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, root.id());
            Set<String> ids = new HashSet<>();
            for (ShowcaseRoster.Take t : takes) {
                ids.add(t.abilityId());
                assertEquals(root.id(), t.family());
                assertEquals(t.abilityId(), Abilities.REGISTRY.resolve(root.id(), t.variant()),
                        "the variant key held at release must resolve to the take's ability");
                Ability a = Abilities.REGISTRY.get(t.abilityId()).orElseThrow();
                if (t.holdKind().equals("full")) assertTrue(a.usesCharge(), t.toString());
            }
            for (AbilityVariant v : AbilityVariant.values()) {
                String id = Abilities.REGISTRY.resolve(root.id(), v);
                if (v == AbilityVariant.PRIMARY || !id.equals(root.id())) {
                    assertTrue(ids.contains(id), root.id() + " is missing its " + v + " take");
                }
            }
        }
    }

    @Test
    void aVariantIdRecordsOnlyThatVariant() {
        List<ShowcaseRoster.Take> takes =
                ShowcaseRoster.build(Abilities.REGISTRY, "avatarbending:jet_propulsion_wall_run");
        assertFalse(takes.isEmpty());
        for (ShowcaseRoster.Take t : takes) {
            assertEquals("avatarbending:jet_propulsion_wall_run", t.abilityId());
            assertEquals(AbilityVariant.SHIFT, t.variant());
            assertEquals(ShowcaseRoster.PROFILE_WALL_AHEAD, t.profile());
        }
    }

    @Test
    void elementAllAndCommaListsCoverTheSameTakesWithoutDuplicates() {
        List<ShowcaseRoster.Take> fire = ShowcaseRoster.build(Abilities.REGISTRY, "fire");
        List<ShowcaseRoster.Take> all = ShowcaseRoster.build(Abilities.REGISTRY, "all");
        assertTrue(all.containsAll(fire));
        assertEquals(fire.size(), new HashSet<>(fire).size());
        List<ShowcaseRoster.Take> list = ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists, fire_stream,fire_fists");
        assertEquals(ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists").size()
                + ShowcaseRoster.build(Abilities.REGISTRY, "fire_stream").size(), list.size());
    }

    @Test
    void metalbendingIsStagedWithMetalAndRecordsTheSpoolTakes() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "metalbending");
        List<String> labels = takes.stream().map(t -> t.abilityId() + "/" + t.variantDir() + "/" + t.profile()).toList();
        assertTrue(labels.contains("avatarbending:metalbending/primary_tap/" + ShowcaseRoster.PROFILE_METAL_HURL), labels.toString());
        assertTrue(labels.contains("avatarbending:metalbending/primary_full/" + ShowcaseRoster.PROFILE_METAL_HURL), labels.toString());
        assertTrue(labels.contains("avatarbending:metalbending/primary_tap_spool/" + ShowcaseRoster.PROFILE_METAL_GRAPPLE), labels.toString());
        assertTrue(labels.contains("avatarbending:metalbending_creeping_metal/modifier_tap/" + ShowcaseRoster.PROFILE_METAL_RIPPLE), labels.toString());
        assertTrue(labels.contains("avatarbending:metalbending_metal_armor/shift_tap/" + ShowcaseRoster.PROFILE_METAL_ARMOR), labels.toString());
        assertTrue(labels.contains("avatarbending:metalbending_metal_armor/shift_tap_spool/" + ShowcaseRoster.PROFILE_METAL_SKATE), labels.toString());
        assertEquals(new java.util.HashSet<>(labels).size(), labels.size(), "every take records to its own directory");
    }

    @Test
    void unknownTargetsAreEmpty() {
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, "no_such_ability").isEmpty());
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, "").isEmpty());
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, null).isEmpty());
    }

    @Test
    void earthWaveElevatorRecordsTheWallClimbAndTheStairFold() {
        List<ShowcaseRoster.Take> takes =
                ShowcaseRoster.build(Abilities.REGISTRY, "avatarbending:earth_wave_earth_elevator");
        assertEquals(2, takes.size(), takes.toString());
        assertEquals(ShowcaseRoster.PROFILE_WALL_AHEAD, takes.get(0).profile());
        assertEquals("shift_tap", takes.get(0).variantDir());
        assertEquals(ShowcaseRoster.PROFILE_STAIRCASE_AHEAD, takes.get(1).profile());
        assertEquals("shift_tap_stairs", takes.get(1).variantDir());
        assertEquals(ShowcaseRoster.TAP_TICKS, takes.get(1).holdTicks());
    }

    @Test
    void airBombsPrimaryIsStagedOnALedgeItsVariantsAreNot() {
        for (ShowcaseRoster.Take t : ShowcaseRoster.build(Abilities.REGISTRY, "air_bomb")) {
            String expected = t.abilityId().equals("avatarbending:air_bomb")
                    ? ShowcaseRoster.PROFILE_LEDGE : ShowcaseRoster.PROFILE_DEFAULT;
            assertEquals(expected, t.profile(), t.toString());
        }
        assertEquals(6, ShowcaseRoster.build(Abilities.REGISTRY, "air_bomb").size(), "three charged variants, tap + full");
    }

    @Test
    void concussiveWakeIsFilmedStandingAndAfterWalkingItsLaps() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "concussive_wake");
        assertEquals(4, takes.size(), "two variants, a standing tap and a laps take each");
        for (ShowcaseRoster.Take t : takes) {
            if (t.holdKind().equals("laps")) {
                assertEquals(ShowcaseRoster.PROFILE_CIRCLE, t.profile());
                assertEquals(ShowcaseRoster.CIRCLE_HOLD_TICKS, t.holdTicks());
            } else {
                assertEquals(ShowcaseRoster.PROFILE_DEFAULT, t.profile());
            }
        }
    }
}
