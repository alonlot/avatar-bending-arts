package com.avatarbending.core.combat.timing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CastBufferTest {
    private static final AttackTiming LIGHT = AttackTiming.of(AttackClass.LIGHT, 6, 10, true);
    private static final AttackTiming HEAVY = AttackTiming.of(AttackClass.HEAVY, 12, 40, true); // lock 20

    private static CastBuffer<String> firedAt(long tick, AttackTiming t) {
        CastBuffer<String> b = new CastBuffer<>();
        assertEquals(CastBuffer.Result.FIRE, b.press(tick, "first"));
        b.fired(tick, t);
        return b;
    }

    @Test
    void freePlayerFires() {
        assertEquals(CastBuffer.Result.FIRE, new CastBuffer<String>().press(100, "a"));
    }

    @Test
    void lightLockEndsAtCastPlusFive() {
        CastBuffer<String> b = firedAt(100, LIGHT);
        assertTrue(b.locked(104));
        assertFalse(b.locked(105));
    }

    @Test
    void pressOnTheCastTickIsDropped() {
        CastBuffer<String> b = firedAt(100, LIGHT);
        assertEquals(CastBuffer.Result.DROPPED, b.press(100, "x"));
        assertFalse(b.hasQueued());
    }

    @Test
    void heavyPressEarlyInTheLockIsDropped() {
        CastBuffer<String> b = firedAt(100, HEAVY); // cancel 120, window opens at 116
        assertEquals(CastBuffer.Result.DROPPED, b.press(110, "x"));
        assertEquals(CastBuffer.Result.DROPPED, b.press(115, "x"));
        assertNull(b.pollDue(120));
    }

    @Test
    void pressInTheLastFourTicksIsQueuedAndFiresOnTheCancelTick() {
        CastBuffer<String> b = firedAt(100, HEAVY);
        assertEquals(CastBuffer.Result.QUEUED, b.press(116, "late"));
        assertTrue(b.hasQueued());
        assertNull(b.pollDue(119));
        assertEquals("late", b.pollDue(120));
        assertFalse(b.hasQueued());
        assertNull(b.pollDue(121), "the slot is consumed");
    }

    @Test
    void newestQueuedPressWins() {
        CastBuffer<String> b = firedAt(100, HEAVY);
        b.press(117, "old");
        assertEquals(CastBuffer.Result.QUEUED, b.press(119, "new"));
        assertEquals("new", b.pollDue(120));
    }

    @Test
    void windowIsTheLastFourTicksOfAHeavyLockAndMostOfALightOne() {
        CastBuffer<String> heavy = firedAt(0, HEAVY);
        assertEquals(CastBuffer.Result.DROPPED, heavy.press(15, "x"));
        assertEquals(CastBuffer.Result.QUEUED, heavy.press(16, "x"));
        CastBuffer<String> light = firedAt(0, LIGHT);
        assertEquals(CastBuffer.Result.QUEUED, light.press(1, "x"));
        assertEquals(CastBuffer.Result.QUEUED, light.press(4, "x"));
    }

    @Test
    void pressOnTheCancelTickFiresAndDiscardsTheQueue() {
        CastBuffer<String> b = firedAt(100, HEAVY);
        b.press(118, "queued");
        assertEquals(CastBuffer.Result.FIRE, b.press(120, "fresh"));
        assertFalse(b.hasQueued());
        assertNull(b.pollDue(120));
    }

    @Test
    void aSecondCastRelocksFromItsOwnTick() {
        CastBuffer<String> b = firedAt(100, LIGHT);
        b.press(103, "q");
        assertEquals("q", b.pollDue(105));
        b.fired(105, LIGHT);
        assertTrue(b.locked(109));
        assertFalse(b.locked(110));
    }

    @Test
    void ultimateLocksUntilItsRecoveryEnds() {
        AttackTiming ult = AttackTiming.of(AttackClass.ULTIMATE, 30, 20, true); // 30+3+8+20 = 61
        CastBuffer<String> b = firedAt(0, ult);
        assertTrue(b.locked(60));
        assertFalse(b.locked(61));
        assertEquals(CastBuffer.Result.DROPPED, b.press(30, "x"));
    }

    @Test
    void clearForgetsLockAndQueue() {
        CastBuffer<String> b = firedAt(100, HEAVY);
        b.press(118, "q");
        b.clear();
        assertFalse(b.locked(101));
        assertFalse(b.hasQueued());
        assertEquals(CastBuffer.Result.FIRE, b.press(101, "x"));
    }

    @Test
    void idleOnlyWhenFreeAndEmpty() {
        CastBuffer<String> b = firedAt(100, LIGHT);
        assertFalse(b.idle(101));
        assertTrue(b.idle(105));
        b.press(103, "q");
        assertFalse(b.idle(105));
    }
}
