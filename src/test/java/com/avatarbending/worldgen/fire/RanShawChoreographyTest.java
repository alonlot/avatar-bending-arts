package com.avatarbending.worldgen.fire;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static com.avatarbending.worldgen.fire.RanShawChoreography.*;
import static org.junit.jupiter.api.Assertions.*;

/** The rite's flight paths and judgement (pure; the in-world rite is covered by RanShawRiteGameTests). */
class RanShawChoreographyTest {

    private static final Vec3 AXIS = new Vec3(1, 0, 0);

    @Test
    void bothDragonsStartAndEndInsideTheirOwnCaves() {
        for (int side : new int[] {1, -1}) {
            assertEquals(cave(AXIS, side), head(AXIS, side, 0));
            assertEquals(cave(AXIS, side), head(AXIS, side, TOTAL));
            assertEquals(side * CAVE_ALONG, cave(AXIS, side).x, 1e-9, "Ran's cave is the one FACING points to");
            assertTrue(cave(AXIS, side).y < -10, "the caves are at the foot of the crags, far below the altar");
        }
    }

    @Test
    void theFlightIsContinuousNoTeleportFromTickToTick() {
        for (int side : new int[] {1, -1}) {
            for (int t = 0; t < TOTAL; t++) {
                double step = head(AXIS, side, t + 1).distanceTo(head(AXIS, side, t));
                assertTrue(step < 1.3, "side " + side + " jumps " + step + " blocks at tick " + t);
            }
        }
    }

    @Test
    void whileCirclingAndBreathingTheyKeepTheirDistanceFromTheOffererAndFlyAboveTheBridge() {
        for (int side : new int[] {1, -1}) {
            for (int t = EMERGE_END; t < BREATH_END; t++) {
                Vec3 p = head(AXIS, side, t);
                double horizontal = Math.hypot(p.x, p.z);
                assertTrue(horizontal >= ORBIT_END_RADIUS - 1e-6, "too close to the offerer at " + t + ": " + horizontal);
                assertTrue(p.y > -1.0, "below the bridge deck at " + t + ": " + p.y);
            }
        }
    }

    @Test
    void theyCircleOnOppositeSidesInTwoFullTurnsThenHoldWhileTheFireIsBreathed() {
        for (int t = EMERGE_END; t <= BREATH_END; t += 5) {
            Vec3 ran = head(AXIS, 1, t), shaw = head(AXIS, -1, t);
            assertEquals(0.0, ran.x + shaw.x, 1e-6, "opposite each other across the offerer at " + t);
            assertEquals(0.0, ran.z + shaw.z, 1e-6, "opposite each other across the offerer at " + t);
        }
        assertEquals(2 * Math.PI * CIRCLE_TURNS, angle(1, CIRCLE_END) - angle(1, EMERGE_END), 1e-9);
        assertEquals(Phase.BREATHE, phase(JUDGE_TICK), "the judgement opens the breath");
        assertEquals(Phase.RETURN, phase(OUTCOME_TICK), "the outcome lands as they turn for home");
        assertTrue(ROAR_TICK < EMERGE_END, "they roar as they rise");
    }

    @Test
    void onlyABurningFlameCarriedByAnOffererWhoStayedIsBlessed() {
        assertTrue(blessed(true, 0.0));
        assertTrue(blessed(true, STAY_RADIUS));
        assertFalse(blessed(true, STAY_RADIUS + 0.01), "the offerer walked away");
        assertFalse(blessed(false, 0.0), "the flame died or was dropped");
    }
}
