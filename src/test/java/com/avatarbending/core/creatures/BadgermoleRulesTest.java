package com.avatarbending.core.creatures;

import com.avatarbending.core.creatures.BadgermoleRules.BlockFacts;
import com.avatarbending.core.creatures.BadgermoleRules.Mood;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Creatures spec 3.3: hearing, temper, tunnelling, taming and the lesson, as pure rules. */
class BadgermoleRulesTest {
    static final long LONG_AGO = 10_000;

    @Test
    void aStillPlayerIsNotHeard() {
        assertFalse(BadgermoleRules.isHeard(3, false, LONG_AGO, LONG_AGO, LONG_AGO));
    }

    @Test
    void aWalkingPlayerIsHeardWithinTwelveBlocksOnly() {
        assertTrue(BadgermoleRules.isHeard(11.9, false, 0, LONG_AGO, LONG_AGO));
        assertTrue(BadgermoleRules.isHeard(5, false, BadgermoleRules.MOVE_MEMORY, LONG_AGO, LONG_AGO));
        assertFalse(BadgermoleRules.isHeard(12.1, false, 0, LONG_AGO, LONG_AGO));
        assertFalse(BadgermoleRules.isHeard(5, false, BadgermoleRules.MOVE_MEMORY + 1, LONG_AGO, LONG_AGO));
    }

    @Test
    void crouchingMufflesFootstepsButNotJumpsOrCasts() {
        assertFalse(BadgermoleRules.isHeard(2, true, 0, LONG_AGO, LONG_AGO));
        assertTrue(BadgermoleRules.isHeard(2, true, 0, 0, LONG_AGO));
        assertTrue(BadgermoleRules.isHeard(2, true, LONG_AGO, LONG_AGO, 0));
        assertFalse(BadgermoleRules.isHeard(13, false, 0, 0, 0), "nothing beyond the range");
    }

    @Test
    void aTrespasserIsWarnedThenCharged() {
        Mood m = BadgermoleRules.next(Mood.CALM, 50, false, false, true, false);
        assertEquals(Mood.WARNING, m);
        assertEquals(Mood.WARNING, BadgermoleRules.next(Mood.WARNING, BadgermoleRules.WARNING_TICKS - 1, false, false, true, true));
        assertEquals(Mood.HOSTILE, BadgermoleRules.next(Mood.WARNING, BadgermoleRules.WARNING_TICKS, false, false, true, true));
        assertEquals(Mood.CALM, BadgermoleRules.next(Mood.WARNING, BadgermoleRules.WARNING_TICKS, false, false, false, false),
                "a trespasser who went silent and away during the warning is spared");
        assertEquals(Mood.HOSTILE, BadgermoleRules.next(Mood.HOSTILE, 5, false, false, false, true));
        assertEquals(Mood.CALM, BadgermoleRules.next(Mood.HOSTILE, 5, false, false, false, false));
    }

    @Test
    void musicOverridesEverythingAndTameOnesAreNeverTerritorial() {
        for (Mood m : Mood.values()) {
            assertEquals(Mood.TRANQUIL, BadgermoleRules.next(m, 0, true, false, true, true));
            assertEquals(Mood.CALM, BadgermoleRules.next(m, 0, false, true, true, true));
        }
    }

    @Test
    void tunnellingTakesEarthButNeverOresBlockEntitiesOrUnbendables() {
        assertTrue(BadgermoleRules.canTunnel(new BlockFacts(false, true, false, false, false, 1.5f)));
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(true, false, false, false, false, 0f)), "air");
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(false, false, false, false, false, 0.5f)), "not earth");
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(false, true, true, false, false, 3f)), "ores stand");
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(false, true, false, true, false, 1f)), "block entity");
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(false, true, false, false, true, 1f)), "unbendable");
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(false, true, false, false, false, -1f)), "bedrock hardness");
        assertFalse(BadgermoleRules.canTunnel(new BlockFacts(false, true, false, false, false, 50f)), "obsidian hardness");
    }

    @Test
    void aSliceIsThreeWideThreeHighAcrossTheFacing() {
        int[][] s = BadgermoleRules.slice(0.5, 64, 0.5, 0f, 2.0); // facing +z
        assertEquals(9, s.length);
        Set<List<Integer>> cells = new HashSet<>();
        for (int[] c : s) {
            assertEquals(2, c[2], "two blocks ahead along +z");
            cells.add(List.of(c[0], c[1], c[2]));
        }
        for (int x = -1; x <= 1; x++) for (int y = 64; y <= 66; y++) assertTrue(cells.contains(List.of(x, y, 2)));
        int[][] w = BadgermoleRules.slice(0.5, 64, 0.5, 90f, 2.0); // facing -x
        for (int[] c : w) assertEquals(-2, c[0]);
    }

    @Test
    void onlyATranquilBadgermoleCanBeTamed() {
        assertTrue(BadgermoleRules.tames(true, 0));
        for (int r = 1; r < 4; r++) assertFalse(BadgermoleRules.tames(true, r));
        assertFalse(BadgermoleRules.tames(false, 0));
    }

    @Test
    void sixtySecondsOfStillnessCompleteTheLessonOnce() {
        BadgermoleLesson l = new BadgermoleLesson();
        long now = 1000;
        for (int i = 0; i < BadgermoleLesson.LESSON_TICKS - 1; i++) assertFalse(l.countStill(now++));
        assertEquals(59, l.seconds());
        assertTrue(l.countStill(now++), "the 1200th tick completes it");
        assertFalse(l.countStill(now++), "only once per streak");
    }

    @Test
    void movingResetsTheStreakAndTwoBadgermolesCountOnce() {
        BadgermoleLesson l = new BadgermoleLesson();
        l.countStill(5);
        l.countStill(5);
        assertEquals(1, l.stillTicks(), "the same tick counts once");
        l.countStill(6);
        l.reset();
        assertEquals(0, l.stillTicks());
    }

    @Test
    void attackingFailsTheLessonForAWhile() {
        BadgermoleLesson l = new BadgermoleLesson();
        l.setStillTicks(900);
        l.fail(100);
        assertEquals(0, l.stillTicks());
        l.countStill(101);
        assertEquals(0, l.stillTicks(), "a failed lesson does not count");
        l.countStill(100 + BadgermoleLesson.FAIL_TICKS);
        assertEquals(1, l.stillTicks(), "after the penalty it counts again");
    }
}
