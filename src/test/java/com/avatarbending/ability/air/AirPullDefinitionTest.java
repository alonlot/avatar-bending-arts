package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.air.bending.AirLinks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 13: Air Pull (spec ability 5) - the family, the pull's numbers, its cues and its looks. */
class AirPullDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void airPullIsAPullAnAugmentAndAGather() {
        AirFamilyAssert.assertFamily(AirPull.ID, AirPull.AUGMENT, AirPull.GATHER);
        assertFalse(AirTuning.of(AirPull.AUGMENT).charged(), "the augment is a tap: it never reads the charge");
        assertTrue(AirTuning.of(AirPull.ID).charged() && AirTuning.of(AirPull.GATHER).charged());
    }

    @Test
    void thePullIsSizedToTheDistance() {
        assertEquals(0.8, AirPull.pullSpeed(10, 0f), 1e-9, "a far target: the full yank");
        assertEquals(1.4, AirPull.pullSpeed(20, 1f), 1e-9, "a hold pulls harder");
        assertTrue(AirPull.pullSpeed(1, 1f) < 0.5, "a near target is drawn in, not flung past");
        assertTrue(AirPull.pullSpeed(2, 0f) < AirPull.pullSpeed(5, 0f));
        assertEquals(0.8, AirPull.pullSpeed(10, Float.NaN), 1e-9, "a broken charge is a tap");
        assertTrue(AirPull.pullSpeed(-1, 0f) > 0, "never pushes away");
    }

    @Test
    void theGatherDrawsEverythingInWithoutFlingingIt() {
        assertTrue(AirPull.gatherSpeed(4, 0f) > 0.3, "a thing four blocks out comes in");
        assertTrue(AirPull.gatherSpeed(1, 0f) < 0.2, "a thing at the feet only stirs");
        assertEquals(0.7, AirPull.gatherSpeed(40, 0f), 1e-9, "capped");
        assertEquals(1.0, AirPull.gatherSpeed(40, 1f), 1e-9, "a hold draws harder");
    }

    @Test
    void theAugmentAddsMomentumUpToACap() {
        Vec3 v = AirPull.augmented(new Vec3(0, 0, 1));
        assertEquals(AirPull.AUGMENT_FACTOR, v.z, 1e-9);
        assertEquals(0.0, v.x, 1e-9, "same heading");
        Vec3 fast = AirPull.augmented(new Vec3(3, 0, 0));
        assertEquals(AirPull.MAX_AUGMENT_SPEED, fast.length(), 1e-9, "recasting is not a railgun");
    }

    @Test
    void everyBeatHasItsOwnCue() {
        assertEquals("air_windup_gather", AirLinks.cueFor(AirPull.ID, AirPull.ID, AirLinks.Phase.WINDUP).name());
        assertEquals("air_pull_release", AirLinks.cueFor(AirPull.ID, AirPull.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_impact_gust", AirLinks.cueFor(AirPull.ID, AirPull.ID, AirLinks.Phase.IMPACT).name());
        assertEquals("air_pull_release", AirLinks.cueFor(AirPull.AUGMENT, AirPull.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_pull_gather_release", AirLinks.cueFor(AirPull.GATHER, AirPull.ID, AirLinks.Phase.RELEASE).name());
    }

    // ------------------------------------------------------------------ looks

    private static void assertAir(VfxSpec spec) {
        assertTrue(spec.heatSources().isEmpty(), "no heat");
        assertTrue(spec.emitters().stream().noneMatch(e -> VfxSpec.FLAME_EMBER.equals(e.sprite())), "air is never fire");
    }

    @Test
    void thePullIsVisibleSuctionTowardThePalm() {
        Vec3 palm = new Vec3(0, 1.3, -0.5);
        VfxSpec r = AirVfx.pullRelease(palm, NORTH, 10f, Vec3.ZERO, 0.5f);
        assertAir(r);
        long inward = r.emitters().stream().filter(e -> AirVfx.STREAK.equals(e.sprite())
                && e.shape() == com.avatarbending.primitive.EmitterShape.LINE
                && e.origin().z < palm.z - 5 && e.axis().z > 5 && e.speed() > 0).count();
        assertTrue(inward >= 3, "streak lines run from far out along the look back in to the palm: " + inward);
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0), "wisps drawn into the palm");
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.DUST.equals(e.sprite())), "grit as the bender spins away");
        VfxSpec drag = AirVfx.pullDrag(new Vec3(0, 1, -8), new Vec3(0, 0, 8));
        assertAir(drag);
        assertTrue(drag.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.axis().normalize().z > 0.9),
                "the caught thing's streaks run toward the bender");
    }

    @Test
    void theGatherIsARingOfInwardStreaks() {
        VfxSpec g = AirVfx.gatherRelease(new Vec3(0, 1, 0), Vec3.ZERO, 8f, 0f);
        assertAir(g);
        assertTrue(g.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite())
                        && e.shape() == com.avatarbending.primitive.EmitterShape.RING && e.radius() >= 7.9f && e.speed() < 0),
                "streaks from the gather's whole radius running inward");
        assertTrue(g.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0), "wisps sucked in");
    }

    @Test
    void theAugmentLeavesAFreshTail() {
        VfxSpec t = AirVfx.augmentTail(new Vec3(0, 2, 5), new Vec3(0, 0, 1.6));
        assertAir(t);
        assertTrue(t.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.axis().normalize().z > 0.9));
        assertAir(AirVfx.augmentRelease(new Vec3(0, 1.5, 0), NORTH));
    }
}
