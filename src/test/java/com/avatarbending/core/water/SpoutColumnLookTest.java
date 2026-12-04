package com.avatarbending.core.water;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SpoutColumnLookTest {
    @Test
    void columnIsAboutOnePointOneBlocksThick() {
        assertTrue(SpoutColumnLook.thickness() >= 1.0 && SpoutColumnLook.thickness() <= 1.2);
        assertTrue(SpoutColumnLook.radiusAt(0) > SpoutColumnLook.radiusAt(0.5), "flares at the foot");
    }

    @Test
    void threeThinWhiteStreaksAndAFlatRing() {
        assertEquals(3, SpoutColumnLook.STREAK_COUNT);
        assertEquals(0xD3E9EB, SpoutColumnLook.STREAK_RGB);
        assertTrue(SpoutColumnLook.STREAK_WIDTH >= 0.04 && SpoutColumnLook.STREAK_WIDTH <= 0.08);
        assertEquals(1.2, SpoutColumnLook.SPLASH_RING_RADIUS, 1e-9);
    }

    @Test
    void coloursRunShadeBodyHighlight() {
        assertEquals(0x2D6874, SpoutColumnLook.colourAt(0));
        assertEquals(0x74BAC6, SpoutColumnLook.colourAt(0.35));
        assertEquals(0xB3D9DB, SpoutColumnLook.colourAt(0.7));
        assertEquals(0xD3E9EB, SpoutColumnLook.colourAt(1));
        assertEquals(SpoutColumnLook.colourAt(0), SpoutColumnLook.colourAt(-5));
        assertTrue((SpoutColumnLook.colourAt(0.5) >> 8 & 255) > (SpoutColumnLook.colourAt(0.1) >> 8 & 255));
    }

    @Test
    void bodyIsSolid() {
        assertTrue(SpoutColumnLook.BODY_ALPHA >= 0.9f);
    }
}
