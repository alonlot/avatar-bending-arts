package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChiPoolTest {
    @Test
    void startsFull() {
        ChiPool pool = new ChiPool(100f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void spendingDeductsAndReportsSuccess() {
        ChiPool pool = new ChiPool(100f);
        assertTrue(pool.spend(30f));
        assertEquals(70f, pool.get(), 0.001f);
    }

    @Test
    void spendingMoreThanAvailableFailsAndChangesNothing() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(80f);
        assertFalse(pool.spend(30f));
        assertEquals(20f, pool.get(), 0.001f);
    }

    @Test
    void regenIsScaledByMultiplierAndClampsAtMax() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(50f);
        pool.tick(1f, 2f);
        assertEquals(52f, pool.get(), 0.001f);
        for (int i = 0; i < 1000; i++) pool.tick(1f, 2f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void zeroMultiplierMeansNoRegen() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(50f);
        pool.tick(1f, 0f);
        assertEquals(50f, pool.get(), 0.001f);
    }

    @Test
    void refundClampsAtMax() {
        ChiPool pool = new ChiPool(100f);
        pool.spend(10f);
        pool.refund(50f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void raisingMaxKeepsCurrentAndLoweringClamps() {
        ChiPool pool = new ChiPool(100f);
        pool.setMax(200f);
        assertEquals(100f, pool.get(), 0.001f);
        pool.setMax(40f);
        assertEquals(40f, pool.get(), 0.001f);
    }

    @Test
    void setAbsoluteWithInRangeValueSetsExactly() {
        ChiPool pool = new ChiPool(100f);
        pool.setAbsolute(37f);
        assertEquals(37f, pool.get(), 0.001f);
    }

    @Test
    void setAbsoluteWithNegativeValueClampsToZero() {
        ChiPool pool = new ChiPool(100f);
        pool.setAbsolute(-20f);
        assertEquals(0f, pool.get(), 0.001f);
    }

    @Test
    void setAbsoluteWithValueAboveMaxClampsToMax() {
        ChiPool pool = new ChiPool(100f);
        pool.setAbsolute(500f);
        assertEquals(100f, pool.get(), 0.001f);
    }

    @Test
    void setFractionYieldsProportionOfMax() {
        ChiPool pool = new ChiPool(100f);
        pool.setFraction(0.5f);
        assertEquals(50f, pool.get(), 0.001f);
    }

    @Test
    void setFractionAboveOneClampsToMaxAndBelowZeroClampsToZero() {
        ChiPool pool = new ChiPool(100f);
        pool.setFraction(2f);
        assertEquals(100f, pool.get(), 0.001f);
        pool.setFraction(-1f);
        assertEquals(0f, pool.get(), 0.001f);
    }

    @Test
    void lastSpentIsWhatTheLatestSuccessfulSpendTookAndAFailedSpendLeavesItAlone() {
        ChiPool pool = new ChiPool(10f);
        assertEquals(0f, pool.lastSpent(), 0f);
        assertTrue(pool.spend(4f));
        assertEquals(4f, pool.lastSpent(), 0f);
        assertFalse(pool.spend(50f));
        assertEquals(4f, pool.lastSpent(), 0f);
        pool.refund(pool.lastSpent());
        assertEquals(10f, pool.get(), 0.001f);
    }
}
