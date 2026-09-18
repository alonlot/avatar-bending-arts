package com.avatarbending.core.water;

import com.avatarbending.core.water.WaterEditRules.Action;
import com.avatarbending.core.water.WaterEditRules.Target;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterEditRulesTest {
    @Test
    void waterExtinguishesHydratesMudsAndWaterlogs() {
        assertEquals(Action.EXTINGUISH, WaterEditRules.onWater(Target.FIRE, false));
        assertEquals(Action.HYDRATE, WaterEditRules.onWater(Target.FARMLAND, false));
        assertEquals(Action.MUD, WaterEditRules.onWater(Target.DIRT, false));
        assertEquals(Action.WATERLOG, WaterEditRules.onWater(Target.WATERLOGGABLE, false));
    }

    @Test
    void waterLaysSnowOnlyInColdBiomes() {
        assertEquals(Action.LAY_SNOW, WaterEditRules.onWater(Target.SNOW_LAYER_SPOT, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.SNOW_LAYER_SPOT, false));
    }

    @Test
    void waterLeavesWaterIceAndEverythingElseAlone() {
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.WATER_SOURCE, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.ICE, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(Target.OTHER, true));
        assertEquals(Action.NONE, WaterEditRules.onWater(null, true));
    }

    @Test
    void freezingTurnsWaterToIceSnuffsFireAndFrostsGround() {
        assertEquals(Action.FREEZE, WaterEditRules.onFreeze(Target.WATER_SOURCE));
        assertEquals(Action.EXTINGUISH, WaterEditRules.onFreeze(Target.FIRE));
        assertEquals(Action.LAY_SNOW, WaterEditRules.onFreeze(Target.SNOW_LAYER_SPOT));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.WATERLOGGABLE));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.ICE));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(Target.DIRT));
        assertEquals(Action.NONE, WaterEditRules.onFreeze(null));
    }

    @Test
    void meltingOnlyTurnsIceBackToWater() {
        assertEquals(Action.MELT, WaterEditRules.onMelt(Target.ICE));
        for (Target t : Target.values()) {
            if (t != Target.ICE) assertEquals(Action.NONE, WaterEditRules.onMelt(t), t.name());
        }
        assertEquals(Action.NONE, WaterEditRules.onMelt(null));
    }
}
