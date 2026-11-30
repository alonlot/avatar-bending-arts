package com.avatarbending.primitive.water;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.VfxRamp;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WaterRampsTest {
    private static final Map<String, ColorRamp> ALL = Map.of("water", WaterRamps.WATER, "ice", WaterRamps.ICE,
            "vapor", WaterRamps.VAPOR, "healing", WaterRamps.HEALING, "blood", WaterRamps.BLOOD);

    @Test
    void everyRampFadesInAndOut() {
        ALL.forEach((name, ramp) -> {
            assertEquals(0f, ramp.sample(0f)[3], 1e-6, name + " starts transparent");
            assertEquals(0f, ramp.sample(1f)[3], 1e-6, name + " ends transparent");
            assertTrue(ramp.sample(0.3f)[3] > 0.3f, name + " is visible mid-life");
        });
    }

    @Test
    void waterIceAndHealingAreBlueAndBloodIsRed() {
        for (ColorRamp blue : new ColorRamp[]{WaterRamps.WATER, WaterRamps.ICE, WaterRamps.HEALING}) {
            float[] c = blue.sample(0.4f);
            assertTrue(c[2] > c[0], "blue channel must dominate red");
        }
        float[] blood = WaterRamps.BLOOD.sample(0.4f);
        assertTrue(blood[0] > blood[2], "blood must be red");
    }

    /** Ruling R-T1-4: water owns wire ids 16-31 so other elements' appends never collide. */
    @Test
    void waterRampsUseTheReservedWireIdBlockAndPointAtTheWaterStopTables() {
        assertEquals(16, VfxRamp.WATER.wireId());
        assertEquals(17, VfxRamp.ICE.wireId());
        assertEquals(18, VfxRamp.VAPOR.wireId());
        assertEquals(19, VfxRamp.HEALING.wireId());
        assertEquals(20, VfxRamp.BLOOD.wireId());
        assertSame(WaterRamps.WATER, VfxRamp.WATER.ramp());
        assertSame(WaterRamps.ICE, VfxRamp.ICE.ramp());
        assertSame(WaterRamps.VAPOR, VfxRamp.VAPOR.ramp());
        assertSame(WaterRamps.HEALING, VfxRamp.HEALING.ramp());
        assertSame(WaterRamps.BLOOD, VfxRamp.BLOOD.ramp());
    }
}
