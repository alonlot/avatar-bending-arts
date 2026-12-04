package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FlyingIslandTest {
    @Test
    void onlyAJingFullReleaseRaisesTheIsland() {
        assertFalse(FlyingIsland.isIsland(1f));
        assertFalse(FlyingIsland.isIsland(Float.NaN));
        assertTrue(FlyingIsland.isIsland(JingMeter.FULL_RELEASE_MULTIPLIER));
        assertTrue(FlyingIsland.isIsland(3f));
    }

    @Test
    void liftIsThreeBlocksInHalfASecondAndEasesOut() {
        assertEquals(0.0, FlyingIsland.liftHeight(0), 1e-9);
        assertEquals(3.0, FlyingIsland.liftHeight(FlyingIsland.LIFT_TICKS), 1e-9);
        assertEquals(3.0, FlyingIsland.liftHeight(FlyingIsland.LIFT_TICKS + 40), 1e-9);
        assertEquals(10, FlyingIsland.LIFT_TICKS, "about 0.5 s");
        double last = 0;
        for (int t = 1; t <= FlyingIsland.LIFT_TICKS; t++) {
            double h = FlyingIsland.liftHeight(t);
            assertTrue(h > last, "rises every tick");
            last = h;
        }
        assertTrue(FlyingIsland.liftHeight(1) > 3.0 / FlyingIsland.LIFT_TICKS, "fast off the ground");
    }

    @Test
    void carryIsFiveBlocksASecondOverTenToFifteenBlocks() {
        assertEquals(5.0, FlyingIsland.CARRY_SPEED * 20, 1e-9);
        assertEquals(10.0, FlyingIsland.carryBlocks(4.0));
        assertEquals(15.0, FlyingIsland.carryBlocks(99.0));
        assertEquals(12.5, FlyingIsland.carryBlocks(12.5));
        assertEquals(12.5, FlyingIsland.carryBlocks(Double.NaN));
        assertEquals(50, FlyingIsland.carryTicks(12.5));
        assertEquals(40, FlyingIsland.carryTicks(10.0));
        assertEquals(60, FlyingIsland.carryTicks(15.0));
        assertEquals(12.5, FlyingIsland.carried(50), 1e-9);
        assertEquals(0.0, FlyingIsland.carried(-3), 1e-9);
    }

    @Test
    void plateIsThreeByThreeOverACone_ofTwoSmallerLayers() {
        List<FlyingIsland.Cube> cubes = FlyingIsland.layout();
        long top = cubes.stream().filter(c -> c.layer() == 0).count();
        long mid = cubes.stream().filter(c -> c.layer() == 1).count();
        long tip = cubes.stream().filter(c -> c.layer() == 2).count();
        assertEquals(9, top);
        assertEquals(4, mid);
        assertEquals(1, tip);
        double topX = 0, midX = 0, tipX = 0;
        for (FlyingIsland.Cube c : cubes) {
            double reach = Math.abs(c.x()) + c.size() / 2;
            if (c.layer() == 0) topX = Math.max(topX, reach);
            if (c.layer() == 1) midX = Math.max(midX, reach);
            if (c.layer() == 2) tipX = Math.max(tipX, reach);
        }
        assertEquals(1.5, topX, 1e-9, "the plate is 3 across");
        assertTrue(midX < topX && tipX < midX, "each layer narrows: " + topX + " " + midX + " " + tipX);
        for (FlyingIsland.Cube c : cubes) {
            assertTrue(c.y() + c.size() / 2 <= 1e-9, "nothing above the top face");
        }
        double lowest = cubes.stream().mapToDouble(c -> c.y() - c.size() / 2).min().orElse(0);
        assertEquals(-FlyingIsland.depth(), lowest, 1e-9);
    }

    @Test
    void layersAreStackedWithoutOverlapOrGap() {
        List<FlyingIsland.Cube> cubes = FlyingIsland.layout();
        double[] bottom = {1, 1, 1}, topOf = {-9, -9, -9};
        for (FlyingIsland.Cube c : cubes) {
            bottom[c.layer()] = Math.min(bottom[c.layer()], c.y() - c.size() / 2);
            topOf[c.layer()] = Math.max(topOf[c.layer()], c.y() + c.size() / 2);
        }
        assertEquals(bottom[0], topOf[1], 1e-9);
        assertEquals(bottom[1], topOf[2], 1e-9);
    }

    @Test
    void ridersAreHeldWithinThePlate() {
        assertEquals(FlyingIsland.RIDER_REACH, FlyingIsland.clampOffset(5.0));
        assertEquals(-FlyingIsland.RIDER_REACH, FlyingIsland.clampOffset(-5.0));
        assertEquals(0.4, FlyingIsland.clampOffset(0.4));
        assertEquals(0.0, FlyingIsland.clampOffset(Double.NaN));
        assertTrue(FlyingIsland.RIDER_REACH >= 1.0 && FlyingIsland.RIDER_REACH < 1.5 + 0.3);
    }
}
