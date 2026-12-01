package com.avatarbending.ability.air;

import com.avatarbending.entity.air.AirFunnelConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 17: Directed Funnel (spec ability 9) - the family and where its barrel hangs. */
class DirectedFunnelDefinitionTest {

    @Test
    void directedFunnelIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(DirectedFunnel.ID, DirectedFunnel.AIM, DirectedFunnel.RETURNING);
    }

    @Test
    void aimingReadsNoCharge() {
        assertFalse(AirTuning.of(DirectedFunnel.AIM).charged(), "drift E1: the aim body never reads the hold");
    }

    @Test
    void theFunnelHangsInFrontOfTheBenderAtChestHeight() {
        Vec3 eye = new Vec3(0, 1.62, 0);
        Vec3 at = DirectedFunnel.placeAt(eye, new Vec3(0, 0, 2));
        assertEquals(DirectedFunnel.PLACE_AHEAD, at.z, 1e-9, "ahead along the look (normalised)");
        assertTrue(at.y < eye.y, "below the eye, between the hands");
        assertTrue(DirectedFunnel.PLACE_AHEAD > AirFunnelConstruct.LENGTH / 2, "the intake is not inside the bender");
    }

    @Test
    void theCannonFiresFasterThanAThrow() {
        assertTrue(AirFunnelConstruct.LAUNCH_SPEED > 1.0);
        assertTrue(AirFunnelConstruct.SHOT_DAMAGE > 0f && AirFunnelConstruct.SHOT_TICKS > 0);
    }
}
