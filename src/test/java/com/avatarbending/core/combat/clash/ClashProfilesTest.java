package com.avatarbending.core.combat.clash;

import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClashProfilesTest {

    @Test
    void everyProfileIsAValidBodyWithSaneNumbers() {
        assertTrue(ClashProfiles.size() >= 50);
        for (String id : ClashProfiles.ids()) {
            ClashProfiles.Profile p = ClashProfiles.get(id).orElseThrow();
            assertTrue(p.element().isBender(), id);
            assertTrue(p.strength() > 0 && p.strength() <= 6, id + " strength " + p.strength());
            assertTrue(p.radius() > 0 && p.radius() <= 3, id + " radius " + p.radius());
            p.body(); // validates
            if (p.shape() == ClashShape.WALL || p.shape() == ClashShape.SHIELD || p.shape() == ClashShape.SPIN) {
                assertTrue(p.strength() >= 3.0, id + ": walls, shields and spins are 3 and more");
            }
            if (p.shape() == ClashShape.SHOT) assertTrue(p.strength() <= 3.0, id + ": a shot is at most 3");
        }
    }

    @Test
    void everyProfileIdIsARealAbility() throws Exception {
        String lang;
        try (InputStream in = ClashProfilesTest.class.getResourceAsStream("/assets/avatarbending/lang/en_us.json")) {
            assertNotNull(in, "lang file");
            lang = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String id : ClashProfiles.ids()) {
            assertTrue(lang.contains("\"ability.avatarbending." + id + "\""), "unknown ability id " + id);
        }
    }

    @Test
    void lookupAcceptsTheNamespaceAndRejectsUnknownIds() {
        assertTrue(ClashProfiles.get("avatarbending:fire_fists").isPresent());
        assertTrue(ClashProfiles.get("fire_fists").isPresent());
        assertTrue(ClashProfiles.get("test_ability").isEmpty());
        assertTrue(ClashProfiles.get(null).isEmpty());
        assertTrue(ClashProfiles.has("earth_wall_rock_shield"));
    }

    @Test
    void lightShotsAreAboutOneAndHeavyOnesTwoToThree() {
        assertEquals(1.0, ClashProfiles.get("fire_fists").orElseThrow().strength());
        assertTrue(ClashProfiles.get("earth_fists_earth_smash").orElseThrow().strength() >= 2.0);
        assertEquals(ClashShape.WALL, ClashProfiles.get("earth_wall").orElseThrow().shape());
        assertEquals(ClashShape.STREAM, ClashProfiles.get("fire_breathing").orElseThrow().shape());
        assertEquals(ClashShape.SPIN, ClashProfiles.get("tornado").orElseThrow().shape());
        assertTrue(ClashProfiles.get("ice_spear").orElseThrow().ice());
        assertEquals(Element.WATER, ClashProfiles.get("water_bullet").orElseThrow().element());
    }

    @Test
    void chargeScalesStrengthFromThreeQuartersToOneAndAHalf() {
        ClashProfiles.Profile p = ClashProfiles.get("fire_fists").orElseThrow();
        assertEquals(0.75, ClashProfiles.scaled(p, 0, false, false).strength(), 1e-9);
        assertEquals(1.5, ClashProfiles.scaled(p, 1, false, false).strength(), 1e-9);
        assertEquals(1.5, ClashProfiles.scaled(p, 7, false, false).strength(), 1e-9);
        assertEquals(0.75, ClashProfiles.scaled(p, Double.NaN, false, false).strength(), 1e-9);
        assertTrue(ClashProfiles.scaled(p, 0.5, true, false).blueFire());
        assertTrue(ClashProfiles.scaled(p, 0.5, false, true).ice());
    }

    @Test
    void aFullChargeSwallowsATapOfTheSameAbility() {
        ClashProfiles.Profile p = ClashProfiles.get("fire_fists").orElseThrow();
        ClashOutcome o = ClashResolver.resolve(ClashProfiles.scaled(p, 1, false, false), ClashProfiles.scaled(p, 0, false, false));
        assertEquals(ClashOutcome.Kind.SWALLOW, o.kind());
    }
}
