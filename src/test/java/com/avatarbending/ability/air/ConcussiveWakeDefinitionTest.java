package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.LapCounter;
import com.avatarbending.core.air.bending.WakePower;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 23: Concussive Wake (spec ability 15) - laps are the charge, the wake is body-shaped. */
class ConcussiveWakeDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void concussiveWakeIsAFamilyOfTwo() {
        AirFamilyAssert.assertFamily(ConcussiveWake.ID, ConcussiveWake.WIDE, null);
        assertEquals(ConcussiveWake.ID, AirChannels.LAP_FAMILY, "the lap counter runs for this family's hold");
    }

    @Test
    void theLapsAreTheChargeNotTheHoldTime() {
        assertFalse(AirTuning.of(ConcussiveWake.ID).charged(), "R4B-LAPS: the row reads no hold charge");
        assertFalse(AirTuning.of(ConcussiveWake.WIDE).charged());
        assertTrue(WakePower.of(0) > 0f, "standing still still makes a weak wake");
        assertTrue(WakePower.of(1) < WakePower.of(2) && WakePower.of(2) < WakePower.of(3), "every lap adds");
        assertEquals(1f, WakePower.of(WakePower.FULL_LAPS), 1e-6f);
        assertEquals(1f, WakePower.of(99), 1e-6f, "no more than full");
    }

    @Test
    void threeWalkedCirclesAreThreeLapsEitherWay() {
        for (int sign : new int[] {1, -1}) {
            LapCounter c = new LapCounter();
            int pulses = 0;
            for (int i = 0; i <= 3 * 40 + 1; i++) {
                double a = sign * 2 * Math.PI * i / 40.0;
                if (c.sample(2 * Math.cos(a), 2 * Math.sin(a))) pulses++;
            }
            assertEquals(3, c.laps());
            assertEquals(3, pulses, "one pulse per lap");
        }
        LapCounter still = new LapCounter();
        for (int i = 0; i < 100; i++) still.sample(1.0 + 0.001 * (i % 2), 1.0);
        assertEquals(0, still.laps(), "standing and fidgeting is no lap");
    }

    @Test
    void theWakeIsShapedLikeTheBodyPiercesAndGrowsWithTheLaps() {
        AirProjectileConstruct.Params weak = ConcussiveWake.wake(NORTH, WakePower.of(0), false, 1f, 1f);
        AirProjectileConstruct.Params full = ConcussiveWake.wake(NORTH, WakePower.of(3), false, 1f, 1f);
        assertEquals(ConcussiveWake.BODY_HALF_WIDTH, full.halfWidth(), 1e-6f, "one body wide");
        assertEquals(ConcussiveWake.BODY_HALF_HEIGHT, full.halfHeight(), 1e-6f, "two blocks tall");
        assertTrue(full.pierce(), "it strikes everyone in its path");
        assertEquals(AirProjectileConstruct.Shape.WAKE, full.shape());
        assertTrue(full.damage() > weak.damage() + 3f && full.range() > weak.range() && full.knockback() > weak.knockback());
    }

    @Test
    void theWideWakeIsShorterAndWider() {
        AirProjectileConstruct.Params body = ConcussiveWake.wake(NORTH, 1f, false, 1f, 1f);
        AirProjectileConstruct.Params wide = ConcussiveWake.wake(NORTH, 1f, true, 1f, 1f);
        assertTrue(wide.halfWidth() > 2 * body.halfWidth(), "wider");
        assertTrue(wide.range() < body.range(), "shorter");
        assertEquals(body.range() * 1.5, ConcussiveWake.wake(NORTH, 1f, false, 1.5f, 1f).range(), 1e-6, "the staff focus");
    }
}
