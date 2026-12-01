package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The equipment lane's generated cues play alone: no stub stone layer under them (ruling G-4). */
class EarthGearSoundLayersTest {
    @Test
    void gearMomentsHaveNoStubLayer() {
        for (String name : EarthSoundNames.MOMENTS) {
            assertTrue(EarthSoundLayers.of(name).isEmpty(), name + " must play only its own generated sound");
        }
    }

    @Test
    void abilityCuesKeepTheirLayers() {
        assertFalse(EarthSoundLayers.of(EarthSoundNames.family("earth_fists", "release")).isEmpty(),
                "lane-earth's ability cues are untouched");
    }
}
