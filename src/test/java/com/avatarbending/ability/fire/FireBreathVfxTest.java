package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Breathing's looks as data: the cast burst, the anchored flame and the smoke cloud. */
class FireBreathVfxTest {

    private static final Vec3 MOUTH = new Vec3(0.3, -0.15, 0);
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    private static int totalCount(VfxSpec spec) {
        return spec.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
    }

    @Test
    void theFlameFansOutOfTheMouthAlongTheAimAndAnchorsToTheConstruct() {
        VfxSpec spec = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 5.0, 5.0, 1.0, VfxRamp.FIRE, 0f);
        assertFalse(spec.hasAnchorTrail(), "the breath is not an entity trail");
        assertTrue(spec.ribbons().isEmpty(), "no ribbon: it would hang in the caster's own view");
        assertEquals(2, FireVfxAssert.flames(spec).size());
        // VFX engine: the breath has a body - a cone mesh from the mouth along the aim, as long as the reach.
        VfxSpec.Mesh cone = spec.meshes().get(0);
        assertEquals(com.avatarbending.primitive.MeshKind.CONE, cone.kind());
        assertEquals(0.0, cone.origin().distanceTo(MOUTH), 1e-12);
        assertEquals(0.0, cone.axis().normalize().distanceTo(FORWARD), 1e-9);
        assertEquals(5.0, cone.length(), 1e-6);
        for (VfxSpec.Emitter e : FireVfxAssert.flames(spec)) {
            assertEquals(EmitterShape.CONE, e.shape());
            assertEquals(0.0, e.origin().distanceTo(MOUTH), 1e-12, "it leaves the mouth (an offset from the construct)");
            assertEquals(0.0, e.axis().distanceTo(FORWARD), 1e-12, "along the aim");
            assertTrue(e.speed() > 0f);
            assertEquals(VfxSpec.FLAME_EMBER, e.sprite());
        }
        assertEquals(1, spec.heatSources().size());
        assertTrue(spec.heatSources().get(0).position().z > MOUTH.z, "held heat sits along the flame, not behind the caster");
    }

    @Test
    void theFlameReachesAsFarAsItsReach() {
        VfxSpec shortSpec = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 1.5, 5.0, 1.0, VfxRamp.FIRE, 0f);
        VfxSpec fullSpec = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 5.0, 5.0, 1.0, VfxRamp.FIRE, 0f);
        float shortSpeed = shortSpec.emitters().get(0).speed(), fullSpeed = fullSpec.emitters().get(0).speed();
        assertTrue(fullSpeed > shortSpeed, "embers travel further when the flame reaches further");
        assertEquals(5.0, fullSpeed * fullSpec.emitters().get(0).lifetimeTicks(), 1e-3,
                "speed * life is the reach: the embers die at the end of the flame");
    }

    @Test
    void aWiderConeOpensAtAWiderAngleAndChargeThickensIt() {
        VfxSpec plain = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 5.0, 5.0, 1.0, VfxRamp.FIRE, 0f);
        VfxSpec charged = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 5.0, 5.0, 2.5, VfxRamp.FIRE, 1f);
        assertTrue(charged.emitters().get(0).halfAngleDegrees() > plain.emitters().get(0).halfAngleDegrees());
        assertTrue(totalCount(charged) > totalCount(plain), "a held breath is denser");
        assertTrue(charged.emitters().get(0).scale() > plain.emitters().get(0).scale());
        assertDoesNotThrow(() -> FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 5.0, 5.0, 1.0, VfxRamp.FIRE, Float.NaN),
                "NaN power counts as 0");
    }

    @Test
    void theWallIsDenserThanTheConeAtTheSamePower() {
        VfxSpec cone = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 5.0, 5.0, 1.0, VfxRamp.FIRE, 0f);
        VfxSpec wall = FireBreathVfx.flame(FireBreathMode.WALL, MOUTH, FORWARD, 6.0, 6.0, 2.5, VfxRamp.FIRE, 0f);
        assertTrue(totalCount(wall) > totalCount(cone));
    }

    @Test
    void aFlameAgainstTheCastersFaceIsJustAPuffAtTheMouth() {
        VfxSpec spec = FireBreathVfx.flame(FireBreathMode.CONE, MOUTH, FORWARD, 0.0, 5.0, 1.0, VfxRamp.FIRE, 0f);
        assertEquals(1, spec.emitters().size());
        assertEquals(EmitterShape.SPHERE, spec.emitters().get(0).shape());
        assertEquals(0.0, spec.emitters().get(0).origin().distanceTo(MOUTH), 1e-12);
    }

    @Test
    void everyFlamePartHonoursTheRamp() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            VfxSpec spec = FireBreathVfx.flame(FireBreathMode.WALL, MOUTH, FORWARD, 6.0, 6.0, 2.5, ramp, 0.5f);
            FireVfxAssert.followsRamp(spec, ramp);
        }
    }

    @Test
    void theCastBurstIsAFlareAtTheMouthAndTheSmokeCastIsSmoke() {
        VfxSpec flare = FireBreathVfx.cast(FireBreathMode.CONE, new Vec3(4, 70, 4), FORWARD, VfxRamp.BLUE_FIRE);
        assertEquals(1, flare.emitters().size());
        assertEquals(VfxSpec.FLAME_EMBER, flare.emitters().get(0).sprite());
        assertEquals(VfxRamp.BLUE_FIRE, flare.emitters().get(0).ramp());
        assertFalse(flare.hasAnchorTrail());

        VfxSpec puff = FireBreathVfx.cast(FireBreathMode.SMOKE, new Vec3(4, 70, 4), FORWARD, VfxRamp.BLUE_FIRE);
        assertEquals(com.avatarbending.vfx.VfxSprite.SMOKE.id(), puff.emitters().get(0).sprite(),
                "the smokescreen's cast is smoke, not fire");
        assertTrue(puff.meshes().isEmpty(), "no flash for smoke");
        assertTrue(puff.heatSources().isEmpty(), "smoke gives off no heat haze");
        assertTrue(totalCount(FireBreathVfx.cast(FireBreathMode.WALL, new Vec3(4, 70, 4), FORWARD, VfxRamp.FIRE))
                > totalCount(flare), "the wall's burst is bigger");
    }

    @Test
    void theCloudIsSoftGreySmokeOnlyFillingASphereAtTheCentreWithNoHeat() {
        Vec3 centre = new Vec3(0, 0, 2);
        VfxSpec cloud = FireBreathVfx.cloud(centre, FireBreathCurve.SMOKE_VISUAL_RADIUS);
        assertTrue(cloud.heatSources().isEmpty(), "smoke is cold: no heat haze");
        assertTrue(cloud.ribbons().isEmpty());
        assertFalse(cloud.emitters().isEmpty());
        for (VfxSpec.Emitter e : cloud.emitters()) {
            assertEquals(EmitterShape.SPHERE, e.shape());
            assertEquals(0.0, e.origin().distanceTo(centre), 1e-12);
            assertTrue(e.radius() <= FireBreathCurve.SMOKE_VISUAL_RADIUS, "the smoke stays inside the puff");
            assertEquals(VfxSprite.SMOKE.id(), e.sprite(),
                    "only the soft smoke sprite: the ember sprite reads as pale drops, vanilla pixel smoke is banned");
            assertEquals(VfxRamp.SMOKE, e.ramp(), "grey, never blue");
            assertTrue(e.lifetimeTicks() <= 20, "a short puff (about a second), got " + e.lifetimeTicks());
        }
    }

    @Test
    void theDrawnPuffSitsAheadOfAndBelowTheGameplayCentreAndIsShort() {
        assertTrue(FireBreathCurve.SMOKE_VISUAL_AHEAD > 0 && FireBreathCurve.SMOKE_VISUAL_DROP > 0);
        assertTrue(FireBreathCurve.SMOKE_VISUAL_RADIUS < FireBreathCurve.SMOKE_RADIUS);
        assertTrue(FireBreathCurve.SMOKE_VISUAL_TICKS < FireBreathCurve.SMOKE_LIFE_TICKS);
    }

    @Test
    void sustainedCountsStayWithinTheSpecCapsAndSmall() {
        VfxSpec flame = FireBreathVfx.flame(FireBreathMode.WALL, MOUTH, FORWARD, 6.0, 6.0, 2.5, VfxRamp.BLUE_FIRE, 1f);
        VfxSpec cloud = FireBreathVfx.cloud(FORWARD, 4.0);
        for (VfxSpec spec : new VfxSpec[] {flame, cloud}) {
            assertTrue(spec.emitters().size() <= VfxSpec.MAX_EMITTERS);
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertTrue(e.baseCount() <= 10, "sustained base counts are per client tick: keep them small, got " + e.baseCount());
            }
        }
    }
}
