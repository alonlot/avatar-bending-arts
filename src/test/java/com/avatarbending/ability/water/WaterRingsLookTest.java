package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Water rings: the grass draw (vertical streaks), the thick ring ribbon and the wide razor ring. */
class WaterRingsLookTest {
    @Test
    void grassDrawIsSixteenTallVerticalStreaks() {
        VfxSpec spec = WaterWardVfx.grassDraw(new Vec3(0, 64, 0), WaterWardVfx.GRASS_GROW_TICKS - 1);
        assertEquals(WaterWardVfx.GRASS_STREAKS, spec.ribbons().size());
        assertTrue(spec.ribbons().size() >= 12 && spec.ribbons().size() <= 20);
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            Vec3 a = r.points().get(0), z = r.points().get(r.points().size() - 1);
            assertEquals(a.x, z.x, 1e-9);
            assertEquals(a.z, z.z, 1e-9);
            assertTrue(z.y - a.y >= 1.25 && z.y - a.y <= 1.6, "about 1.5 blocks tall");
        }
    }

    @Test
    void streaksAreThinAndGrowThenBend() {
        Vec3 f = new Vec3(0, 64, 0);
        VfxSpec first = WaterWardVfx.grassDraw(f, 0);
        VfxSpec grown = WaterWardVfx.grassDraw(f, WaterWardVfx.GRASS_GROW_TICKS - 1);
        VfxSpec bent = WaterWardVfx.grassDraw(f, WaterWardVfx.GRASS_DRAW_TICKS - 1);
        assertTrue(grown.ribbons().get(0).width() <= 0.06f);
        double h0 = first.ribbons().get(0).points().get(7).y - 64, h1 = grown.ribbons().get(0).points().get(7).y - 64;
        assertTrue(h0 < 0.5 * h1, "the tips climb");
        Vec3 g = grown.ribbons().get(0).points().get(7), t = bent.ribbons().get(0).points().get(7);
        assertTrue(Math.hypot(t.x, t.z) < Math.hypot(g.x, g.z), "then lean in");
    }

    @Test
    void ringRibbonIsThickerAndRazorRingWider() {
        VfxSpec water = WaterWardVfx.rings(new Vec3(0, 1.1, 0), 1.45, 1, false, WaterPhase.LIQUID, 0);
        assertEquals(0.3f, water.ribbons().get(0).width(), 1e-6);
        assertEquals(1.4, WaterWardVfx.ringRadius(0, 1.45, false), 1e-9);
        assertEquals(2.0, WaterWardVfx.ringRadius(0, 1.45, true), 1e-9);
    }
}
