package com.avatarbending.showcase;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The travelling creature takes follow their subject; the new mount takes exist. */
class CreatureTakesFollowTest {
    private static CreatureTakes.Spec spec(String target) {
        List<ShowcaseRoster.Take> t = CreatureTakes.build(target);
        assertEquals(1, t.size(), target);
        return CreatureTakes.spec(t.get(0)).orElseThrow();
    }

    @Test
    void theBisonFliesAndWalksUnderAChaseCamera() {
        assertTrue(spec("creature:flying_bison:fly").chase());
        assertTrue(spec("creature:flying_bison:move").chase());
        assertTrue(spec("creature:flying_bison:calf").chase());
    }

    @Test
    void theEelHoundRideIsAChase() {
        assertTrue(spec("creature:eel_hound:ride").chase());
    }

    @Test
    void theNewMountTakesAreRidden() {
        assertTrue(spec("creature:ostrich_horse:jump").ridden());
        assertTrue(spec("creature:ostrich_horse:jump").fixed());
        assertTrue(spec("creature:polar_bear_dog:snow").ridden());
        assertTrue(spec("creature:polar_bear_dog:swim").ridden());
    }
}
