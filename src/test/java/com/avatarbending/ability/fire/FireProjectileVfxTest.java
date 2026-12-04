package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The look of a travelling fire projectile as data (Plan 1D T1+FFP; replaces the Plan 1D F3
 * {@code FireFists.describeCast} instant-beam tests). Flight is an ANCHORED sustained effect
 * (offsets from the entity), impact and fizzle are one-shot world-space plays.
 */
class FireProjectileVfxTest {

    private static final Vec3 AT = new Vec3(10.5, 65.0, -3.5);

    @Test
    void flightIsAnAnchoredEffectWithAnEmberStreamATrailRibbonAndHeldHeat() {
        VfxSpec spec = FireProjectileVfx.flight(VfxRamp.FIRE, 0.5f);

        assertFalse(spec.emitters().isEmpty(), "an ember stream");
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertEquals(Vec3.ZERO, e.origin(), "anchor-relative: centred on the entity, not a world position");
            assertEquals(VfxRamp.FIRE, e.ramp());
        }
        assertEquals(VfxSpec.FLAME_EMBER, spec.emitters().get(0).sprite());
        // VFX engine: the fireball has a body - an orb mesh drawn by the construct's renderer.
        assertEquals(1, spec.meshes().size());
        assertEquals(MeshKind.ORB, spec.meshes().get(0).kind());
        assertEquals(Vec3.ZERO, spec.meshes().get(0).origin());
        assertEquals(1, spec.ribbons().size());
        assertTrue(spec.ribbons().get(0).isAnchorTrail(), "the ribbon follows the entity's real path");
        assertTrue(spec.hasAnchorTrail());
        assertEquals(1, spec.heatSources().size());
        assertEquals(Vec3.ZERO, spec.heatSources().get(0).position());
    }

    @Test
    void theRampIsHonouredEverywhere() {
        assertBlue(FireProjectileVfx.flight(VfxRamp.BLUE_FIRE, 1f));
        assertBlue(FireProjectileVfx.impact(AT, VfxRamp.BLUE_FIRE, 1f));
        assertBlue(FireProjectileVfx.fizzle(AT, VfxRamp.BLUE_FIRE, 1f));
        assertBlue(FireProjectileVfx.scorch(AT, new Vec3(0, 1, 0), VfxRamp.BLUE_FIRE, 1f));
    }

    /** Every flame-coloured part follows the ramp; only the dust puff keeps its own beige and brown. */
    static void assertBlue(VfxSpec spec) {
        for (VfxSpec.Emitter e : spec.emitters()) {
            if (e.sprite().equals(VfxSprite.SMOKE.id())) {
                assertEquals(VfxRamp.SMOKE, e.ramp());
            } else if (e.sprite().equals(VfxSprite.DUST.id())) {
                assertTrue(e.ramp() == VfxRamp.DUST_LIGHT || e.ramp() == VfxRamp.DUST_DARK, "dust puffs are flat beige or brown");
            } else {
                assertEquals(VfxRamp.BLUE_FIRE, e.ramp(), "emitter " + e.sprite());
            }
        }
        spec.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        spec.meshes().forEach(m -> assertEquals(VfxRamp.BLUE_FIRE, m.ramp(), "mesh " + m.kind()));
    }

    @Test
    void powerMakesTheFireballBiggerBrighterAndDenser() {
        VfxSpec tap = FireProjectileVfx.flight(VfxRamp.FIRE, 0f);
        VfxSpec full = FireProjectileVfx.flight(VfxRamp.FIRE, 1f);
        assertTrue(full.emitters().get(0).scale() > tap.emitters().get(0).scale());
        assertTrue(full.emitters().get(0).baseCount() > tap.emitters().get(0).baseCount());
        assertTrue(full.ribbons().get(0).width() > tap.ribbons().get(0).width());
        assertTrue(full.ribbons().get(0).brightness() > tap.ribbons().get(0).brightness());
        assertTrue(full.heatSources().get(0).intensity() > tap.heatSources().get(0).intensity());
        assertTrue(full.meshes().get(0).radius() > tap.meshes().get(0).radius());
    }

    @Test
    void theBallIsAboutAMetreAcrossAndTheChargedTailIsAboutOneBlockWide() {
        VfxSpec tap = FireProjectileVfx.flight(VfxRamp.FIRE, 0f);
        VfxSpec full = FireProjectileVfx.flight(VfxRamp.FIRE, 1f);
        assertEquals(0.85f, tap.meshes().get(0).radius(), 1e-4f);
        assertEquals(1.05f, full.meshes().get(0).radius(), 1e-4f);
        assertEquals(1.0f, full.ribbons().get(0).width(), 1e-4f);
        assertEquals(0.6f, tap.ribbons().get(0).width(), 1e-4f);
    }

    @Test
    void sustainedEmitterCountsStaySmallBecauseTheyArePerClientTick() {
        for (VfxSpec.Emitter e : FireProjectileVfx.flight(VfxRamp.FIRE, 1f).emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 8, "per-tick base count " + e.baseCount());
        }
    }

    /** Plan 1D amendment B split (ported from the old FireFistsVfxCountTest): the server decides a
     *  quality-independent BASE count; each viewer's client scales it. */
    @Test
    void theBaseCountIsQualityIndependentAndEachViewerScalesItThemselves() {
        int base = FireProjectileVfx.flight(VfxRamp.FIRE, 0.5f).emitters().get(0).baseCount();
        assertTrue(VfxQuality.ULTRA.scaleParticles(base) > VfxQuality.LOW.scaleParticles(base));
        assertTrue(VfxQuality.HIGH.scaleParticles(base) > VfxQuality.MEDIUM.scaleParticles(base));
        int tapBase = FireProjectileVfx.flight(VfxRamp.FIRE, 0f).emitters().get(0).baseCount();
        assertTrue(VfxQuality.LOW.scaleParticles(tapBase) >= 1, "never zero particles at LOW quality");
    }

    @Test
    void impactIsAWorldSpaceSphereBurstWithHeatAndNoAnchorTrail() {
        VfxSpec spec = FireProjectileVfx.impact(AT, VfxRamp.FIRE, 0.5f);
        assertFalse(spec.hasAnchorTrail(), "a one-shot play has no anchor");
        assertTrue(spec.emitters().size() >= 1, "bold sparks (flash and bloom are meshes; a light hit leaves no smoke)");
        assertTrue(spec.emitters().stream().anyMatch(e -> e.sprite().equals(VfxSprite.SPARK.id())));
        assertTrue(spec.emitters().stream().noneMatch(e -> e.sprite().equals(VfxSprite.SMOKE.id())), "no grey puff on a light hit");
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH && m.origin().equals(AT)));
        VfxSpec.Emitter burst = spec.emitters().get(0);
        assertEquals(EmitterShape.SPHERE, burst.shape());
        assertEquals(AT, burst.origin());
        assertTrue(burst.radius() > 0);
        assertEquals(1, spec.heatSources().size());
        assertEquals(AT, spec.heatSources().get(0).position());
    }

    @Test
    void aBiggerShotMakesABiggerImpact() {
        VfxSpec.Emitter tap = FireProjectileVfx.impact(AT, VfxRamp.FIRE, 0f).emitters().get(0);
        VfxSpec.Emitter full = FireProjectileVfx.impact(AT, VfxRamp.FIRE, 1f).emitters().get(0);
        assertTrue(full.scale() > tap.scale());
        assertTrue(full.baseCount() > tap.baseCount());
    }

    @Test
    void aHeavyShotJoltsTheCameraAndATapDoesNot() {
        assertTrue(FireProjectileVfx.impact(AT, VfxRamp.FIRE, 0f).shakes().isEmpty());
        assertFalse(FireProjectileVfx.impact(AT, VfxRamp.FIRE, 1f).shakes().isEmpty());
    }

    @Test
    void aBlockHitLeavesAScorchOnTheStruckFaceAndAShockwaveInItsPlane() {
        Vec3 wall = new Vec3(-1, 0, 0);
        VfxSpec spec = FireProjectileVfx.scorch(AT, wall, VfxRamp.FIRE, 0.5f);
        assertEquals(1, spec.decals().size());
        assertEquals(DecalKind.SCORCH, spec.decals().get(0).kind());
        assertEquals(wall, spec.decals().get(0).normal());
        assertEquals(AT, spec.decals().get(0).position());
        VfxSpec.Mesh wave = spec.meshes().get(0);
        assertEquals(MeshKind.SHOCKWAVE, wave.kind());
        assertEquals(wall, wave.axis(), "the shockwave lies flat on the wall");
    }

    @Test
    void fizzleIsASmallWorldSpaceBurstWithoutHeat() {
        VfxSpec spec = FireProjectileVfx.fizzle(AT, VfxRamp.FIRE, 1f);
        assertFalse(spec.hasAnchorTrail());
        assertEquals(AT, spec.emitters().get(0).origin());
        assertTrue(spec.heatSources().isEmpty(), "running out of range is not a hot impact");
        assertTrue(spec.emitters().get(0).baseCount()
                < FireProjectileVfx.impact(AT, VfxRamp.FIRE, 1f).emitters().get(0).baseCount());
    }

    @Test
    void powerIsClampedAndNaNIsTreatedAsZero() {
        assertEquals(FireProjectileVfx.flight(VfxRamp.FIRE, 1f), FireProjectileVfx.flight(VfxRamp.FIRE, 9f));
        assertEquals(FireProjectileVfx.flight(VfxRamp.FIRE, 0f), FireProjectileVfx.flight(VfxRamp.FIRE, Float.NaN));
        assertEquals(FireProjectileVfx.impact(AT, VfxRamp.FIRE, 0f), FireProjectileVfx.impact(AT, VfxRamp.FIRE, -4f));
    }

    @Test
    void theImpactBloomsAboutTwoBlocksAtATapAndMoreWhenCharged() {
        float tap = bloomDiameter(FireProjectileVfx.impact(AT, VfxRamp.FIRE, 0f));
        float full = bloomDiameter(FireProjectileVfx.impact(AT, VfxRamp.FIRE, 1f));
        assertEquals(2.0f, tap, 1e-4f);
        assertEquals(3.0f, full, 1e-4f);
    }

    private static float bloomDiameter(VfxSpec spec) {
        return spec.meshes().stream().filter(m -> m.kind() == MeshKind.ORB)
                .map(m -> m.radius() * 2f).max(Float::compare).orElseThrow();
    }
}
