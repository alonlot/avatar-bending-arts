package com.avatarbending.core.air.temple;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GateSweepTest {
    private static final double PLAYER = 0.3;

    @Test
    void boardPointingAtThePlayerHitsThem() {
        assertTrue(GateSweep.hits(0, 0, 0.0, 1.5, 0, PLAYER),
                "board along +x reaches 1.25; a player centred 1.5 away has an edge at 1.2");
    }

    @Test
    void boardTurnedAwayMissesTheSamePlayer() {
        assertFalse(GateSweep.hits(0, 0, Math.PI / 2, 1.5, 0, PLAYER));
    }

    @Test
    void standingOnTheHubAlwaysHits() {
        for (int i = 0; i < 16; i++) assertTrue(GateSweep.hits(0, 0, i * Math.PI / 8, 0.2, 0.1, PLAYER));
    }

    @Test
    void theDiagonalPocketBetweenFourHubsIsSafeAtEveryAngle() {
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI / 32;
            assertFalse(GateSweep.hits(0, 0, a, 1.5, 1.5, PLAYER), "pocket must be safe at angle " + a);
        }
    }

    @Test
    void neighboursCounterRotate() {
        assertEquals(-GateSweep.directionFor(0, 0), GateSweep.directionFor(3, 0));
        assertEquals(-GateSweep.directionFor(0, 0), GateSweep.directionFor(0, 3));
        assertEquals(GateSweep.directionFor(0, 0), GateSweep.directionFor(3, 3));
    }
}
