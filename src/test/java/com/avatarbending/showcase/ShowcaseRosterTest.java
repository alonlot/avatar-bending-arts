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
    void unknownTargetsAreEmpty() {
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, "no_such_ability").isEmpty());
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, "").isEmpty());
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, null).isEmpty());
    }

    /** Water lane scenes (WaterScenes): each name is one staged take recorded under scene_<name>/. */
    @Test
    void everyWaterSceneIsOneStagedTakeWithAFiniteCamera() {
        Set<String> expected = Set.of("water_healing", "water_drill", "water_rite", "water_lock",
                "water_view_agna_qela", "water_view_southern_village_raided", "water_view_southern_village_rebuilt",
                "water_view_foggy_swamp_village", "water_view_banyan_grove_tree", "water_view_fire_nation_prison");
        assertEquals(expected, WaterScenes.NAMES);
        for (String name : expected) {
            List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "scene:" + name);
            assertEquals(1, takes.size(), name);
            ShowcaseRoster.Take take = takes.get(0);
            assertEquals("scene:" + name, take.profile());
            assertEquals("scene_" + name, take.familyDir());
            assertTrue(WaterScenes.owns(take.profile()), name);
            assertFalse(FireScenes.owns(take.profile()), name);
            double[] cam = WaterScenes.camera(take);
            assertEquals(7, cam.length);
            for (double c : cam) assertTrue(Double.isFinite(c), name);
            assertTrue(cam[6] > 20 && cam[6] < 100, "vertical fov of " + name);
            assertTrue(WaterScenes.sceneTicks(take) > 0 && WaterScenes.settleTicks(take) >= 20, name);
            assertTrue(WaterScenes.renderDistance(take) >= 6, name);
        }
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_nope").isEmpty());
        assertEquals(2, ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_healing,scene:water_lock").size());
    }

    @Test
    void waterViewsAndTrialsNeedTheRenderDistanceTheirBuildNeeds() {
        ShowcaseRoster.Take city = ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_view_agna_qela").get(0);
        ShowcaseRoster.Take hut = ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_healing").get(0);
        assertTrue(WaterScenes.renderDistance(city) >= 12, "a 112-block city is 7 chunks wide and viewed from afar");
        assertTrue(WaterScenes.settleTicks(city) > WaterScenes.settleTicks(hut), "big builds settle longer");
        assertEquals(0, WaterScenes.renderDistance(ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists").get(0)));
    }
}
