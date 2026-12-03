package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.water.WaterRamps;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The show's swamp vines are dark and matte (#252f1d to #424c3a): no glow, thick strands. */
class PlantbendingLookTest {
    @Test
    void swampRampIsDarkMoss() {
        for (ColorRamp.Stop s : WaterRamps.SWAMP.stops()) {
            assertTrue(Math.max(s.r(), Math.max(s.g(), s.b())) <= 0x4c / 255f + 0.01f, "stop " + s.t() + " too bright");
            assertTrue(s.g() >= s.r() * 0.9f, "stays green-leaning");
        }
    }

    @Test
    void huuRiseHasNoGlowAndThickDarkStrands() {
        VfxSpec spec = PlantbendingVfx.rise(new Vec3(0, 64, 0), 5.0);
        assertFalse(spec.ribbons().isEmpty());
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            assertTrue(r.brightness() <= 1.0f, "no glow");
            assertTrue(r.width() >= 0.2f && r.width() <= 0.4f, "strands are 0.2-0.4 block");
        }
        for (VfxSpec.Emitter e : spec.emitters()) assertEquals(0f, e.emissive(), "matte particles");
    }
}
