package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Blade's looks as data: the L crescent, the R throw flourish and the disc's flight. */
class FireBladeVfxTest {

    private static final Vec3 EYE = new Vec3(10.5, 65.62, -3.5);
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    @Test
    void theSlashIsARibbonThroughTheCrescentPointsInWorldSpace() {
        VfxSpec spec = FireBladeVfx.slash(EYE, FORWARD, VfxRamp.FIRE);

        assertEquals(1, spec.ribbons().size());
        VfxSpec.Ribbon ribbon = spec.ribbons().get(0);
        assertFalse(ribbon.isAnchorTrail(), "a one-shot play cannot carry an anchor trail");
        assertTrue(ribbon.points().size() >= 5, "enough points for a smooth crescent");

        Vec3 first = ribbon.points().get(0);
        Vec3 last = ribbon.points().get(ribbon.points().size() - 1);
        // Facing +Z the caster's right is -X: the slash starts on the right, low, and ends left, high.
        assertTrue(first.x < EYE.x && last.x > EYE.x, "right of the caster to left of the caster (world -X to +X)");
        assertTrue(first.y < EYE.y && last.y > EYE.y, "low to high");
        for (Vec3 p : ribbon.points()) {
            assertTrue(p.z > EYE.z, "every point is in front of the caster");
            assertTrue(p.distanceTo(EYE) <= FireBladeCurve.ARC_RANGE, "inside the damage reach");
        }
    }

    @Test
    void theSlashFollowsTheLookDirection() {
        VfxSpec east = FireBladeVfx.slash(EYE, new Vec3(1, 0, 0), VfxRamp.FIRE);
        for (Vec3 p : east.ribbons().get(0).points()) {
            assertTrue(p.x > EYE.x, "facing +X every point is east of the eye");
        }
    }

    @Test
    void theSlashHasEmbersAHeatSourceAndHonoursTheRamp() {
        VfxSpec blue = FireBladeVfx.slash(EYE, FORWARD, VfxRamp.BLUE_FIRE);
        assertFalse(blue.emitters().isEmpty());
        assertFalse(blue.heatSources().isEmpty());
        blue.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
        blue.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        VfxSpec orange = FireBladeVfx.slash(EYE, FORWARD, VfxRamp.FIRE);
        orange.emitters().forEach(e -> assertEquals(VfxRamp.FIRE, e.ramp()));
    }

    @Test
    void theSlashSurvivesAVerticalLook() {
        assertDoesNotThrow(() -> FireBladeVfx.slash(EYE, new Vec3(0, 1, 0), VfxRamp.FIRE));
        assertDoesNotThrow(() -> FireBladeVfx.slash(EYE, new Vec3(0, -1, 0), VfxRamp.FIRE));
    }

    @Test
    void theThrowFlourishIsAConeAlongTheThrow() {
        Vec3 at = EYE.add(0, 0, 0.6);
        VfxSpec spec = FireBladeVfx.discThrow(at, FORWARD, VfxRamp.FIRE);
        assertFalse(spec.emitters().isEmpty());
        VfxSpec.Emitter cone = spec.emitters().get(0);
        assertEquals(EmitterShape.CONE, cone.shape());
        assertEquals(at, cone.origin());
        assertEquals(FORWARD, cone.axis().normalize());
        assertTrue(spec.ribbons().isEmpty());
    }

    @Test
    void theDiscFlightIsAnAnchoredEffectWithASpinningRingAndATrail() {
        VfxSpec spec = FireBladeVfx.discFlight(VfxRamp.FIRE, 1f);
        assertTrue(spec.hasAnchorTrail(), "the ribbon follows the disc's real path");
        boolean ring = false;
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertEquals(Vec3.ZERO, e.origin(), "anchor-relative: centred on the disc");
            assertEquals(VfxSpec.FLAME_EMBER, e.sprite());
            if (e.shape() == EmitterShape.RING) {
                ring = true;
                assertEquals(new Vec3(0, 1, 0), e.axis(), "a flat disc: the ring lies in the horizontal plane");
                assertTrue(e.radius() >= 0.4f, "the ring is the disc's visible rim");
            }
        }
        assertTrue(ring, "a ring emitter draws the disc");
        spec.heatSources().forEach(h -> assertEquals(Vec3.ZERO, h.position()));
    }

    @Test
    void theDiscFlightHonoursTheRampAndPower() {
        VfxSpec blue = FireBladeVfx.discFlight(VfxRamp.BLUE_FIRE, 1f);
        blue.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
        blue.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        VfxSpec weak = FireBladeVfx.discFlight(VfxRamp.FIRE, 0f);
        VfxSpec strong = FireBladeVfx.discFlight(VfxRamp.FIRE, 1f);
        assertTrue(strong.ribbons().get(0).width() > weak.ribbons().get(0).width());
    }
}
