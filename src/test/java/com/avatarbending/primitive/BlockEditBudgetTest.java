package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlockEditBudgetTest {
    @Test
    void takeSucceedsUntilTheCapIsReached() {
        BlockEditBudget budget = new BlockEditBudget(2);
        assertTrue(budget.take());
        assertTrue(budget.take());
        assertFalse(budget.take());
    }

    @Test
    void spentAndRemainingTrackEachOther() {
        BlockEditBudget budget = new BlockEditBudget(5);
        budget.take();
        budget.take();
        assertEquals(2, budget.spent());
        assertEquals(3, budget.remaining());
    }

    @Test
    void exhaustedReflectsTheCap() {
        BlockEditBudget budget = new BlockEditBudget(1);
        assertFalse(budget.exhausted());
        budget.take();
        assertTrue(budget.exhausted());
    }

    @Test
    void zeroCapNeverAllowsATake() {
        BlockEditBudget budget = new BlockEditBudget(0);
        assertFalse(budget.take());
        assertTrue(budget.exhausted());
    }

    @Test
    void negativeCapIsTreatedAsZero() {
        BlockEditBudget budget = new BlockEditBudget(-5);
        assertEquals(0, budget.remaining());
        assertFalse(budget.take());
    }
}
