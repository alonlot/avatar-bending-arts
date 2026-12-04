package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The Leg Forms effects as data: they build (the VfxSpec caps throw on overflow) and honour the ramp. */
class LegFormsVfxTest {
    private static final Vec3 FEET = new Vec3(10, 65, 10);
    private static final Vec3 FACING = new Vec3(0, 0, 1);

    private static List<VfxSpec> all(VfxRamp ramp) {
        double[] d = LegFormsMath.lungeDirection(0, 40);
        return List.of(
                LegFormsVfx.somersault(FEET, FACING, ramp),
                LegFormsVfx.spiral(FEET.add(0, 0.9, 0), ramp),
                LegFormsVfx.dropkick(FEET, new Vec3(d[0], d[1], d[2]), ramp),
                LegFormsVfx.launch(FEET, ramp),
                LegFormsVfx.dive(FEET, ramp),
                LegFormsVfx.fireBomb(FEET, ramp));
    }

    @Test
    void everyEffectHasSomethingToDrawAndStaysWithinTheSpecCaps() {
        for (VfxSpec s : all(VfxRamp.FIRE)) {
            assertFalse(s.emitters().isEmpty() && s.ribbons().isEmpty());
            assertTrue(s.emitters().size() <= VfxSpec.MAX_EMITTERS);
            assertTrue(s.ribbons().size() <= VfxSpec.MAX_RIBBONS);
            assertFalse(s.heatSources().isEmpty(), "a fire kick is a heat source");
            s.ribbons().forEach(r -> assertFalse(r.isAnchorTrail(), "a one-shot play cannot carry an anchor trail"));
        }
    }

    @Test
    void theRampIsHonouredByEveryPartOfEveryEffect() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            for (VfxSpec s : all(ramp)) {
                FireVfxAssert.followsRamp(s, ramp);
                s.ribbons().forEach(r -> assertEquals(ramp, r.ramp()));
            }
        }
    }

    @Test
    void theSomersaultIsAnArcThatRisesFromBehindToInFront() {
        VfxSpec s = LegFormsVfx.somersault(FEET, FACING, VfxRamp.FIRE);
        assertEquals(1, s.ribbons().size());
        List<Vec3> pts = s.ribbons().get(0).points();
        Vec3 first = pts.get(0);
        Vec3 last = pts.get(pts.size() - 1);
        assertTrue(first.z < FEET.z, "starts behind the caster");
        assertTrue(last.z > FEET.z + 1.0, "ends well in front");
        assertTrue(last.y > first.y + 1.0, "rises");
    }

    @Test
    void theFireBombRingMatchesTheBlastRadiusAndSitsOnTheGround() {
        VfxSpec s = LegFormsVfx.fireBomb(FEET, VfxRamp.FIRE);
        VfxSpec.Emitter ring = s.emitters().stream()
                .filter(e -> e.shape() == com.avatarbending.primitive.EmitterShape.RING)
                .max(java.util.Comparator.comparingDouble(VfxSpec.Emitter::radius)).orElseThrow();
        assertTrue(ring.radius() <= LegFormsMath.BOMB_RADIUS && ring.radius() >= LegFormsMath.BOMB_RADIUS - 0.5f,
                "the racing ring starts at the edge of the blast");
        assertTrue(ring.origin().y > FEET.y && ring.origin().y < FEET.y + 0.5, "hugs the ground");
        assertTrue(s.emitters().stream().anyMatch(e -> !VfxSpec.FLAME_EMBER.equals(e.sprite())), "a puff of smoke");
    }

    @Test
    void theLandingIsFlatOnTheGroundAndNeverHidesTheCasterOrSmokesLong() {
        VfxSpec s = LegFormsVfx.fireBomb(FEET, VfxRamp.FIRE);
        assertTrue(s.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.SHOCKWAVE
                && m.radius() >= LegFormsMath.BOMB_RADIUS), "a shockwave ring racing out to the edge of the blast");
        for (var m : s.meshes()) {
            assertNotEquals(com.avatarbending.primitive.MeshKind.RING, m.kind(), "no tall standing ring over the caster");
            assertNotEquals(com.avatarbending.primitive.MeshKind.SHELL, m.kind(), "no dome over the caster");
            assertTrue(m.lifetimeTicks() <= 10, "every mesh is gone within half a second");
        }
        assertTrue(s.decals().stream().anyMatch(d -> d.kind() == com.avatarbending.primitive.DecalKind.CHAR), "a char mark");
        for (var e : s.emitters()) {
            assertTrue(e.lifetimeTicks() <= 10, "nothing lingers past half a second (smoke included): " + e.lifetimeTicks());
        }
    }

    @Test
    void theDropkickStreakFollowsTheDiveAndGoesDown() {
        double[] d = LegFormsMath.lungeDirection(0, 40);
        VfxSpec s = LegFormsVfx.dropkick(FEET, new Vec3(d[0], d[1], d[2]), VfxRamp.FIRE);
        List<Vec3> pts = s.ribbons().get(0).points();
        assertTrue(pts.get(pts.size() - 1).y < pts.get(0).y, "the streak runs downward");
        assertTrue(pts.get(pts.size() - 1).z > pts.get(0).z, "and forward");
    }

    @Test
    void theKickingFootBurnsOnEveryTickFromTheStartOfTheExtensionToTheSheet() {
        Vec3 facing = new Vec3(0, 0, 1);
        for (int tick = 1; tick <= LegForms.WAVE_DELAY_TICKS + LegForms.FOOT_FLAME_TAIL_TICKS; tick++) {
            VfxSpec s = LegFormsVfx.kickFootFlame(FEET, facing, VfxRamp.FIRE, tick);
            assertEquals(1, s.meshes().size(), "a flame orb at the foot on tick " + tick);
            assertFalse(s.emitters().isEmpty(), "sparks on tick " + tick);
            Vec3 foot = s.meshes().get(0).origin();
            assertTrue(foot.z > FEET.z + 0.4 && foot.z < FEET.z + 1.2, "in front of the caster: " + foot);
            assertTrue(foot.y > FEET.y + 0.3 && foot.y < FEET.y + 0.9, "at leg height: " + foot);
            assertTrue(s.meshes().get(0).lifetimeTicks() >= 2, "overlaps the next tick: no empty ticks");
            FireVfxAssert.followsRamp(s, VfxRamp.FIRE);
        }
        Vec3 out = LegFormsVfx.kickFootFlame(FEET, facing, VfxRamp.FIRE, LegForms.WAVE_DELAY_TICKS).meshes().get(0).origin();
        assertEquals(FEET.y + 0.75, out.y, 0.05, "level and out on the beat");
    }
}
