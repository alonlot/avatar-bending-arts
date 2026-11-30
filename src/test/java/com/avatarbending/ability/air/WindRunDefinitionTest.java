package com.avatarbending.ability.air;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 14: Wind Run (spec ability 6) - the family and its pure numbers. */
class WindRunDefinitionTest {
    @Test
    void windRunIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(WindRun.ID, WindRun.WALL, WindRun.WATER);
    }

    @Test
    void onlyAMasterCrossesWater() {
        assertEquals(MasteryTier.MASTER, AirTuning.of(WindRun.WATER).tier(), "canon: a master can cross water briefly");
        assertEquals(MasteryTier.ADEPT, AirTuning.of(WindRun.ID).tier());
        assertEquals(MasteryTier.ADEPT, AirTuning.of(WindRun.WALL).tier());
    }

    @Test
    void runningIsMovementNotAnAttack() {
        assertFalse(AirTuning.offensive(WindRun.ID), "a run keeps the airbender passive; only the cannonball marks an attack");
        assertFalse(AirTuning.offensive(WindRun.WALL));
        assertFalse(AirTuning.offensive(WindRun.WATER));
    }

    @Test
    void aHoldRunsLonger() {
        assertEquals(WindRun.RUN_BASE_TICKS, WindRun.runTicks(0f));
        assertEquals(WindRun.RUN_BASE_TICKS + WindRun.RUN_HELD_TICKS, WindRun.runTicks(1f));
        assertEquals(WindRun.RUN_BASE_TICKS, WindRun.runTicks(Float.NaN), "a bad charge is a tap");
        assertTrue(WindRun.runTicks(0.5f) > WindRun.runTicks(0f) && WindRun.runTicks(0.5f) < WindRun.runTicks(1f));
    }

    @Test
    void theRunIsFastestOnTheFlat() {
        assertEquals(1.0, WindRun.speedBonus(WindRun.Mode.RUN), 1e-9, "twice normal speed");
        assertTrue(WindRun.speedBonus(WindRun.Mode.WALL) < WindRun.speedBonus(WindRun.Mode.RUN));
        assertTrue(WindRun.speedBonus(WindRun.Mode.WATER) < WindRun.speedBonus(WindRun.Mode.RUN));
        assertTrue(WindRun.speedBonus(WindRun.Mode.WATER) > 0 && WindRun.speedBonus(WindRun.Mode.WALL) > 0);
    }

    @Test
    void theWaterRunStandsOnTheSurface() {
        assertEquals(0.0, WindRun.waterVertical(64.0, 64.0, -0.5), 1e-9, "on the surface: no falling in");
        assertEquals(0.3, WindRun.waterVertical(64.0, 64.0, 0.3), 1e-9, "a jump still rises");
        double up = WindRun.waterVertical(63.4, 64.0, -0.2);
        assertTrue(up > 0 && up <= WindRun.WATER_LIFT, "sunk: lifted back up, at most the lift, got " + up);
        assertEquals(WindRun.WATER_LIFT, WindRun.waterVertical(60.0, 64.0, 0.0), 1e-9, "deep: the full lift");
        assertEquals(0.0, WindRun.waterVertical(64.0, Double.NaN, 0.1), 1e-9);
    }

    @Test
    void aHeldCannonballFliesFaster() {
        assertEquals(WindRun.CANNONBALL_SPEED, WindRun.cannonballSpeed(0f), 1e-9);
        assertTrue(WindRun.cannonballSpeed(1f) > WindRun.cannonballSpeed(0f));
        assertTrue(WindRun.CANNONBALL_DRIVE_TICKS < WindRun.CANNONBALL_TICKS, "driven, then coasting");
    }
}
