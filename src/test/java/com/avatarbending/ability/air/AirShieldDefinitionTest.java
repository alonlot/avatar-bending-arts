package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 11: Air Shield (spec ability 3) - the family, its numbers, its cues and its looks. */
class AirShieldDefinitionTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);

    @Test
    void airShieldIsAShieldAStanceAndACocoon() {
        AirFamilyAssert.assertFamily(AirShield.ID, AirShield.STANCE, AirShield.COCOON);
        assertEquals(MasteryTier.MASTER, AirTuning.of(AirShield.COCOON).tier(), "spec: shift (master) - the air cocoon");
        assertEquals(MasteryTier.NOVICE, AirTuning.of(AirShield.STANCE).tier());
    }

    @Test
    void aHeldShieldLastsLongerThanATappedOne() {
        assertEquals(AirShield.SHIELD_BASE_TICKS, AirShield.shieldTicks(0f));
        assertEquals(AirShield.SHIELD_BASE_TICKS + AirShield.SHIELD_HELD_TICKS, AirShield.shieldTicks(1f));
        assertEquals(AirShield.SHIELD_BASE_TICKS, AirShield.shieldTicks(Float.NaN), "a broken charge is a tap");
        assertEquals(60, AirShield.STANCE_TICKS, "R4B-STANCE: a 3 s window");
        assertEquals(30, AirShield.COCOON_TICKS, "R4B-COCOON: 1.5 s of negation");
    }

    @Test
    void theStanceReturnsAPacketOfAirNotACut() {
        AirProjectileConstruct.Params p = AirShield.returnBlast(NORTH, 1f);
        assertEquals(AirProjectileConstruct.Shape.PACKET, p.shape());
        assertTrue(p.damage() > 0f && p.knockback() > 0f, "the blast is returned");
        assertFalse(p.cuts() || p.shears() || p.pierce());
        assertEquals(p.damage() * 1.5f, AirShield.returnBlast(NORTH, 1.5f).damage(), 1e-5f, "the staff focus scales it");
    }

    @Test
    void everyBeatHasItsOwnCue() {
        assertEquals("air_shield_raise", AirLinks.cueFor(AirShield.ID, AirShield.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_shield_deflect", AirLinks.cueFor(AirShield.ID, AirShield.ID, AirLinks.Phase.IMPACT).name());
        assertEquals("air_channel_loop", AirLinks.cueFor(AirShield.ID, AirShield.ID, AirLinks.Phase.LOOP).name());
        assertEquals("air_shield_stance_release", AirLinks.cueFor(AirShield.STANCE, AirShield.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_shield_deflect", AirLinks.cueFor(AirShield.STANCE, AirShield.ID, AirLinks.Phase.IMPACT).name(),
                "the returned blast");
        assertEquals("air_shield_cocoon_release", AirLinks.cueFor(AirShield.COCOON, AirShield.ID, AirLinks.Phase.RELEASE).name());
        assertEquals("air_shield_deflect", AirLinks.cueFor(AirShield.COCOON, AirShield.ID, AirLinks.Phase.IMPACT).name());
    }

    // ------------------------------------------------------------------ looks

    private static List<Double> swirlHeights(VfxSpec spec) {
        List<Double> ys = new ArrayList<>();
        for (VfxSpec.Emitter e : spec.emitters()) if (AirVfx.SWIRL.equals(e.sprite())) ys.add(e.origin().y);
        return ys;
    }

    private static List<Float> swirlRadii(VfxSpec spec) {
        List<Float> rs = new ArrayList<>();
        for (VfxSpec.Emitter e : spec.emitters()) if (AirVfx.SWIRL.equals(e.sprite())) rs.add(e.radius());
        return rs;
    }

    private static void assertSustainedAndAir(VfxSpec spec) {
        assertFalse(spec.emitters().isEmpty());
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "sustained per-tick counts stay small: " + e.baseCount());
            assertFalse(VfxSpec.FLAME_EMBER.equals(e.sprite()), "air is never fire");
        }
        assertTrue(spec.heatSources().isEmpty(), "no heat");
    }

    @Test
    void theShieldIsADomeOfWindNotAColumn() {
        VfxSpec dome = AirVfx.shieldDome(2.5f, NORTH, 1f);
        assertSustainedAndAir(dome);
        List<Double> ys = swirlHeights(dome);
        List<Float> rs = swirlRadii(dome);
        assertTrue(ys.size() >= 4, "stacked swirl rings: " + ys);
        for (int i = 1; i < ys.size(); i++) {
            assertTrue(ys.get(i) > ys.get(i - 1), "rings stack upward");
            assertTrue(rs.get(i) < rs.get(i - 1), "each ring narrower than the one below: a dome");
        }
        assertTrue(ys.get(ys.size() - 1) > 2.0, "the dome covers the head");
        assertEquals(2.5f, rs.get(0), 0.05f, "the dome's foot is the shield's radius");
        // the parry in front: a disc of streaks across the look
        assertTrue(dome.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite())
                        && e.origin().z < -1.0 && Math.abs(e.axis().normalize().z) > 0.9),
                "a disc of wind streaks spins in front of the bender, across the look");
        assertTrue(dome.emitters().stream().anyMatch(e -> AirVfx.DUST.equals(e.sprite())), "grit dragged round the feet");
    }

    @Test
    void theCocoonIsAFullSphereThatFlingsOpen() {
        VfxSpec wrap = AirVfx.cocoonWrap(AirShield.COCOON_RADIUS);
        assertSustainedAndAir(wrap);
        List<Double> ys = swirlHeights(wrap);
        double centre = 0.9;
        assertTrue(ys.stream().anyMatch(y -> y < centre - 0.5) && ys.stream().anyMatch(y -> y > centre + 0.5),
                "rings below and above the waist: a sphere, not a ring " + ys);
        assertTrue(wrap.emitters().stream().anyMatch(e -> AirVfx.WISP.equals(e.sprite()) && e.speed() < 0),
                "wisps drawn inward as it tightens");

        VfxSpec fling = AirVfx.cocoonFling(new Vec3(0, 1, 0), 3f);
        assertTrue(fling.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.speed() > 0.4f
                        && e.baseCount() >= 20),
                "the wrapped wind blasts outward");
        assertTrue(fling.emitters().stream().noneMatch(e -> VfxSpec.FLAME_EMBER.equals(e.sprite())));
    }

    @Test
    void theStanceIsACoiledGuardAndADoublePalm() {
        assertSustainedAndAir(AirVfx.stanceGuard());
        VfxSpec palm = AirVfx.stanceRelease(new Vec3(0, 1.3, -0.5), NORTH, Vec3.ZERO, 1f);
        assertTrue(palm.emitters().stream().anyMatch(e -> AirVfx.DUST.equals(e.sprite())), "grit stamped from the rooted feet");
        assertTrue(palm.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite())));
    }

    @Test
    void theRaiseSweepsAcrossTheBodyAndADeflectionFlingsOutward() {
        VfxSpec raise = AirVfx.shieldRaise(new Vec3(0, 1.3, -0.5), NORTH, Vec3.ZERO, 0.5f);
        assertTrue(raise.emitters().stream().anyMatch(e -> e.shape() == com.avatarbending.primitive.EmitterShape.CONE
                        && Math.abs(e.axis().x) > Math.abs(e.axis().z)),
                "the forearm's breath crosses the centreline, not straight ahead");
        assertTrue(swirlHeights(raise).size() >= 2);
        VfxSpec hit = AirVfx.shieldDeflect(new Vec3(0, 1, 2), new Vec3(0, 0, 1), 1f);
        assertTrue(hit.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite()) && e.axis().z > 0.9),
                "the turned attack's streaks fly outward");
    }
}
