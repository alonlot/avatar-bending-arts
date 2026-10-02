package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Blazing Ring's looks as data: the L sweep, the R conjuring and hanging circle, the collapse. */
class BlazingRingVfxTest {

    private static final Vec3 FEET = new Vec3(10.5, 64.0, -3.5);
    private static final Vec3 UP = new Vec3(0, 1, 0);

    @Test
    void theSweepIsConcentricHorizontalRingsOutToTheEdgeOfTheKick() {
        VfxSpec spec = BlazingRingVfx.sweep(FEET, VfxRamp.FIRE);
        assertTrue(spec.emitters().size() >= 3, "several rings so it reads as one ring racing outward");
        float outermost = 0f;
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertEquals(EmitterShape.RING, e.shape());
            assertEquals(UP, e.axis(), "a flat ring in the horizontal plane");
            assertEquals(FEET.x, e.origin().x, 1e-9);
            assertEquals(FEET.z, e.origin().z, 1e-9);
            assertTrue(e.origin().y >= FEET.y && e.origin().y < FEET.y + 1.0, "at foot level: a LOW kick");
            assertTrue(e.speed() > 0f, "expanding");
            outermost = Math.max(outermost, e.radius());
        }
        assertTrue(outermost > BlazingRingMath.SWEEP_RADIUS - 0.6 && outermost <= BlazingRingMath.SWEEP_RADIUS,
                "the outer ring marks the edge of the damage radius");
        assertFalse(spec.heatSources().isEmpty());
        assertTrue(spec.ribbons().isEmpty(), "no flat ribbons: they would be edge-on at eye level");
    }

    @Test
    void everyPartHonoursTheRamp() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            BlazingRingVfx.sweep(FEET, ramp).emitters().forEach(e -> assertEquals(ramp, e.ramp()));
            BlazingRingVfx.conjure(FEET, ramp).emitters().forEach(e -> assertEquals(ramp, e.ramp()));
            BlazingRingVfx.suspended(ramp).emitters().forEach(e -> assertEquals(ramp, e.ramp()));
            BlazingRingVfx.fizzle(FEET, ramp).emitters().forEach(e -> assertEquals(ramp, e.ramp()));
        }
    }

    @Test
    void theConjuringMarksTheCircleItself() {
        VfxSpec spec = BlazingRingVfx.conjure(FEET, VfxRamp.FIRE);
        VfxSpec.Emitter ring = spec.emitters().stream()
                .filter(e -> e.shape() == EmitterShape.RING).findFirst().orElseThrow();
        assertEquals(FEET, ring.origin());
        assertEquals((float) BlazingRingMath.RING_RADIUS, ring.radius(), 1e-6);
        assertEquals(UP, ring.axis());
    }

    @Test
    void theHangingCircleIsAnAnchoredHorizontalRingOnTheRealRadius() {
        VfxSpec spec = BlazingRingVfx.suspended(VfxRamp.FIRE);
        assertFalse(spec.hasAnchorTrail(), "a stationary ring has no path to trail");
        VfxSpec.Emitter band = spec.emitters().get(0);
        assertEquals(EmitterShape.RING, band.shape());
        assertEquals(Vec3.ZERO, band.origin(), "anchor-relative: centred on the ring entity");
        assertEquals(UP, band.axis());
        assertEquals((float) BlazingRingMath.RING_RADIUS, band.radius(), 1e-6,
                "the drawn circle is the circle that burns");
        assertEquals(VfxSpec.FLAME_EMBER, band.sprite());
        spec.heatSources().forEach(h -> assertEquals(Vec3.ZERO, h.position()));
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertTrue(e.baseCount() <= 8, "sustained bases are per client tick: keep them small");
            assertEquals(EmitterShape.RING, e.shape());
        }
    }

    @Test
    void theCollapseDrawsInwardOnTheCircle() {
        VfxSpec spec = BlazingRingVfx.fizzle(FEET, VfxRamp.FIRE);
        VfxSpec.Emitter ring = spec.emitters().get(0);
        assertEquals((float) BlazingRingMath.RING_RADIUS, ring.radius(), 1e-6);
        assertTrue(ring.speed() < 0f, "negative speed: the ring pulls in");
    }
}
