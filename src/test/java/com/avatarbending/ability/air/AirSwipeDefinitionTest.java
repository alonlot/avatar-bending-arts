package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 12: Air Swipe (spec ability 4) - the family, the crescent's numbers, its cues and its looks. */
class AirSwipeDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void airSwipeIsACrescentAndARedirect() {
        AirFamilyAssert.assertFamily(AirSwipe.ID, AirSwipe.REDIRECT, null);
    }

    @Test
    void theCrescentIsWidePiercingAndAGaleSlice() {
        for (float charge : new float[] {0f, 0.5f, 1f}) {
            AirProjectileConstruct.Params c = AirSwipe.crescent(NORTH, charge, AirSwipe.halfWidth(charge, 1f), 1f, 1f);
            assertEquals(AirProjectileConstruct.Shape.CRESCENT, c.shape());
            assertTrue(c.halfWidth() >= 1.5f, "wide: it sweeps everyone in its arc");
            assertTrue(c.pierce(), "it strikes everyone it crosses, each once");
            assertTrue(c.deflects(), "projectiles it crosses go its way");
            assertTrue(c.shears(), "gale slice: leaves, grass and flowers (master spec 5.4)");
            assertTrue(c.gusts(), "puts out what burns in its path");
            assertFalse(c.cuts(), "it shears plants, it does not cut blocks (that is Air Blades)");
            assertTrue(c.damage() > 0f && c.knockback() > 0f, "it strikes and knocks back");
            assertTrue(c.editBudget() > 0);
        }
    }

    @Test
    void aHeldSwipeIsWiderAndHarder() {
        assertEquals(1.5f, AirSwipe.halfWidth(0f, 1f), 1e-6f);
        assertEquals(3.0f, AirSwipe.halfWidth(1f, 1f), 1e-6f, "wide enough to deflect colossal projectiles");
        assertEquals(AirSwipe.MAX_HALF_WIDTH, AirSwipe.halfWidth(1f, 2f), 1e-6f, "capped with the focus");
        assertEquals(1.5f, AirSwipe.halfWidth(Float.NaN, 1f), 1e-6f, "a broken charge is a tap");
        AirProjectileConstruct.Params tap = AirSwipe.crescent(NORTH, 0f, 1.5f, 1f, 1f);
        AirProjectileConstruct.Params held = AirSwipe.crescent(NORTH, 1f, 3f, 1f, 1f);
        assertTrue(held.damage() > tap.damage() && held.knockback() > tap.knockback());
        assertTrue(held.editBudget() > tap.editBudget());
    }

    @Test
    void theStaffFocusScalesRangeAndDamage() {
        AirProjectileConstruct.Params bare = AirSwipe.crescent(NORTH, 1f, 3f, 1f, 1f);
        AirProjectileConstruct.Params staff = AirSwipe.crescent(NORTH, 1f, 3f, 1.5f, 1.25f);
        assertEquals(bare.range() * 1.5, staff.range(), 1e-6);
        assertEquals(bare.damage() * 1.25f, staff.damage(), 1e-5f);
    }

    @Test
    void everyBeatHasItsOwnCue() {
        assertEquals("air_windup_gather", AirLinks.cueFor(AirSwipe.ID, AirSwipe.ID, AirLinks.Phase.WINDUP).name());
        assertEquals("air_swipe_release", AirLinks.cueFor(AirSwipe.ID, AirSwipe.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_impact_gust", AirLinks.cueFor(AirSwipe.ID, AirSwipe.ID, AirLinks.Phase.IMPACT).name());
        assertEquals("air_swipe_redirect_release", AirLinks.cueFor(AirSwipe.REDIRECT, AirSwipe.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_impact_gust", AirLinks.cueFor(AirSwipe.REDIRECT, AirSwipe.ID, AirLinks.Phase.IMPACT).name(),
                "a caught projectile");
    }

    // ------------------------------------------------------------------ looks

    private static void assertAir(VfxSpec spec) {
        assertTrue(spec.heatSources().isEmpty(), "no heat");
        assertTrue(spec.emitters().stream().noneMatch(e -> VfxSpec.FLAME_EMBER.equals(e.sprite())), "air is never fire");
    }

    @Test
    void theCrescentEdgeIsWideAcrossTheHeadingWithItsBellyLeading() {
        List<Vec3> edge = AirVfx.crescentEdge(Vec3.ZERO, NORTH, 3f, 11);
        assertEquals(11, edge.size());
        Vec3 left = edge.get(0), mid = edge.get(5), right = edge.get(10);
        assertEquals(6.0, Math.abs(right.x - left.x), 1e-6, "tip to tip: twice the half width, across the heading");
        assertTrue(mid.z < left.z - 1.0 && mid.z < right.z - 1.0, "the belly leads (north is -z), the horns trail");
        assertTrue(Math.abs(right.y - left.y) > 0.5, "tilted: low-outside to high-across");
    }

    @Test
    void theReleaseLeavesACrescentRibbonAndDust() {
        VfxSpec r = AirVfx.swipeRelease(new Vec3(0, 1.3, -0.5), NORTH, Vec3.ZERO, 3f, 1f);
        assertAir(r);
        assertTrue(r.ribbons().size() >= 1, "the crescent is seen leaving the hand");
        List<Vec3> pts = r.ribbons().get(0).points();
        double span = pts.stream().mapToDouble(v -> v.x).max().orElse(0) - pts.stream().mapToDouble(v -> v.x).min().orElse(0);
        assertTrue(span >= 0.9 - 1e-3 && span <= 1.3 + 1e-3, "fight feel 2.4: a crescent 0.9-1.3 blocks long, " + span);
        assertEquals(1, r.ribbons().size(), "one edge stroke");
        assertTrue(r.emitters().stream().noneMatch(e -> AirVfx.STREAK.equals(e.sprite())), "no streak fans");
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.CLOUD.equals(e.sprite()) && e.ramp() == com.avatarbending.primitive.VfxRamp.AIR_BEIGE), "flat beige dust from the discus turn");
    }

    @Test
    void theFlyingCrescentIsAHeldBladeNotAPacket() {
        VfxSpec f = AirVfx.swipeFlight(3f, NORTH, 1f);
        assertAir(f);
        assertTrue(!f.hasAnchorTrail(), "no streak trail clouding the lens band");
        assertTrue(f.ribbons().stream().anyMatch(rb -> rb.ramp() == com.avatarbending.primitive.VfxRamp.AIR_LENS), "the solid lens band");
        assertEquals(2, f.ribbons().size(), "two strokes: the lens band and its white core line");
        assertTrue(f.ribbons().stream().allMatch(rb -> rb.lifetimeTicks() >= 3 && rb.lifetimeTicks() <= 5), "lives 3-5 ticks");
        for (VfxSpec.Emitter e : f.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "sustained per-tick counts stay small");
        }
        assertTrue(f.emitters().stream().noneMatch(e -> AirVfx.STREAK.equals(e.sprite())),
                "no thin streak forks cluttering the crescent");
    }

    @Test
    void theRedirectCatchesOnThePalmAndSendsItBack() {
        VfxSpec r = AirVfx.redirectRelease(new Vec3(0, 1.3, -0.5), NORTH, Vec3.ZERO);
        assertAir(r);
        assertTrue(r.emitters().stream().noneMatch(e -> AirVfx.WISP.equals(e.sprite()) || AirVfx.SWIRL.equals(e.sprite())),
                "fight feel 2.4: the counter is one crescent, no wisps or twists");
        assertTrue(r.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CRESCENT).count() == 1, "ONE crescent");
        VfxSpec c = AirVfx.redirectCatch(new Vec3(0, 1, -2), new Vec3(0, 0, -1));
        assertAir(c);
        assertTrue(c.ribbons().stream().anyMatch(rb -> rb.points().get(rb.points().size() - 1).z < rb.points().get(0).z - 2.5),
                "one band along the new heading");
    }
}
