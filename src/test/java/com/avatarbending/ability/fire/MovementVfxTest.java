package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The looks of Flame Charge and Jet Propulsion as data (Plan 1D task 14). */
class MovementVfxTest {

    private static final Vec3 AT = new Vec3(10.5, 65.0, -3.5);
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    private static void assertBlueEverywhere(VfxSpec spec) {
        spec.emitters().forEach(e -> assertEquals(VfxRamp.BLUE_FIRE, e.ramp()));
        spec.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
    }

    @Test
    void theLaunchThrowsTheExhaustBehindTheCasterNotInFront() {
        VfxSpec spec = FlameChargeVfx.launch(AT, new Vec3(0, 0, 1), VfxRamp.FIRE);
        VfxSpec.Emitter cone = spec.emitters().stream()
                .filter(e -> e.shape() == EmitterShape.CONE).findFirst().orElseThrow();
        assertTrue(cone.axis().z < 0, "the exhaust cone points back along -dash: " + cone.axis());
        assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == EmitterShape.RING),
                "a ring of fire where they pushed off");
        assertFalse(spec.heatSources().isEmpty());
    }

    @Test
    void theRecoilBlastIsFiredForwardFromTheHands() {
        VfxSpec spec = FlameChargeVfx.recoil(AT, new Vec3(0, 0, 1), VfxRamp.FIRE);
        VfxSpec.Emitter cone = spec.emitters().get(0);
        assertEquals(EmitterShape.CONE, cone.shape());
        assertTrue(cone.axis().z > 0, "the jets go forward; the caster goes back: " + cone.axis());
        assertTrue(cone.origin().z > AT.z, "from in front of the chest");
    }

    @Test
    void theTrailIsAStreakBetweenTwoPositionsAndSurvivesAZeroLengthStep() {
        VfxSpec streak = FlameChargeVfx.trail(AT, AT.add(1.5, 0, 0), VfxRamp.FIRE);
        assertEquals(1, streak.ribbons().size());
        assertTrue(streak.emitters().stream().anyMatch(e -> e.shape() == EmitterShape.LINE));
        VfxSpec still = assertDoesNotThrow(() -> FlameChargeVfx.trail(AT, AT, VfxRamp.FIRE));
        assertTrue(still.ribbons().isEmpty(), "no ribbon from a point to itself");
    }

    @Test
    void theLaunchSurvivesADegenerateDirection() {
        assertDoesNotThrow(() -> FlameChargeVfx.launch(AT, Vec3.ZERO, VfxRamp.FIRE));
        assertDoesNotThrow(() -> FlameChargeVfx.recoil(AT, Vec3.ZERO, VfxRamp.FIRE));
    }

    @Test
    void theLiftoffFiresDownFromTheFeet() {
        VfxSpec spec = JetPropulsionVfx.liftoff(AT, VfxRamp.BLUE_FIRE);
        VfxSpec.Emitter cone = spec.emitters().stream()
                .filter(e -> e.shape() == EmitterShape.CONE).findFirst().orElseThrow();
        assertEquals(DOWN, cone.axis(), "FA-6: jets below");
        assertTrue(cone.origin().y < AT.y + 1.0, "at the feet, not the head");
    }

    @Test
    void theExhaustPointsOppositeToTravelAndFallsBackToDownForNoTravel() {
        VfxSpec back = JetPropulsionVfx.exhaust(AT, new Vec3(0, 0, 0.5), VfxRamp.BLUE_FIRE);
        assertTrue(back.emitters().get(0).axis().z < 0);
        VfxSpec none = JetPropulsionVfx.exhaust(AT, Vec3.ZERO, VfxRamp.BLUE_FIRE);
        assertEquals(DOWN, none.emitters().get(0).axis());
    }

    @Test
    void theWallBurstFiresDownAndAwayFromTheWall() {
        VfxSpec spec = JetPropulsionVfx.wallBurst(AT, 0, 1, VfxRamp.BLUE_FIRE); // wall toward +Z
        Vec3 axis = spec.emitters().get(0).axis();
        assertTrue(axis.y < 0, "down");
        assertTrue(axis.z < 0, "and back off the wall (-Z)");
    }

    @Test
    void masterTierThrowsBlueFireEverywhereAndNoSpecIsAnAnchorTrail() {
        VfxSpec[] specs = {
                FlameChargeVfx.launch(AT, new Vec3(1, 0, 0), VfxRamp.BLUE_FIRE),
                FlameChargeVfx.trail(AT, AT.add(1, 0, 0), VfxRamp.BLUE_FIRE),
                FlameChargeVfx.impact(AT, VfxRamp.BLUE_FIRE),
                FlameChargeVfx.recoil(AT, new Vec3(1, 0, 0), VfxRamp.BLUE_FIRE),
                FlameChargeVfx.fizzle(AT, VfxRamp.BLUE_FIRE),
                JetPropulsionVfx.liftoff(AT, VfxRamp.BLUE_FIRE),
                JetPropulsionVfx.exhaust(AT, new Vec3(1, 0, 0), VfxRamp.BLUE_FIRE),
                JetPropulsionVfx.step(AT, VfxRamp.BLUE_FIRE),
                JetPropulsionVfx.wallBurst(AT, 1, 0, VfxRamp.BLUE_FIRE),
                JetPropulsionVfx.fizzle(AT, VfxRamp.BLUE_FIRE)};
        for (VfxSpec spec : specs) {
            assertBlueEverywhere(spec);
            assertFalse(spec.hasAnchorTrail(), "a one-shot play cannot carry an anchor trail");
            assertFalse(spec.emitters().isEmpty());
        }
    }
}
