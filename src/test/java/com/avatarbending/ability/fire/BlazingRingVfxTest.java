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
    void theSweepIsOneBandThatStartsCloseAndRollsOutwardOverFifteenTicks() {
        VfxSpec spec = BlazingRingVfx.sweep(FEET, VfxRamp.FIRE);
        VfxSpec.Mesh band = spec.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.RING)
                .findFirst().orElseThrow();
        assertEquals((float) BlazingRingMath.ROLL_START_RADIUS, band.radius(), 1e-6, "the band starts about 1 block out");
        assertTrue(band.length() >= 1.0f, "about a body tall");
        VfxSpec.Mesh sheet = spec.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.SHOCKWAVE)
                .findFirst().orElseThrow();
        assertEquals((float) BlazingRingMath.ROLL_END_RADIUS, sheet.radius(), 1e-6, "the floor sheet grows to the outer edge");
        assertEquals(BlazingRingMath.ROLL_TICKS, sheet.lifetimeTicks(), "over the whole roll");
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertEquals(EmitterShape.RING, e.shape());
            assertEquals(UP, e.axis(), "a flat ring in the horizontal plane");
            assertTrue(e.origin().y >= FEET.y && e.origin().y < FEET.y + 1.0, "at foot level: a LOW kick");
            assertTrue(e.speed() > 0f, "expanding");
            assertTrue(e.radius() <= 1.6f, "starts close round the caster and rolls out: " + e.radius());
        }
        assertFalse(spec.heatSources().isEmpty());
        assertTrue(spec.ribbons().isEmpty(), "no flat ribbons: they would be edge-on at eye level");
    }

    @Test
    void theRollStepsMoveTheSameBandOutwardAndFadeItPastTheDamageEdge() {
        float prev = 0f;
        for (int step = 1; step <= BlazingRingVfx.ROLL_STEPS; step++) {
            VfxSpec spec = BlazingRingVfx.rollStep(FEET, VfxRamp.FIRE, step);
            VfxSpec.Mesh band = spec.meshes().get(0);
            assertEquals(com.avatarbending.primitive.MeshKind.RING, band.kind());
            assertEquals((float) BlazingRingMath.rollRadius(step * BlazingRingVfx.ROLL_STEP_TICKS), band.radius(), 1e-6);
            assertTrue(band.radius() > prev, "outward: step " + step);
            assertTrue(band.lifetimeTicks() > BlazingRingVfx.ROLL_STEP_TICKS, "steps overlap: one continuous band");
            prev = band.radius();
        }
        assertEquals((float) BlazingRingMath.ROLL_END_RADIUS, prev, 1e-6, "the last step is the outer edge");
        VfxSpec last = BlazingRingVfx.rollStep(FEET, VfxRamp.FIRE, BlazingRingVfx.ROLL_STEPS);
        VfxSpec mid = BlazingRingVfx.rollStep(FEET, VfxRamp.FIRE, 3);
        assertTrue(last.meshes().get(0).intensity() < mid.meshes().get(0).intensity(), "the outer edge is fainter");
    }

    @Test
    void everyPartHonoursTheRamp() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            FireVfxAssert.followsLayeredRamp(BlazingRingVfx.sweep(FEET, ramp), ramp);
            FireVfxAssert.followsLayeredRamp(BlazingRingVfx.rollStep(FEET, ramp, 4), ramp);
            FireVfxAssert.followsLayeredRamp(BlazingRingVfx.groundFlame(ramp), ramp);
            FireVfxAssert.followsLayeredRamp(BlazingRingVfx.groundSmoke(FEET), ramp);
            FireVfxAssert.followsRamp(BlazingRingVfx.conjure(FEET, ramp), ramp);
            FireVfxAssert.followsRamp(BlazingRingVfx.suspended(ramp), ramp);
            FireVfxAssert.followsRamp(BlazingRingVfx.fizzle(FEET, ramp), ramp);
        }
    }

    @Test
    void theBurstLeavesTheCasterReadable() {
        VfxSpec spec = BlazingRingVfx.sweep(FEET, VfxRamp.FIRE);
        for (VfxSpec.Mesh m : spec.meshes()) {
            assertNotEquals(com.avatarbending.primitive.MeshKind.FLASH, m.kind(), "no flash on the caster");
            assertTrue(m.intensity() <= 2.0f, "bloom stays low: " + m.kind() + " " + m.intensity());
            assertTrue(m.lifetimeTicks() <= BlazingRingMath.ROLL_TICKS, "the band is gone when the roll ends: " + m.kind());
        }
        spec.heatSources().forEach(h -> assertTrue(h.intensity() <= 0.3f, "haze near the caster stays low"));
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.RING
                && m.origin().y < FEET.y + 0.5), "a hot layer low on the ground");
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.RING
                && m.origin().y >= FEET.y + 0.5), "and the tall layer at waist height");
    }

    @Test
    void aGroundFlameIsAnAnchoredToolkitFlameWithNoVanillaParticle() {
        VfxSpec spec = BlazingRingVfx.groundFlame(VfxRamp.FIRE);
        assertFalse(spec.ribbons().isEmpty(), "ribbon tongues");
        assertFalse(spec.emitters().isEmpty(), "soft flame sprites");
        assertTrue(spec.ribbons().stream().noneMatch(VfxSpec.Ribbon::isAnchorTrail));
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            r.points().forEach(p -> assertTrue(p.length() < 2.0, "anchor-relative offsets, not world positions"));
        }
        for (VfxSpec.Emitter e : spec.emitters()) {
            boolean toolkit = e.sprite().equals(VfxSpec.FLAME_EMBER)
                    || com.avatarbending.vfx.VfxSprite.byId(e.sprite()) != null;
            assertTrue(toolkit, "no vanilla particle: " + e.sprite());
            assertTrue(e.baseCount() <= 3, "sustained bases are per client tick: keep them small");
        }
        assertFalse(spec.heatSources().isEmpty());
    }

    @Test
    void theScorchIsAGlowingDecalThatLastsAsLongAsTheFlame() {
        VfxSpec spec = BlazingRingVfx.groundScorch(FEET, BlazingRingMath.GROUND_FLAME_LIFE_TICKS);
        assertEquals(1, spec.decals().size());
        VfxSpec.Decal d = spec.decals().get(0);
        assertEquals(com.avatarbending.primitive.DecalKind.CHAR, d.kind());
        assertEquals(UP, d.normal());
        assertEquals(BlazingRingMath.GROUND_FLAME_LIFE_TICKS, d.lifetimeTicks());
        VfxSpec smoke = BlazingRingVfx.groundSmoke(FEET);
        assertTrue(smoke.emitters().stream().allMatch(e -> e.sprite().equals(
                com.avatarbending.vfx.VfxSprite.SMOKE.id())), "toolkit soft smoke, never vanilla large smoke");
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
