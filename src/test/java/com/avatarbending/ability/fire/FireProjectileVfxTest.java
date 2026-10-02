package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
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
            assertEquals(VfxSpec.FLAME_EMBER, e.sprite());
            assertEquals(VfxRamp.FIRE, e.ramp());
        }
        assertEquals(1, spec.ribbons().size());
        assertTrue(spec.ribbons().get(0).isAnchorTrail(), "the ribbon follows the entity's real path");
        assertTrue(spec.hasAnchorTrail());
        assertEquals(1, spec.heatSources().size());
        assertEquals(Vec3.ZERO, spec.heatSources().get(0).position());
    }

    @Test
    void theRampIsHonouredEverywhere() {
        VfxSpec blue = FireProjectileVfx.flight(VfxRamp.BLUE_FIRE, 1f);
        blue.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
        blue.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        VfxSpec impact = FireProjectileVfx.impact(AT, VfxRamp.BLUE_FIRE, 1f);
        impact.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
        VfxSpec fizzle = FireProjectileVfx.fizzle(AT, VfxRamp.BLUE_FIRE, 1f);
        fizzle.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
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
        assertEquals(1, spec.emitters().size());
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
    void fizzleIsASmallWorldSpaceBurstWithoutHeat() {
        VfxSpec spec = FireProjectileVfx.fizzle(AT, VfxRamp.FIRE, 1f);
        assertFalse(spec.hasAnchorTrail());
        assertEquals(1, spec.emitters().size());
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
}
