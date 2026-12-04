package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire's shared beats on the VFX engine: every family's impact, windup and release read the same. */
class FireLookTest {

    private static final Vec3 AT = new Vec3(3, 64, -2);

    @Test
    void anImpactHasAFlashABloomingBallAndSparks() {
        VfxSpec spec = FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 0.5f, false).build();
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.FLASH));
        assertTrue(spec.meshes().stream().anyMatch(m -> m.kind() == MeshKind.ORB));
        for (VfxSprite s : new VfxSprite[] {VfxSprite.SPARK}) {
            assertTrue(spec.emitters().stream().anyMatch(e -> e.sprite().equals(s.id())), "missing " + s);
        }
        assertFalse(spec.heatSources().isEmpty());
        assertTrue(spec.shakes().isEmpty(), "a light hit does not shake the camera");
        FireVfxAssert.followsRamp(spec, VfxRamp.FIRE);
    }

    @Test
    void anImpactThrowsThreeToEightBoldSparksHeavyHitsMost() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            int light = sparks(FireLook.impact(VfxSpec.builder(), AT, ramp, 0f, false).build());
            int mid = sparks(FireLook.impact(VfxSpec.builder(), AT, ramp, 0.5f, false).build());
            int heavy = sparks(FireLook.impact(VfxSpec.builder(), AT, ramp, 1f, true).build());
            assertEquals(3, light);
            assertEquals(8, heavy);
            assertTrue(mid >= 3 && mid <= 8 && light <= mid && mid <= heavy);
        }
    }

    @Test
    void aFlatTwoToneDustPuffComesOnlyFromHeavyHits() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            VfxSpec light = FireLook.impact(VfxSpec.builder(), AT, ramp, 0.5f, false).build();
            VfxSpec heavy = FireLook.impact(VfxSpec.builder(), AT, ramp, 1f, true).build();
            assertTrue(light.emitters().stream().noneMatch(e -> e.sprite().equals(VfxSprite.DUST.id())), "no puff on a light hit");
            assertTrue(heavy.emitters().stream().noneMatch(e -> e.sprite().equals(VfxSprite.SMOKE.id())), "never grey smoke");
            assertTrue(heavy.emitters().stream().anyMatch(e -> e.sprite().equals(VfxSprite.DUST.id()) && e.ramp() == VfxRamp.DUST_LIGHT), "beige body");
            assertTrue(heavy.emitters().stream().anyMatch(e -> e.sprite().equals(VfxSprite.DUST.id()) && e.ramp() == VfxRamp.DUST_DARK), "brown rim");
            heavy.emitters().stream().filter(e -> e.sprite().equals(VfxSprite.DUST.id())).forEach(e ->
                    assertTrue(e.lifetimeTicks() >= 10 && e.lifetimeTicks() <= 55, "puff life 10-55 t, got " + e.lifetimeTicks()));
        }
    }

    @Test
    void anImpactIsFlashBloomSparksAndAFewPuffsNotACloudOfParticles() {
        VfxSpec spec = FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 1f, true).build();
        int particles = spec.emitters().stream().mapToInt(e -> e.baseCount()).sum();
        assertTrue(particles <= 8 + 4, "sparks plus a few puffs, got " + particles);
    }

    private static int sparks(VfxSpec spec) {
        return spec.emitters().stream().filter(e -> e.sprite().equals(VfxSprite.SPARK.id())).mapToInt(e -> e.baseCount()).sum();
    }

    @Test
    void aHeavyImpactShakesHarderTheMoreItsPower() {
        VfxSpec soft = FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 0f, true).build();
        VfxSpec hard = FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 1f, true).build();
        assertEquals(1, hard.shakes().size());
        assertTrue(hard.shakes().get(0).strength() > soft.shakes().get(0).strength());
        assertTrue(hard.shakes().get(0).radius() > soft.shakes().get(0).radius());
    }

    @Test
    void aScorchLiesOnTheStruckFaceAndLastsLong() {
        Vec3 wall = new Vec3(0, 0, -3);
        VfxSpec spec = FireLook.scorch(VfxSpec.builder(), AT, wall, VfxRamp.BLUE_FIRE, 1f).build();
        VfxSpec.Decal d = spec.decals().get(0);
        assertEquals(DecalKind.SCORCH, d.kind());
        assertEquals(new Vec3(0, 0, -1), d.normal(), "the normal is unit length");
        assertEquals(FireLook.SCORCH_TICKS, d.lifetimeTicks());
        assertEquals(MeshKind.SHOCKWAVE, spec.meshes().get(0).kind());
        FireVfxAssert.followsRamp(spec, VfxRamp.BLUE_FIRE);
    }

    @Test
    void theWindupGathersInwardAndGrowsWithPower() {
        VfxSpec small = FireLook.windup(VfxSpec.builder(), AT, VfxRamp.FIRE, 0f).build();
        VfxSpec big = FireLook.windup(VfxSpec.builder(), AT, VfxRamp.FIRE, 1f).build();
        assertTrue(big.meshes().get(0).radius() > small.meshes().get(0).radius());
        assertTrue(small.emitters().get(0).speed() < 0f, "embers are drawn IN to the hand");
    }

    @Test
    void theReleaseThrowsFlameAlongItsDirection() {
        Vec3 dir = new Vec3(1, 0, 0);
        VfxSpec spec = FireLook.release(VfxSpec.builder(), AT, dir, VfxRamp.FIRE, 0.5f).build();
        assertEquals(MeshKind.FLASH, spec.meshes().get(0).kind());
        spec.emitters().forEach(e -> assertEquals(dir, e.axis()));
    }

    @Test
    void powerIsClampedAndNaNIsZero() {
        assertEquals(FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 1f, true).build(),
                FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 5f, true).build());
        assertEquals(FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, 0f, true).build(),
                FireLook.impact(VfxSpec.builder(), AT, VfxRamp.FIRE, Float.NaN, true).build());
    }
}
