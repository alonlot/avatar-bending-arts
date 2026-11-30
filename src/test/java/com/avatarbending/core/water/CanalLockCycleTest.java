package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CanalLockCycleTest {

    @Test
    void aBendStartsTheRiseFromLowAndTheFallFromHigh() {
        assertEquals(CanalLockCycle.Stage.RISING, CanalLockCycle.onBend(CanalLockCycle.Stage.LOW));
        assertEquals(CanalLockCycle.Stage.FALLING, CanalLockCycle.onBend(CanalLockCycle.Stage.HIGH));
        assertEquals(CanalLockCycle.Stage.RISING, CanalLockCycle.onBend(CanalLockCycle.Stage.RISING));
        assertEquals(CanalLockCycle.Stage.FALLING, CanalLockCycle.onBend(CanalLockCycle.Stage.FALLING));
    }

    @Test
    void theRiseFillsEachLayerBottomUpThenOpensTheUpperGate() {
        CanalLockCycle.Stage stage = CanalLockCycle.Stage.RISING;
        int level = 0;
        for (int expected = 0; expected < CanalLockGeometry.LAYERS; expected++) {
            CanalLockCycle.Step step = CanalLockCycle.step(stage, level);
            assertEquals(CanalLockCycle.Action.FILL_LAYER, step.action());
            assertEquals(expected, step.layer());
            stage = step.stage();
            level = step.level();
        }
        CanalLockCycle.Step open = CanalLockCycle.step(stage, level);
        assertEquals(CanalLockCycle.Action.OPEN_UPPER, open.action());
        assertEquals(CanalLockCycle.Stage.HIGH, open.stage());
        assertFalse(CanalLockCycle.moving(open.stage()));
    }

    @Test
    void theFallDrainsTopDownThenOpensTheLowerGate() {
        CanalLockCycle.Stage stage = CanalLockCycle.Stage.FALLING;
        int level = CanalLockGeometry.LAYERS;
        for (int expected = CanalLockGeometry.LAYERS - 1; expected >= 0; expected--) {
            CanalLockCycle.Step step = CanalLockCycle.step(stage, level);
            assertEquals(CanalLockCycle.Action.DRAIN_LAYER, step.action());
            assertEquals(expected, step.layer());
            stage = step.stage();
            level = step.level();
        }
        CanalLockCycle.Step open = CanalLockCycle.step(stage, level);
        assertEquals(CanalLockCycle.Action.OPEN_LOWER, open.action());
        assertEquals(CanalLockCycle.Stage.LOW, open.stage());
    }

    @Test
    void restingStagesDoNothing() {
        assertEquals(CanalLockCycle.Action.NONE, CanalLockCycle.step(CanalLockCycle.Stage.LOW, 0).action());
        assertEquals(CanalLockCycle.Action.NONE, CanalLockCycle.step(CanalLockCycle.Stage.HIGH, 3).action());
    }

    @Test
    void layersCoverTheWholeChamberAndGatesSitAtItsEnds() {
        Set<CanalLockGeometry.Cell> all = new HashSet<>();
        for (int layer = 0; layer < CanalLockGeometry.LAYERS; layer++) {
            all.addAll(CanalLockGeometry.layer(layer));
        }
        assertEquals(7 * 3 * 3, all.size());
        assertTrue(CanalLockGeometry.gate(true).stream().allMatch(c -> c.along() == 4));
        assertTrue(CanalLockGeometry.gate(false).stream().allMatch(c -> c.along() == -4));
        assertEquals(9, CanalLockGeometry.gate(true).size());
        assertEquals(CanalLockGeometry.HIGH_SURFACE_DY, CanalLockGeometry.LAYERS - 1);
    }
}
