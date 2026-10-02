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
                s.emitters().forEach(e -> assertEquals(ramp, e.ramp()));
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
        assertTrue(s.emitters().stream().anyMatch(e -> !VfxSpec.FLAME_EMBER.equals(e.sprite())),
                "heavy smoke from the vanilla particle");
    }

    @Test
    void theDropkickStreakFollowsTheDiveAndGoesDown() {
        double[] d = LegFormsMath.lungeDirection(0, 40);
        VfxSpec s = LegFormsVfx.dropkick(FEET, new Vec3(d[0], d[1], d[2]), VfxRamp.FIRE);
        List<Vec3> pts = s.ribbons().get(0).points();
        assertTrue(pts.get(pts.size() - 1).y < pts.get(0).y, "the streak runs downward");
        assertTrue(pts.get(pts.size() - 1).z > pts.get(0).z, "and forward");
    }
}
