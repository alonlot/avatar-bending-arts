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
        FireVfxAssert.followsRamp(blue, VfxRamp.BLUE_FIRE);
        blue.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        VfxSpec orange = FireBladeVfx.slash(EYE, FORWARD, VfxRamp.FIRE);
        FireVfxAssert.followsRamp(orange, VfxRamp.FIRE);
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
                assertEquals(1.0, e.axis().length(), 1e-6, "the ring lies in the disc's plane (a unit normal)");
                assertTrue(e.axis().y > 0.4, "the disc is tilted toward the camera, not stood on edge");
                assertTrue(e.radius() >= 0.4f, "the ring is the disc's visible rim");
            }
        }
        assertTrue(ring, "a ring emitter draws the disc");
        spec.heatSources().forEach(h -> assertEquals(Vec3.ZERO, h.position()));
    }

    @Test
    void theDiscFlightHonoursTheRampAndPower() {
        VfxSpec blue = FireBladeVfx.discFlight(VfxRamp.BLUE_FIRE, 1f);
        FireVfxAssert.followsRamp(blue, VfxRamp.BLUE_FIRE);
        blue.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        VfxSpec weak = FireBladeVfx.discFlight(VfxRamp.FIRE, 0f);
        VfxSpec strong = FireBladeVfx.discFlight(VfxRamp.FIRE, 1f);
        assertTrue(strong.ribbons().get(0).width() > weak.ribbons().get(0).width());
    }

    @Test
    void theFlyingDiscIsAFilledSpinningWheelAboutOneBlockWide() {
        VfxSpec spec = FireBladeVfx.discFlight(VfxRamp.FIRE, 0.5f);
        long spinning = spec.meshes().stream()
                .filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CRESCENT && Math.abs(m.spin()) > 0.5f)
                .count();
        assertTrue(spinning >= 3, "three or more flame spokes turn on the disc, got " + spinning);
        float widest = 0f;
        for (VfxSpec.Mesh m : spec.meshes()) {
            if (m.kind() == com.avatarbending.primitive.MeshKind.CRESCENT) widest = Math.max(widest, m.radius());
        }
        assertTrue(widest >= 0.45f && widest <= 0.75f, "about one block across (radius ~0.6), got " + widest);
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.CRESCENT
                        && m.arcDegrees() >= 350f),
                "a full rim ring");
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.ORB),
                "a hotter core");
    }

    @Test
    void theDiscTrailIsShortNotAStreak() {
        VfxSpec spec = FireBladeVfx.discFlight(VfxRamp.FIRE, 1f);
        assertTrue(spec.ribbons().get(0).anchorTrailTicks() <= 4, "a short tail only");
    }

    @Test
    void theDiscImpactIsAFlashAndACrackRing() {
        VfxSpec hit = FireBladeVfx.discImpact(new Vec3(1, 2, 3), VfxRamp.FIRE, 1f);
        assertTrue(hit.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.FLASH));
        assertTrue(hit.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.SHOCKWAVE));
        assertFalse(hit.emitters().isEmpty(), "sparks fly");
    }
}
