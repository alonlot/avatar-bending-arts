package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The liquid shield is a smooth translucent sheet: no ice ramp, no chips, soft blue at alpha 0.55. */
class WaterWardLiquidVfxTest {
    @Test
    void liquidDiscUsesNoIceRamp() {
        for (float c : new float[] {0f, 0.5f, 1f}) {
            VfxSpec spec = WaterWardVfx.disc(new Vec3(0, 1, 0), new Vec3(0, 0, 1), 1.6, c, WaterPhase.LIQUID, 12);
            for (VfxSpec.Emitter e : spec.emitters()) {
                // the one allowed ICE-ramp part is the few white glints on the rim
                if (e.ramp() == VfxRamp.ICE) assertEquals(1, e.baseCount(), "few glints only");
            }
            for (VfxSpec.Ribbon r : spec.ribbons()) assertFalse(r.ramp() == VfxRamp.ICE);
            assertTrue(spec.ribbons().size() <= 3, "no stacked ribbon stripes");
        }
    }

    @Test
    void liquidSheetIsTranslucentMidBlue() {
        float[] mid = VfxRamp.WATER_SHEET.ramp().sample(0.4f);
        assertEquals(WaterWardVfx.SHEET_ALPHA, mid[3], 1e-3);
        assertTrue(mid[2] > mid[0] && mid[2] > mid[1], "blue");
    }

    @Test
    void iceDiscKeepsItsOldLook() {
        VfxSpec ice = WaterWardVfx.disc(new Vec3(0, 1, 0), new Vec3(0, 0, 1), 1.6, 1f, WaterPhase.ICE, 12);
        assertTrue(ice.ribbons().size() >= 3, "the frozen disc keeps its three bands");
    }
}
