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

    @Test
    void drainRingContractsFromTheDrainRadiusToTheHandsInHalfASecond() {
        double r = 5.0;
        assertEquals(r, PlantbendingVfx.ringRadius(r, 0), 1e-9);
        assertEquals(PlantbendingVfx.RING_END_RADIUS, PlantbendingVfx.ringRadius(r, PlantbendingVfx.RING_FRAMES - 1), 1e-9);
        for (int f = 1; f < PlantbendingVfx.RING_FRAMES; f++) {
            assertTrue(PlantbendingVfx.ringRadius(r, f) < PlantbendingVfx.ringRadius(r, f - 1), "keeps contracting");
        }
        assertEquals(10, PlantbendingVfx.RING_TICKS, "half a second");
        Vec3 feet = new Vec3(0, 64, 0);
        VfxSpec spec = PlantbendingVfx.drainRing(feet, r, 0);
        for (VfxSpec.Ribbon rib : spec.ribbons()) {
            for (Vec3 p : rib.points()) {
                assertTrue(p.y - 64 >= 0.4 - 1e-9 && p.y - 64 <= 0.8 + 1e-9, "band at 0.4-0.8 block");
                assertEquals(r, Math.hypot(p.x, p.z), 1e-9);
            }
        }
    }

    @Test
    void drainArcsAreWide() {
        VfxSpec spec = PlantbendingVfx.drain(java.util.List.of(new Vec3(3, 64, 0)), new Vec3[]{new Vec3(0, 65, 0), new Vec3(0, 65, 0.4)});
        assertEquals(0.2f, spec.ribbons().get(0).width(), 1e-6f);
    }
}
