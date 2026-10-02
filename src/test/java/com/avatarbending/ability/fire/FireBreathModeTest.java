package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FireBreathModeTest {

    @Test
    void onlyTheSmokescreenIsHarmlessAndFlameless() {
        assertTrue(FireBreathMode.CONE.damages());
        assertTrue(FireBreathMode.WALL.damages());
        assertFalse(FireBreathMode.SMOKE.damages(), "the smokescreen deliberately deals no damage");
        assertEquals(0, FireBreathMode.SMOKE.blockCap(), "and lights nothing");
        assertEquals(0.0, FireBreathMode.SMOKE.length(), 0.0, "and has no flame length");
        assertTrue(FireBreathMode.CONE.blockCap() > 0 && FireBreathMode.WALL.blockCap() > 0);
        assertTrue(FireBreathMode.CONE.length() > 0 && FireBreathMode.WALL.length() > 0);
    }

    @Test
    void onlyTheConeFollowsTheHead() {
        assertTrue(FireBreathMode.CONE.followsHead());
        assertFalse(FireBreathMode.WALL.followsHead(), "a wall stays where it was breathed");
        assertFalse(FireBreathMode.SMOKE.followsHead(), "so does a cloud");
    }

    @Test
    void lifetimesComeFromTheCurve() {
        assertEquals(FireBreathCurve.CONE_LIFE_TICKS, FireBreathMode.CONE.lifeTicks());
        assertEquals(FireBreathCurve.WALL_LIFE_TICKS, FireBreathMode.WALL.lifeTicks());
        assertEquals(FireBreathCurve.SMOKE_LIFE_TICKS, FireBreathMode.SMOKE.lifeTicks());
    }

    @Test
    void theSaveNameRoundTripsAndAnythingElseIsRejected() {
        for (FireBreathMode m : FireBreathMode.values()) assertSame(m, FireBreathMode.byName(m.name()));
        assertNull(FireBreathMode.byName("cone"), "names are exact");
        assertNull(FireBreathMode.byName(""));
        assertNull(FireBreathMode.byName(null));
    }
}
