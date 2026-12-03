package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fireball Barrage's looks as data: the muzzle flare and the lean dart flight (Plan 1D task 7). */
class FireballBarrageVfxTest {

    @Test
    void theMuzzleIsAConeOfSparksAtTheHandAlongTheAim() {
        Vec3 at = new Vec3(10.5, 65.8, -3.5), forward = new Vec3(0, 0, 1);
        VfxSpec spec = FireballBarrageVfx.muzzle(at, forward, VfxRamp.FIRE, 20f);

        VfxSpec.Emitter e = spec.emitters().get(spec.emitters().size() - 1);
        assertEquals(EmitterShape.CONE, e.shape());
        assertEquals(at, e.origin());
        assertEquals(20f, e.halfAngleDegrees(), 1e-6);
        assertFalse(spec.heatSources().isEmpty());
        assertFalse(spec.hasAnchorTrail(), "a one-shot play cannot carry an anchor trail");
    }

    @Test
    void theMuzzleConeIsClampedAndNanSafe() {
        Vec3 at = Vec3.ZERO, fwd = new Vec3(0, 0, 1);
        assertDoesNotThrow(() -> FireballBarrageVfx.muzzle(at, fwd, VfxRamp.FIRE, Float.NaN));
        assertDoesNotThrow(() -> FireballBarrageVfx.muzzle(at, fwd, VfxRamp.FIRE, 9999f));
        assertDoesNotThrow(() -> FireballBarrageVfx.muzzle(at, fwd, VfxRamp.FIRE, -5f));
    }

    @Test
    void theDartFlightIsAnchoredSoEveryOffsetIsRelativeToTheDart() {
        VfxSpec spec = FireballBarrageVfx.dartFlight(VfxRamp.FIRE, 0.2f);
        assertTrue(spec.hasAnchorTrail(), "the dart leaves a trail along its real path");
        spec.emitters().forEach(e -> assertEquals(Vec3.ZERO, e.origin()));
        spec.heatSources().forEach(h -> assertEquals(Vec3.ZERO, h.position()));
    }

    @Test
    void theDartFlightIsLeanerThanAFireFistsFireball() {
        VfxSpec dart = FireballBarrageVfx.dartFlight(VfxRamp.FIRE, 0.2f);
        VfxSpec fireball = FireProjectileVfx.flight(VfxRamp.FIRE, 0.2f);
        int dartParticles = dart.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        int ballParticles = fireball.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        assertTrue(dartParticles < ballParticles,
                "up to nine darts fly at once: " + dartParticles + " vs " + ballParticles);
    }

    @Test
    void theClawRodIsAnAnchoredLongRodWithARingAtItsHead() {
        Vec3 dir = new Vec3(0, 0, 1);
        VfxSpec rod = FireballBarrageVfx.clawFlight(VfxRamp.FIRE, 0.02f, dir);
        assertTrue(rod.hasAnchorTrail(), "the ribbon follows the rod from the hand");
        assertTrue(rod.ribbons().get(0).anchorTrailTicks() >= 6, "a long trail: the rod stays attached to the hand");
        assertTrue(rod.meshes().stream().anyMatch(m -> m.kind() == MeshKind.RING), "a shock ring at the head");
        assertTrue(rod.meshes().stream().anyMatch(m -> m.kind() == MeshKind.ORB && m.length() >= 3f), "a comet tail");
        rod.emitters().forEach(e -> assertEquals(Vec3.ZERO, e.origin()));
        assertDoesNotThrow(() -> FireballBarrageVfx.clawFlight(VfxRamp.FIRE, Float.NaN, Vec3.ZERO));
        assertDoesNotThrow(() -> FireballBarrageVfx.clawFlight(VfxRamp.FIRE, 5f, null));
        FireVfxAssert.followsRamp(FireballBarrageVfx.clawFlight(VfxRamp.BLUE_FIRE, 0.02f, dir), VfxRamp.BLUE_FIRE);
    }

    @Test
    void masterTierThrowsBlueFireEverywhere() {
        for (VfxSpec spec : new VfxSpec[] {
                FireballBarrageVfx.muzzle(Vec3.ZERO, new Vec3(0, 0, 1), VfxRamp.BLUE_FIRE, 10f),
                FireballBarrageVfx.dartFlight(VfxRamp.BLUE_FIRE, 0.2f)}) {
            FireVfxAssert.followsRamp(spec, VfxRamp.BLUE_FIRE);
            spec.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        }
    }

    @Test
    void powerIsClampedAndNanSafe() {
        assertDoesNotThrow(() -> FireballBarrageVfx.dartFlight(VfxRamp.FIRE, Float.NaN));
        assertDoesNotThrow(() -> FireballBarrageVfx.dartFlight(VfxRamp.FIRE, 50f));
        assertDoesNotThrow(() -> FireballBarrageVfx.dartFlight(VfxRamp.FIRE, -50f));
    }
}
