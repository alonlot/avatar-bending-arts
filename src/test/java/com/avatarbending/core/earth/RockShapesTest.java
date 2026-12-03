package com.avatarbending.core.earth;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RockShapesTest {
    @Test
    void roughRockIsTallerThanWideWithOffsetParts() {
        double[][] b = RockShapes.rough();
        assertTrue(b.length >= 2 && b.length <= 3);
        double[] e = RockShapes.extent(b);
        assertTrue(e[1] - e[0] > 1.15, "taller than the 1.15 main body");
        boolean offset = false;
        for (double[] box : b) if (Math.abs(box[0]) > 0.03 || Math.abs(box[1]) > 0.2) offset = true;
        assertTrue(offset, "parts are offset, so it is not a cube");
    }

    @Test
    void boulderIsRoundedStackWithNarrowCaps() {
        double[][] b = RockShapes.boulder();
        assertEquals(0.6, b[0][3], 1e-9);
        assertEquals(0.6, b[b.length - 1][3], 1e-9);
        assertEquals(1.0, b[1][3], 1e-9);
        double[] e = RockShapes.extent(b);
        assertEquals(1.0, e[1] - e[0], 0.01);
    }

    @Test
    void looseGroundThrowsBoulderSolidThrowsRough() {
        assertEquals(RockShapes.Look.BOULDER, RockShapes.lookForSource("gravel"));
        assertEquals(RockShapes.Look.BOULDER, RockShapes.lookForSource("dirt"));
        assertEquals(RockShapes.Look.BOULDER, RockShapes.lookForSource("sand"));
        assertEquals(RockShapes.Look.ROUGH, RockShapes.lookForSource("stone"));
        assertEquals(RockShapes.Look.ROUGH, RockShapes.lookForSource("sandstone"));
    }

    @Test
    void cubeHasNoBoxesAndBadOrdinalIsCube() {
        assertEquals(0, RockShapes.boxes(RockShapes.Look.CUBE).length);
        assertEquals(RockShapes.Look.CUBE, RockShapes.fromOrdinal(99));
    }

    @Test
    void shapesAreDefensiveCopies() {
        RockShapes.rough()[0][3] = 9;
        assertEquals(0.9, RockShapes.rough()[0][3], 1e-9);
    }

    @Test
    void discIsThickFlatAndRound() {
        double[][] b = RockShapes.disc();
        double[] e = RockShapes.extent(b);
        assertTrue(e[2] >= 0.99 && e[1] - e[0] >= 0.99, "about as tall as wide");
        for (double[] box : b) assertTrue(box[5] < 0.3, "thin along z (0.6 of 2.2)");
    }

    @Test
    void earthBombThrowsStraightOnlyWhenLookingSteeplyUp() {
        assertTrue(com.avatarbending.ability.earth.EarthquakeStompEarthBomb.skyShot(-45f));
        assertTrue(com.avatarbending.ability.earth.EarthquakeStompEarthBomb.skyShot(-30.5f));
        assertFalse(com.avatarbending.ability.earth.EarthquakeStompEarthBomb.skyShot(-30f));
        assertFalse(com.avatarbending.ability.earth.EarthquakeStompEarthBomb.skyShot(0f));
        assertFalse(com.avatarbending.ability.earth.EarthquakeStompEarthBomb.skyShot(40f));
    }
}
