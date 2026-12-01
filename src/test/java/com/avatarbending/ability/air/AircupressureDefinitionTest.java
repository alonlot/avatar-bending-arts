package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 18: Aircupressure (spec ability 10) - the family, the burst, the pressure points, cues and looks. */
class AircupressureDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void aircupressureIsABurstAndTheCanonCatch() {
        AirFamilyAssert.assertFamily(Aircupressure.ID, Aircupressure.CATCH, null);
        assertEquals(MasteryTier.ADEPT, AirTuning.of(Aircupressure.ID).tier());
        assertTrue(AirTuning.of(Aircupressure.ID).charged(), "a full hold fires a longer burst");
        assertFalse(AirTuning.of(Aircupressure.CATCH).charged(), "the catch is a tap");
        assertFalse(AirTuning.offensive(Aircupressure.CATCH), "catching air hurts no one");
    }

    @Test
    void aTapFiresThreeAndAFullHoldFive() {
        assertEquals(3, Aircupressure.burstCount(0f));
        assertEquals(4, Aircupressure.burstCount(0.5f));
        assertEquals(5, Aircupressure.burstCount(1f));
        assertEquals(3, Aircupressure.burstCount(Float.NaN), "a broken charge is a tap");
        int lastFlick = Aircupressure.BURST_GAP * (Aircupressure.burstCount(1f) - 1);
        assertTrue(lastFlick + 4 <= AirStrikes.MAX_DELAY_TICKS, "every flick fits the strike queue's delay");
    }

    @Test
    void aBulletIsThinFastAndSmall() {
        AirProjectileConstruct.Params b = Aircupressure.bullet(NORTH, 20f, 1.5f, 0f);
        assertEquals(AirProjectileConstruct.Shape.BULLET, b.shape());
        assertTrue(b.halfWidth() <= 0.1f && b.halfHeight() <= 0.1f, "a thin bullet");
        assertTrue(b.speed() >= 2.0, "fast");
        assertTrue(b.damage() > 0f && b.damage() <= 2f, "a small hit: never lethal beyond it");
        assertTrue(b.offBalanceTicks() > 0, "every bullet staggers");
        assertFalse(b.pierce() || b.cuts() || b.shears() || b.deflects(), "a bullet only strikes");
        assertEquals(0, b.editBudget(), "it changes nothing in the world");
    }

    @Test
    void pressurePointsAddUpWithinTheWindowAndLockBriefly() {
        assertEquals(1, Aircupressure.pointsAfter(0, 0L, 100L), "the first point");
        assertEquals(2, Aircupressure.pointsAfter(1, 100L, 102L), "a second within the window");
        assertEquals(3, Aircupressure.pointsAfter(2, 102L, 104L));
        assertEquals(1, Aircupressure.pointsAfter(2, 100L, 100L + Aircupressure.POINT_WINDOW + 1), "a stale run starts over");
        assertEquals(1, Aircupressure.pointsAfter(5, 500L, 100L), "a clock going backwards starts over");
        assertEquals(Aircupressure.PARALYSE_AT, Aircupressure.burstCount(0f), "a full tap burst on one target locks it");
        assertTrue(Aircupressure.PARALYSIS_TICKS <= 40, "the lock is brief, never a stun-lock");
    }

    @Test
    void thePalmCatchesBulletsNotBallsOrBlades() {
        assertTrue(Aircupressure.catchable(AirProjectileConstruct.Shape.BULLET));
        assertTrue(Aircupressure.catchable(AirProjectileConstruct.Shape.PACKET));
        for (AirProjectileConstruct.Shape s : new AirProjectileConstruct.Shape[] {AirProjectileConstruct.Shape.BALL,
                AirProjectileConstruct.Shape.CRESCENT, AirProjectileConstruct.Shape.BLADE, AirProjectileConstruct.Shape.WAKE}) {
            assertFalse(Aircupressure.catchable(s), s.name());
        }
        assertTrue(Aircupressure.CATCH_REFUND > AirTuning.of(Aircupressure.CATCH).chi(), "a caught bullet pays for the catch");
    }

    @Test
    void everyBeatHasItsOwnCue() {
        assertEquals("aircupressure_release", AirLinks.cueFor(Aircupressure.ID, Aircupressure.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("aircupressure_impact", AirLinks.cueFor(Aircupressure.ID, Aircupressure.ID, AirLinks.Phase.IMPACT).name());
        assertEquals("aircupressure_impact", AirLinks.cueFor(Aircupressure.CATCH, Aircupressure.ID, AirLinks.Phase.IMPACT).name(),
                "a caught bullet");
    }

    // ------------------------------------------------------------------ looks

    private static void assertAir(VfxSpec spec) {
        assertTrue(spec.heatSources().isEmpty(), "no heat");
        assertTrue(spec.emitters().stream().noneMatch(e -> VfxSpec.FLAME_EMBER.equals(e.sprite())), "air is never fire");
    }

    @Test
    void theFlickIsATightTwirlAndANeedleNoDust() {
        VfxSpec r = AirVfx.acuRelease(new Vec3(0.3, 1.3, -0.5), NORTH, 1f);
        assertAir(r);
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.SWIRL.equals(e.sprite()) && e.radius() <= 0.3f), "the fingers' tight twirl");
        assertTrue(r.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.halfAngleDegrees() <= 5f
                && e.axis().normalize().z < -0.9), "the flick: a needle along the look");
        assertTrue(r.emitters().stream().noneMatch(e -> AirVfx.DUST.equals(e.sprite())), "the bender stands almost still");
    }

    @Test
    void theBulletIsAThinStreakAndItsImpactASmallBurst() {
        VfxSpec f = AirVfx.acuFlight(NORTH, 0.5f);
        assertAir(f);
        assertTrue(f.hasAnchorTrail(), "the tight streak it draws");
        assertTrue(f.ribbons().stream().allMatch(rb -> rb.width() <= 0.2f), "thin");
        for (VfxSpec.Emitter e : f.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "sustained per-tick counts stay small");
        }
        VfxSpec generic = AirVfx.flight(AirProjectileConstruct.Shape.BULLET, 0.5f, 0.08f, NORTH);
        assertTrue(f.ribbons().get(0).width() < generic.ribbons().get(0).width(), "thinner than the generic packet");
        VfxSpec i = AirVfx.acuImpact(new Vec3(0, 1, -5), NORTH);
        assertAir(i);
        assertTrue(i.emitters().stream().anyMatch(e -> AirVfx.CRIT.equals(e.sprite())), "the struck point");
        int impact = i.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        int generic2 = AirVfx.impact(new Vec3(0, 1, -5), 0f).emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        assertTrue(impact < generic2, "a SMALL burst: " + impact + " vs " + generic2);
    }

    @Test
    void theCatchDrawsAirIntoThePalm() {
        VfxSpec palm = AirVfx.acuPalm(new Vec3(0, 1.3, -0.5), NORTH);
        assertAir(palm);
        assertTrue(palm.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0), "drawn into the palm");
        VfxSpec c = AirVfx.acuCatch(new Vec3(0, 1.3, -3), new Vec3(0, 0, 1));
        assertAir(c);
        assertTrue(c.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.axis().normalize().z > 0.9),
                "the caught air runs to the palm");
    }
}
