package com.avatarbending.showcase;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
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
            assertEquals(ShowcaseRoster.PROFILE_WALL_SIDE, t.profile());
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
    void blowtorchHasAnExtraTakeAgainstIronThatNoOtherTakeShares() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "avatarbending:flame_knives_blowtorch");
        assertEquals(2, takes.size());
        assertEquals("modifier_tap", takes.get(0).variantDir());
        assertEquals(ShowcaseRoster.PROFILE_DEFAULT, takes.get(0).profile());
        assertEquals("modifier_tap_iron", takes.get(1).variantDir());
        assertEquals(ShowcaseRoster.PROFILE_IRON_TORCH, takes.get(1).profile());
    }

    @Test
    void lavabendingHasAStagingForEveryTakeAndTheHoldIsTheColumn() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "lavabending");
        List<String> labels = takes.stream().map(t -> t.abilityId() + "/" + t.variantDir() + "/" + t.profile()).toList();
        assertEquals(4, takes.size(), labels.toString());
        assertTrue(labels.contains("avatarbending:lavabending/primary_tap/" + ShowcaseRoster.PROFILE_LAVA_DISC), labels.toString());
        assertTrue(labels.contains("avatarbending:lavabending/primary_full/" + ShowcaseRoster.PROFILE_LAVA_COLUMN), labels.toString());
        assertTrue(labels.contains("avatarbending:lavabending_lava_moat/modifier_tap/" + ShowcaseRoster.PROFILE_LAVA_MOAT), labels.toString());
        assertTrue(labels.contains("avatarbending:lavabending_cool_to_stone/shift_tap/" + ShowcaseRoster.PROFILE_LAVA_COOL), labels.toString());
        takes.forEach(t -> assertEquals("avatarbending:lavabending", t.family()));
        assertEquals(new java.util.HashSet<>(labels).size(), labels.size(), "every take records to its own directory");
    }

    @Test
    void theColumnTakeLooksDownAtTheGroundUnderTheFirstDummy() {
        assertEquals(13.0f, ShowcaseStage.pitchToGround(7.0), 0.1f);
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
        Set<String> registered = new HashSet<>(WaterScenes.NAMES); // touch WaterScenes first: it registers the trailer views
        Set<String> trailer = TrailerScenes.NAMES;
        assertTrue(Collections.disjoint(expected, trailer), "water and trailer names must not overlap");
        registered.removeAll(trailer);
        // Trailer story scenes (StoryScenes) register through the same hook; each is one staged take too.
        Set<String> story = new HashSet<>();
        for (String n : registered) if (n.startsWith("story_")) story.add(n);
        assertEquals(Set.of("story_dawn", "story_raid", "story_defend_earth", "story_defend_water",
                "story_defend_air", "story_avatar"), story);
        for (String name : story) assertOneStagedTake(name);
        registered.removeAll(story);
        // Fight-feel duel scenes (DuelScenes) register through the same hook too.
        Set<String> duels = new HashSet<>();
        for (String n : registered) if (n.startsWith("duel_")) duels.add(n);
        assertEquals(Set.of("duel_agni_kai", "duel_fire_water", "duel_earth_air", "duel_avatar_fire"), duels);
        for (String name : duels) assertOneStagedTake(name);
        registered.removeAll(duels);
        assertEquals(expected, registered);
        for (String name : expected) assertOneStagedTake(name);
        assertTrue(ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_nope").isEmpty());
        assertEquals(2, ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_healing,scene:water_lock").size());
    }

    /** Trailer structure views (TrailerScenes): registered through the water lane's view hook. */
    @Test
    void everyTrailerViewIsOneStagedTakeWithAFiniteCamera() {
        assertFalse(WaterScenes.NAMES.isEmpty()); // initialises WaterScenes, which registers the trailer views
        assertEquals(Set.of("trailer_view_omashu", "trailer_view_omashu_close", "trailer_view_summit_temple",
                "trailer_view_summit_temple_close", "trailer_view_caldera_town", "trailer_view_earth_rumble"),
                TrailerScenes.NAMES);
        assertTrue(WaterScenes.NAMES.containsAll(TrailerScenes.NAMES));
        for (String name : TrailerScenes.NAMES) assertOneStagedTake(name);
    }

    private static void assertOneStagedTake(String name) {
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

    @Test
    void waterViewsAndTrialsNeedTheRenderDistanceTheirBuildNeeds() {
        ShowcaseRoster.Take city = ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_view_agna_qela").get(0);
        ShowcaseRoster.Take hut = ShowcaseRoster.build(Abilities.REGISTRY, "scene:water_healing").get(0);
        assertTrue(WaterScenes.renderDistance(city) >= 12, "a 112-block city is 7 chunks wide and viewed from afar");
        assertTrue(WaterScenes.settleTicks(city) > WaterScenes.settleTicks(hut), "big builds settle longer");
        assertEquals(0, WaterScenes.renderDistance(ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists").get(0)));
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

    @Test
    void returningWindIsFilmedRacingItsLapsAndTheTapKeepsTheStandingHold() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "avatarbending:directed_funnel_returning");
        assertEquals(2, takes.size(), takes.toString());
        for (ShowcaseRoster.Take t : takes) {
            assertEquals(ShowcaseRoster.PROFILE_ARROWS_RACE, t.profile());
            if (t.holdKind().equals("full")) {
                assertEquals(ShowcaseRoster.RACE_HOLD_TICKS, t.holdTicks(), "the full take is the race");
            } else {
                assertEquals(ShowcaseRoster.TAP_TICKS, t.holdTicks());
            }
        }
        assertTrue(ShowcaseRoster.RACE_LAPS >= 3 && ShowcaseRoster.RACE_LAPS <= 4, "3-4 laps (spec)");
        // a sprint covers ~0.28 blocks/tick: the circle's radius is v / (turn per tick)
        double turnPerTick = Math.toRadians(360.0 * ShowcaseRoster.RACE_LAPS / ShowcaseRoster.RACE_HOLD_TICKS);
        double radius = 0.28 / turnPerTick;
        assertTrue(radius > 0.5 && radius < 2.5, "a tight circle, radius " + radius);
    }

    @Test
    void everyAirVariantThatActsOnSomethingIsStagedWithIt() {
        String[][] staged = {
                {"avatarbending:air_swipe_redirect", ShowcaseRoster.PROFILE_SWIPE_INCOMING},
                {"avatarbending:air_pull_augment", ShowcaseRoster.PROFILE_AUGMENT_THROWN},
                {"avatarbending:directed_funnel_aim", ShowcaseRoster.PROFILE_FUNNEL_PLACED},
                {"avatarbending:air_blades_staff", ShowcaseRoster.PROFILE_AIR_STAFF},
                {"avatarbending:breath_of_wind_amplify", ShowcaseRoster.PROFILE_CHIMES},
                {"avatarbending:air_ball_levitate", ShowcaseRoster.PROFILE_LEVITATE_LOAD},
                {"avatarbending:aircupressure_catch", ShowcaseRoster.PROFILE_BULLETS_INCOMING},
        };
        for (String[] row : staged) {
            List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, row[0]);
            assertFalse(takes.isEmpty(), row[0]);
            for (ShowcaseRoster.Take t : takes) assertEquals(row[1], t.profile(), t.toString());
        }
    }

    @Test
    void theShieldStanceGatherAndMergeTakesAreStagedWithWhatTheyActOn() {
        String[][] staged = {
                {"avatarbending:air_shield", ShowcaseRoster.PROFILE_BLASTS_INCOMING},
                {"avatarbending:air_shield_stance", ShowcaseRoster.PROFILE_STANCE_BLOW},
                {"avatarbending:air_pull_gather", ShowcaseRoster.PROFILE_ITEMS_SCATTERED},
                {"avatarbending:tornado_merge", ShowcaseRoster.PROFILE_ALLY_FUNNEL},
                {"avatarbending:air_spout_cloud", ShowcaseRoster.PROFILE_CLOUD_MOB},
                {"avatarbending:breath_of_wind_twisting", ShowcaseRoster.PROFILE_SHOUT_NEAR},
                {"avatarbending:spiritual_projection_seek", ShowcaseRoster.PROFILE_SPIRIT_BOND},
        };
        for (String[] row : staged) {
            List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, row[0]);
            assertFalse(takes.isEmpty(), row[0]);
            for (ShowcaseRoster.Take t : takes) {
                if (t.abilityId().equals(row[0])) assertEquals(row[1], t.profile(), t.toString());
            }
        }
    }
}
