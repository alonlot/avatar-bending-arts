package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicFidelityTest {
    private static EarthGround g(GroundKind k, boolean barefoot, boolean palm, boolean metalbender, boolean caged) {
        return new EarthGround(k, barefoot, false, false, false, caged, false, metalbender, palm);
    }

    @Test
    void barefootOnEarthIsFull() {
        SeismicFidelity f = SeismicFidelity.of(g(GroundKind.NATURAL, true, false, false, false));
        assertEquals(SeismicFidelity.FULL, f);
        assertTrue(f.entityDetail());
        assertTrue(f.heartbeat());
    }

    @Test
    void bootsDegradeToAShortRadius() {
        SeismicFidelity f = SeismicFidelity.of(g(GroundKind.NATURAL, false, false, false, false));
        assertEquals(SeismicFidelity.DEGRADED, f);
        assertTrue(f.radius() < SeismicFidelity.FULL.radius());
    }

    @Test
    void palmContactDoesNotRestoreSeismicSense() {
        assertEquals(SeismicFidelity.DEGRADED, SeismicFidelity.of(g(GroundKind.NATURAL, false, true, false, false)));
    }

    @Test
    void sandIsFuzzyWithNoDetailAndNoHeartbeat() {
        for (boolean barefoot : new boolean[]{true, false}) {
            SeismicFidelity f = SeismicFidelity.of(g(GroundKind.SAND, barefoot, false, false, false));
            assertEquals(SeismicFidelity.FUZZY, f);
            assertFalse(f.entityDetail());
            assertFalse(f.heartbeat());
        }
    }

    @Test
    void woodIceMetalAndEveryNonEarthSurfaceGiveNothing() {
        for (GroundKind k : new GroundKind[]{GroundKind.WOOD, GroundKind.ICE, GroundKind.METAL, GroundKind.WOOL,
                GroundKind.GLASS, GroundKind.OTHER, GroundKind.WATER, GroundKind.AIR}) {
            assertEquals(SeismicFidelity.NONE, SeismicFidelity.of(g(k, true, false, false, false)), k.name());
        }
        assertEquals(0, SeismicFidelity.NONE.radius());
    }

    @Test
    void metalbendersSenseThroughMetalGround() {
        assertEquals(SeismicFidelity.FULL, SeismicFidelity.of(g(GroundKind.METAL, true, false, true, false)));
    }

    @Test
    void negationSilencesSeismicSense() {
        assertEquals(SeismicFidelity.NONE, SeismicFidelity.of(g(GroundKind.METAL, true, false, false, true)));
    }
}
