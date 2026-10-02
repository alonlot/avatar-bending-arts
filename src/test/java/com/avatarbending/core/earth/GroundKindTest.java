package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GroundKindTest {
    // flag order: inWater, onGround, sand, bendable, metal, ice, wood, wool, glass
    @Test
    void waterBeatsEverything() {
        assertEquals(GroundKind.WATER, GroundKind.classify(true, true, true, true, true, true, true, true, true));
    }

    @Test
    void notOnGroundIsAirborne() {
        assertEquals(GroundKind.AIR, GroundKind.classify(false, false, false, true, false, false, false, false, false));
    }

    @Test
    void airborneBeatsSand() {
        assertEquals(GroundKind.AIR, GroundKind.classify(false, false, true, false, false, false, false, false, false));
    }

    @Test
    void metalIsCheckedBeforeIce() {
        // classifier order is metal, ice, wood, wool, glass: a surface tagged both resolves to METAL
        assertEquals(GroundKind.METAL, GroundKind.classify(false, true, false, false, true, true, false, false, false));
    }

    @Test
    void sandBeatsBendable() {
        assertEquals(GroundKind.SAND, GroundKind.classify(false, true, true, true, false, false, false, false, false));
    }

    @Test
    void bendableIsNatural() {
        assertEquals(GroundKind.NATURAL, GroundKind.classify(false, true, false, true, false, false, false, false, false));
    }

    @Test
    void eachWeakSurfaceIsRecognised() {
        assertEquals(GroundKind.METAL, GroundKind.classify(false, true, false, false, true, false, false, false, false));
        assertEquals(GroundKind.ICE, GroundKind.classify(false, true, false, false, false, true, false, false, false));
        assertEquals(GroundKind.WOOD, GroundKind.classify(false, true, false, false, false, false, true, false, false));
        assertEquals(GroundKind.WOOL, GroundKind.classify(false, true, false, false, false, false, false, true, false));
        assertEquals(GroundKind.GLASS, GroundKind.classify(false, true, false, false, false, false, false, false, true));
    }

    @Test
    void anythingElseIsOther() {
        assertEquals(GroundKind.OTHER, GroundKind.classify(false, true, false, false, false, false, false, false, false));
    }
}
