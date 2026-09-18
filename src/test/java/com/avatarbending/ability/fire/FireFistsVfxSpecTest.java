package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Fists' look expressed as data through the generic VfxSpec (Plan 1D task F3). */
class FireFistsVfxSpecTest {

    private static final Vec3 EYE = new Vec3(0.5, 65.62, 0.5);
    private static final Vec3 IMPACT = new Vec3(8.5, 64.9, 6.5);

    @Test
    void missDrawsALineTrailRibbonAndHeatButNoImpactBurst() {
        VfxSpec spec = FireFists.describeCast(EYE, IMPACT, 0.3f, false);

        assertEquals(1, spec.emitters().size());
        VfxSpec.Emitter trail = spec.emitters().get(0);
        assertEquals(EmitterShape.LINE, trail.shape());
        assertEquals(EYE, trail.origin());
        assertEquals(0, trail.origin().add(trail.axis()).distanceTo(IMPACT), 1e-9, "line ends at the impact");
        assertEquals(FireFists.particleCountFor(0.3f), trail.baseCount(), "base count decided server-side");
        assertEquals(VfxSpec.FLAME_EMBER, trail.sprite());
        assertEquals(VfxRamp.FIRE, trail.ramp());

        assertEquals(1, spec.heatSources().size());
        assertEquals(IMPACT, spec.heatSources().get(0).position());
        assertEquals(1, spec.ribbons().size());
    }

    @Test
    void hitAddsASphereBurstAtTheImpactPoint() {
        VfxSpec spec = FireFists.describeCast(EYE, IMPACT, 1f, true);
        assertEquals(2, spec.emitters().size());
        VfxSpec.Emitter burst = spec.emitters().get(1);
        assertEquals(EmitterShape.SPHERE, burst.shape());
        assertEquals(IMPACT, burst.origin());
        assertTrue(burst.radius() > 0);
    }

    @Test
    void ribbonCarriesItsOwnGentlyArcedPoints() {
        VfxSpec.Ribbon ribbon = FireFists.describeCast(EYE, IMPACT, 0.5f, false).ribbons().get(0);
        List<Vec3> p = ribbon.points();
        assertTrue(p.size() >= 3);
        assertEquals(EYE, p.get(0), "starts exactly at the eye");
        assertEquals(IMPACT, p.get(p.size() - 1), "ends exactly at the impact");

        Vec3 chord = IMPACT.subtract(EYE);
        Vec3 mid = p.get(p.size() / 2);
        double offChord = mid.subtract(EYE).cross(chord).length() / chord.length();
        assertTrue(offChord > 0.02, "not three collinear points any more (amendment D): " + offChord);
        assertTrue(offChord < 0.5, "a slight arc, not a loop: " + offChord);
        assertTrue(mid.y > EYE.y + (IMPACT.y - EYE.y) * 0.5, "arcs upward");
    }

    @Test
    void chargeBrightensTheRibbonAndHeat() {
        VfxSpec tap = FireFists.describeCast(EYE, IMPACT, 0f, false);
        VfxSpec full = FireFists.describeCast(EYE, IMPACT, 1f, false);
        assertTrue(full.ribbons().get(0).brightness() > tap.ribbons().get(0).brightness());
        assertTrue(full.heatSources().get(0).intensity() > tap.heatSources().get(0).intensity());
        assertTrue(full.emitters().get(0).scale() > tap.emitters().get(0).scale());
    }

    @Test
    void verticalCastStillArcsWithoutNaN() {
        Vec3 below = EYE.add(0, -10, 0);
        for (Vec3 p : FireFists.describeCast(EYE, below, 0.5f, false).ribbons().get(0).points()) {
            assertTrue(Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z));
        }
    }
}
