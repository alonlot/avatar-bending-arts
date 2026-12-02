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
    void aHeldGhostStandsBesideTheTargetAtItsDepth() {
        Vec3 spot = ShowcaseSpiritHold.holdSpot(new Vec3(10, 5, 20), new Vec3(8, 6.3, 17));
        assertEquals(20.0, spot.z, 1e-9, "same depth as the target");
        assertEquals(6.3, spot.y, 1e-9);
        assertTrue(Math.abs(spot.x - 10) > 1.8, "a clear gap beside, not overlapping");
    }
}
