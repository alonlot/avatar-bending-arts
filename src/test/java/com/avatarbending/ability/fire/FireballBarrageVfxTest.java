package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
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

        assertEquals(1, spec.emitters().size());
        VfxSpec.Emitter e = spec.emitters().get(0);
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
    void masterTierThrowsBlueFireEverywhere() {
        for (VfxSpec spec : new VfxSpec[] {
                FireballBarrageVfx.muzzle(Vec3.ZERO, new Vec3(0, 0, 1), VfxRamp.BLUE_FIRE, 10f),
                FireballBarrageVfx.dartFlight(VfxRamp.BLUE_FIRE, 0.2f)}) {
            spec.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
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
