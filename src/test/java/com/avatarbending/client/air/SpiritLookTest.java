package com.avatarbending.client.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The projected spirit reads as a full-size, translucent, glowing blue copy of the owner. */
class SpiritLookTest {
    @Test
    void theSpiritIsFullSizeNeverScaledDown() {
        assertEquals(1.0f, SpiritLook.SCALE, 0f);
    }

    @Test
    void theBodyIsSaturatedSkyBlueAndSeeThrough() {
        assertTrue(SpiritLook.B > SpiritLook.G && SpiritLook.G > SpiritLook.R, "blue, not grey or white");
        assertTrue(SpiritLook.B - SpiritLook.R >= 0.6f, "saturated");
        assertTrue(SpiritLook.ALPHA >= 0.5f && SpiritLook.ALPHA <= 0.7f, "translucent: the world shows through");
        assertEquals(0xFFFFFFFF, SpiritLook.SILHOUETTE_ABGR, "a white silhouette: the tint alone colours it");
    }

    @Test
    void theOutlineAndHaloAreBlueNotWhite() {
        for (float[] shell : new float[][] {SpiritLook.OUTLINE, SpiritLook.HALO}) {
            assertTrue(shell[2] - shell[0] >= 0.6f, "blue shell");
        }
        assertTrue(SpiritLook.OUTLINE[3] > SpiritLook.HALO[3], "the outline is stronger than the halo");
    }
}
