package com.avatarbending.npc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NpcWindupHoldTest {
    @Test
    void waterHoldsTheWholeTaiChiCircleBeforeAStrike() {
        for (int row : new int[]{8, 10, 12, 14}) {
            assertEquals(NpcBendGoal.WATER_WINDUP_TICKS,
                    NpcBendGoal.holdTicks(NpcNation.WATER_TRIBE, NpcTactics.Role.STRIKE, row));
            assertEquals(NpcBendGoal.WATER_WINDUP_TICKS,
                    NpcBendGoal.holdTicks(NpcNation.WATER_TRIBE, NpcTactics.Role.RANGED, row));
        }
        assertEquals(30, NpcBendGoal.WATER_WINDUP_TICKS, "1.5 s");
        assertEquals(40, NpcBendGoal.holdTicks(NpcNation.WATER_TRIBE, NpcTactics.Role.STRIKE, 40), "a longer row is kept");
    }

    @Test
    void waterDefenceStaysQuickAndOtherNationsKeepTheirTiming() {
        assertEquals(8, NpcBendGoal.holdTicks(NpcNation.WATER_TRIBE, NpcTactics.Role.DEFENSE, 8));
        assertEquals(10 + NpcBendGoal.FIRE_EXTRA_HOLD_TICKS, NpcBendGoal.holdTicks(NpcNation.FIRE_NATION, NpcTactics.Role.STRIKE, 10));
        assertEquals(12, NpcBendGoal.holdTicks(NpcNation.EARTH_KINGDOM, NpcTactics.Role.STRIKE, 12));
        assertEquals(1, NpcBendGoal.holdTicks(NpcNation.AIR_NOMADS, NpcTactics.Role.RANGED, 0));
    }

    @Test
    void theHandPathIsAFullCircleThenAPush() {
        // Right hand: a full turn (about 320 degrees of pitch) over the first 1.2 s, then the two palms end forward.
        assertEquals(-450f, NpcWaterWindupVisual.RIGHT_ARM[5]);
        assertTrue(Math.abs(NpcWaterWindupVisual.RIGHT_ARM[4] - NpcWaterWindupVisual.RIGHT_ARM[0]) >= 300f, "a full sweep");
        var end = NpcWaterWindupVisual.hand(NpcWaterWindupVisual.pitch(NpcWaterWindupVisual.LEFT_ARM, 1f), false);
        assertTrue(end.z > 0.6, "the push ends with the hand in front of the body");
    }
}
