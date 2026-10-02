package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The shared safety rules of the two movement abilities (Plan 1D task 14). */
class MovementRulesTest {

    @Test
    void anOrdinaryPlayerCanBeMoved() {
        assertTrue(MovementRules.canBeMoved(true, false, false, false, false));
    }

    @Test
    void eachDisqualifyingStateAloneRefusesTheMove() {
        assertFalse(MovementRules.canBeMoved(false, false, false, false, false), "dead");
        assertFalse(MovementRules.canBeMoved(true, true, false, false, false), "spectator");
        assertFalse(MovementRules.canBeMoved(true, false, true, false, false), "riding (a passenger)");
        assertFalse(MovementRules.canBeMoved(true, false, false, true, false), "gliding on an elytra");
        assertFalse(MovementRules.canBeMoved(true, false, false, false, true), "asleep");
    }

    @Test
    void clampLimitsBothEndsAndTreatsNonFiniteAsZero() {
        assertEquals(1.0, MovementRules.clamp(5.0, -1.0, 1.0));
        assertEquals(-1.0, MovementRules.clamp(-5.0, -1.0, 1.0));
        assertEquals(0.25, MovementRules.clamp(0.25, -1.0, 1.0));
        assertEquals(0.0, MovementRules.clamp(Double.NaN, -1.0, 1.0));
        assertEquals(0.0, MovementRules.clamp(Double.POSITIVE_INFINITY, -1.0, 1.0),
                "infinity is not a direction: it counts as 0, it does not pin to the cap");
    }

    @Test
    void clampMagnitudeScalesLongVectorsDownKeepingTheirDirection() {
        double[] v = MovementRules.clampMagnitude(3, 4, 0, 1.0);
        assertEquals(1.0, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]), 1e-12);
        assertEquals(0.6, v[0], 1e-12);
        assertEquals(0.8, v[1], 1e-12);
    }

    @Test
    void clampMagnitudeLeavesShortVectorsAlone() {
        assertArrayEquals(new double[] {0.1, 0.2, 0.3}, MovementRules.clampMagnitude(0.1, 0.2, 0.3, 1.0), 0.0);
    }

    @Test
    void clampMagnitudeNeverReturnsANonFiniteComponent() {
        double[] v = MovementRules.clampMagnitude(Double.NaN, Double.POSITIVE_INFINITY, 2, 1.0);
        for (double c : v) assertTrue(Double.isFinite(c));
        assertEquals(1.0, v[2], 1e-12, "only the finite component survives");
    }

    @Test
    void horizontalDirIsAUnitVectorOrZero() {
        double[] d = MovementRules.horizontalDir(3, 4);
        assertEquals(0.6, d[0], 1e-12);
        assertEquals(0.8, d[1], 1e-12);
        assertArrayEquals(new double[] {0, 0}, MovementRules.horizontalDir(0, 0), 0.0);
        assertArrayEquals(new double[] {0, 0}, MovementRules.horizontalDir(Double.NaN, Double.NaN), 0.0);
    }

    @Test
    void aRefundedNoOpCastKeepsAShortFloorCooldownSoItCannotBeSpammedEveryTick() {
        assertTrue(MovementRules.REFUND_COOLDOWN_TICKS > 0, "0 would let a held key re-cast every tick for free");
        assertTrue(MovementRules.REFUND_COOLDOWN_TICKS <= 10, "but it is a floor, not the ability's real cooldown");
        assertEquals(MovementRules.REFUND_COOLDOWN_TICKS, MovementRules.refundCooldownTicks(100));
        assertEquals(3, MovementRules.refundCooldownTicks(3), "never longer than the ability's own cooldown");
        assertEquals(0, MovementRules.refundCooldownTicks(0));
        assertEquals(0, MovementRules.refundCooldownTicks(-4));
    }
}
