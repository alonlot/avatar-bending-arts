package com.avatarbending.showcase;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.Element;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GearTakesTest {
    @BeforeAll
    static void boot() { Abilities.bootstrap(); }

    @Test
    void airGearListsEveryGearTake() {
        List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, "air_gear");
        assertEquals(4, takes.size(), takes.toString());
        for (ShowcaseRoster.Take t : takes) {
            assertTrue(GearTakes.isGearTake(t));
            assertEquals(Element.AIR, t.element());
            assertEquals("gear_air", t.familyDir());
            assertTrue(GearTakes.spec(t).isPresent());
        }
        assertEquals("primary_glider", takes.get(0).variantDir());
    }

    @Test
    void aliasesSelectTheirTakes() {
        assertEquals(1, ShowcaseRoster.build(Abilities.REGISTRY, "air_glider").size());
        assertEquals(2, ShowcaseRoster.build(Abilities.REGISTRY, "air_tattoo").size());
        assertEquals(1, ShowcaseRoster.build(Abilities.REGISTRY, "air_items").size());
        assertEquals(1, ShowcaseRoster.build(Abilities.REGISTRY, "air_gear:glider").size());
    }

    @Test
    void existingTargetsAreUnchanged() {
        assertEquals(2, ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists").size());
        assertEquals(4, ShowcaseRoster.build(Abilities.REGISTRY, "fire_fists,air_glider,air_items").size());
    }
}
