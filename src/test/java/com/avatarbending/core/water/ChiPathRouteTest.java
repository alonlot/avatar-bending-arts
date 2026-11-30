package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChiPathRouteTest {

    @Test
    void tracingEveryStepInOrderCompletes() {
        ChiPathRoute route = new ChiPathRoute(4, 100);
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(0, false, 110));
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(1, false, 120));
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(2, false, 130));
        assertEquals(ChiPathRoute.Outcome.COMPLETED, route.touch(3, false, 140));
        assertTrue(route.isOver());
    }

    @Test
    void aBranchFailsEvenWhenItIsTheNextStepNumber() {
        ChiPathRoute route = new ChiPathRoute(4, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.FAILED_BRANCH, route.touch(1, true, 2));
    }

    @Test
    void skippingAStepFails() {
        ChiPathRoute route = new ChiPathRoute(4, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.FAILED_ORDER, route.touch(2, false, 2));
    }

    @Test
    void reTouchingThePreviousStepIsHarmless() {
        ChiPathRoute route = new ChiPathRoute(3, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.touch(0, false, 2));
        assertEquals(1, route.next());
    }

    @Test
    void touchingAfterTheDeadlineTimesOut() {
        ChiPathRoute route = new ChiPathRoute(3, 0);
        route.touch(0, false, 1);
        assertEquals(ChiPathRoute.Outcome.FAILED_TIMEOUT,
                route.touch(1, false, ChiPathRoute.TIME_LIMIT_TICKS + 1));
    }

    @Test
    void expiryFailsOnlyPastTheDeadline() {
        ChiPathRoute route = new ChiPathRoute(3, 0);
        assertEquals(ChiPathRoute.Outcome.CONTINUE, route.expire(ChiPathRoute.TIME_LIMIT_TICKS));
        assertEquals(ChiPathRoute.Outcome.FAILED_TIMEOUT, route.expire(ChiPathRoute.TIME_LIMIT_TICKS + 1));
    }

    @Test
    void wellFormedFiguresNumberTheirStepsFromZero() {
        assertTrue(ChiPathRoute.isWellFormed(new int[] {2, 0, 1}));
        assertFalse(ChiPathRoute.isWellFormed(new int[] {0, 2}));
        assertFalse(ChiPathRoute.isWellFormed(new int[] {0, 0, 1}));
        assertFalse(ChiPathRoute.isWellFormed(new int[] {}));
    }
}
