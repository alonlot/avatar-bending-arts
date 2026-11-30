package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TierLadderTest {
    @Test
    void nineKindsTimesFourLevelsIsThirtySix() {
        assertEquals(9, TrialKind.values().length, "ruling R-TIERS: 9 kinds");
        assertEquals(36, TierLadder.TOTAL);
        Set<Integer> seen = new HashSet<>();
        for (TrialKind k : TrialKind.values())
            for (int l = 0; l < TierLadder.LEVELS; l++) seen.add(TierLadder.index(k, l));
        assertEquals(36, seen.size(), "every (kind, level) must map to a distinct tier");
        assertEquals(0, TierLadder.index(TrialKind.GATES, 0));
        assertEquals(35, TierLadder.index(TrialKind.RACETRACK, 3));
    }

    @Test
    void indexRoundTrips() {
        for (int i = 0; i < 36; i++) {
            assertEquals(i, TierLadder.index(TierLadder.kindOf(i), TierLadder.levelOf(i)));
        }
    }

    @Test
    void levelsMustBeClearedInOrder() {
        Set<Integer> cleared = new HashSet<>();
        assertEquals(0, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 0));
        assertEquals(1, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 2)); // a gap does not skip level 1
        assertEquals(1, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 1));
        cleared.add(TierLadder.index(TrialKind.AIRBALL, 3));
        assertEquals(-1, TierLadder.nextLevel(TrialKind.AIRBALL, cleared::contains));
    }

    @Test
    void sixTiersMakeAnAdeptAndNothingMakesAMaster() {
        assertEquals(MasteryTier.NOVICE, TierLadder.rankAfter(5, MasteryTier.NOVICE));
        assertEquals(MasteryTier.ADEPT, TierLadder.rankAfter(6, MasteryTier.NOVICE));
        assertEquals(MasteryTier.ADEPT, TierLadder.rankAfter(36, MasteryTier.ADEPT),
                "the ladder never grants MASTER -- only the anointing does");
        assertEquals(MasteryTier.MASTER, TierLadder.rankAfter(0, MasteryTier.MASTER),
                "rank never goes down");
    }

    @Test
    void paramsExistForEveryTierAndEscalate() {
        for (TrialKind k : TrialKind.values()) {
            for (int l = 0; l < 4; l++) {
                TrialParams p = TrialParams.of(k, l);
                assertTrue(p.limitTicks() > 0, k + " level " + l);
            }
        }
        assertTrue(TrialParams.of(TrialKind.GATES, 3).speed() > TrialParams.of(TrialKind.GATES, 0).speed(),
                "gates at increasing speeds (spec 4 stage 2)");
        assertTrue(TrialParams.of(TrialKind.OBSTACLE_COURSE, 3).limitTicks()
                < TrialParams.of(TrialKind.OBSTACLE_COURSE, 0).limitTicks());
        assertTrue(TrialParams.of(TrialKind.MEDITATION, 3).required()
                > TrialParams.of(TrialKind.MEDITATION, 0).required());
        assertThrows(IllegalArgumentException.class, () -> TrialParams.of(TrialKind.GATES, 4));
    }
}
