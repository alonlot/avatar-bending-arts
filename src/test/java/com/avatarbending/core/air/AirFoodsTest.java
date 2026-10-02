package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.AirFoods.*;
import static org.junit.jupiter.api.Assertions.*;

class AirFoodsTest {
    @Test
    void theRaisedPieIsTheBetterFood() {
        assertTrue(RAISED_PIE_NUTRITION > FRUIT_PIE_NUTRITION, "line 432: the airbent version is the good one");
        assertTrue(RAISED_PIE_SATURATION > FRUIT_PIE_SATURATION);
    }

    @Test
    void raisingCostsALittleChi() {
        assertTrue(RAISE_CHI_COST > 0f && RAISE_CHI_COST <= 5f);
    }
}
