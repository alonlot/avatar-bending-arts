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
}
