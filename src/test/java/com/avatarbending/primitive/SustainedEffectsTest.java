package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.*;

class SustainedEffectsTest {

    private static final IntPredicate NO_ENTITIES = id -> false;

    private static <T> void tick(SustainedEffects<T> fx, int ticks, IntPredicate present, List<T> expired) {
        for (int i = 0; i < ticks; i++) fx.tick(present, expired::add);
    }

    @Test
    void stopRemovesTheEffectAndReturnsItsPayload() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        assertTrue(fx.put(7, SustainedEffects.NO_ANCHOR, "breath"));
        assertEquals("breath", fx.get(7));
        assertEquals("breath", fx.remove(7));
        assertNull(fx.get(7));
        assertNull(fx.remove(7), "a second stop (duplicate packet) is a harmless no-op");
        assertEquals(0, fx.size());
    }

    @Test
    void anUnrenewedEffectExpiresAfterTheIdleTimeoutSoALostStopCannotLeaveItForever() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        List<String> expired = new ArrayList<>();
        fx.put(1, SustainedEffects.NO_ANCHOR, "ring");
        tick(fx, SustainedEffects.IDLE_TIMEOUT_TICKS, NO_ENTITIES, expired);
        assertEquals("ring", fx.get(1), "still alive for exactly the timeout");
        assertTrue(expired.isEmpty());
        tick(fx, 1, NO_ENTITIES, expired);
        assertNull(fx.get(1), "gone one tick past the timeout");
        assertEquals(List.of("ring"), expired, "the expiry callback releases it");
    }

    @Test
    void touchRenewsTheLease() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        List<String> expired = new ArrayList<>();
        fx.put(1, SustainedEffects.NO_ANCHOR, "stream");
        tick(fx, SustainedEffects.IDLE_TIMEOUT_TICKS - 5, NO_ENTITIES, expired);
        assertTrue(fx.touch(1, SustainedEffects.NO_ANCHOR));
        tick(fx, SustainedEffects.IDLE_TIMEOUT_TICKS, NO_ENTITIES, expired);
        assertEquals("stream", fx.get(1), "an update restarts the full timeout");
        assertTrue(expired.isEmpty());
        assertFalse(fx.touch(99, SustainedEffects.NO_ANCHOR), "touching an unknown id reports it");
    }

    @Test
    void anchoredEffectEndsTheTickItsAnchorDisappears() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        List<String> expired = new ArrayList<>();
        boolean[] alive = {true};
        IntPredicate present = id -> id == 42 && alive[0];
        fx.put(5, 42, "fireball");
        tick(fx, 30, present, expired);
        assertEquals("fireball", fx.get(5));
        alive[0] = false;
        tick(fx, 1, present, expired);
        assertNull(fx.get(5), "anchor removed client-side ends the effect at once");
        assertEquals(List.of("fireball"), expired);
    }

    @Test
    void anAnchorNotYetSeenGetsAShortGracePeriodThenTheEffectEnds() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        List<String> expired = new ArrayList<>();
        fx.put(5, 42, "fireball");
        tick(fx, SustainedEffects.ANCHOR_GRACE_TICKS, NO_ENTITIES, expired);
        assertEquals("fireball", fx.get(5), "the spawn packet may still be in flight");
        tick(fx, 1, NO_ENTITIES, expired);
        assertNull(fx.get(5), "an anchor that never appears does not keep the effect alive");
    }

    @Test
    void unanchoredEffectsIgnoreEntityPresence() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        List<String> expired = new ArrayList<>();
        fx.put(3, SustainedEffects.NO_ANCHOR, "circle");
        tick(fx, 50, NO_ENTITIES, expired);
        assertEquals("circle", fx.get(3));
    }

    @Test
    void touchCanReanchorAndRestartsTheGrace() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        List<String> expired = new ArrayList<>();
        fx.put(5, 42, "x");
        tick(fx, 5, id -> id == 42, expired);
        fx.touch(5, 43);
        assertEquals(43, fx.anchorOf(5));
        tick(fx, SustainedEffects.ANCHOR_GRACE_TICKS, id -> id == 42, expired);
        assertEquals("x", fx.get(5), "new anchor gets its own grace period");
        tick(fx, 1, id -> id == 42, expired);
        assertNull(fx.get(5));
    }

    @Test
    void theMapIsBoundedSoAHostileServerCannotGrowItWithoutLimit() {
        SustainedEffects<Integer> fx = new SustainedEffects<>();
        for (int i = 0; i < SustainedEffects.MAX_ACTIVE; i++) assertTrue(fx.put(i, SustainedEffects.NO_ANCHOR, i));
        assertFalse(fx.put(SustainedEffects.MAX_ACTIVE, SustainedEffects.NO_ANCHOR, -1));
        assertEquals(SustainedEffects.MAX_ACTIVE, fx.size());
        assertTrue(fx.put(3, SustainedEffects.NO_ANCHOR, 333), "replacing an existing id is always allowed");
        assertEquals(333, fx.get(3));
    }

    @Test
    void clearReleasesEverything() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        fx.put(1, SustainedEffects.NO_ANCHOR, "a");
        fx.put(2, 9, "b");
        List<String> released = new ArrayList<>();
        fx.clear(released::add);
        assertEquals(2, released.size());
        assertEquals(0, fx.size());
    }

    @Test
    void forEachVisitsLiveEffects() {
        SustainedEffects<String> fx = new SustainedEffects<>();
        fx.put(1, SustainedEffects.NO_ANCHOR, "a");
        fx.put(2, SustainedEffects.NO_ANCHOR, "b");
        List<String> seen = new ArrayList<>();
        fx.forEach(seen::add);
        assertEquals(List.of("a", "b"), seen);
    }
}
