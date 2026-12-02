package com.avatarbending.showcase;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The recorder's spirit hold must never stop a spirit that is on its way to a bond. */
class ShowcaseSpiritHoldTest {
    @Test
    void aSeekingSpiritIsNeverHeld() {
        assertFalse(ShowcaseSpiritHold.holdsSpirit(true));
        assertTrue(ShowcaseSpiritHold.holdsSpirit(false));
    }

    @Test
    void aSeekingSpiritSettlesOverItsBondNotShortOfIt() {
        assertTrue(com.avatarbending.entity.air.SpiritProjectionConstruct.SEEK_STOP < 0.6);
    }

    @Test
    void aHeldGhostStandsBesideTheBodyOnTheCameraSide() {
        // the caster faces +Z (yaw 0); the camera is on the caster's right, which is -X
        Vec3 spot = ShowcaseSpiritHold.holdSpot(new Vec3(10, 5, 20), 0f, 5.3);
        assertEquals(20.0, spot.z, 1e-9, "same depth as the body");
        assertEquals(5.3, spot.y, 1e-9);
        assertEquals(10 - 2.5, spot.x, 1e-9, "2.5 blocks to the camera side");
        Vec3 east = ShowcaseSpiritHold.holdSpot(new Vec3(0, 0, 0), 90f, 0);
        assertEquals(2.5, Math.hypot(east.x, east.z), 1e-9, "2.5 blocks whatever way the caster faces");
        assertEquals(-2.5, east.z, 1e-9, "the caster's right when facing -X is -Z");
    }
}
