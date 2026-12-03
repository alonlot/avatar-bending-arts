package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The looks of Flame Charge and Jet Propulsion as data (Plan 1D task 14). */
class MovementVfxTest {

    private static final Vec3 AT = new Vec3(10.5, 65.0, -3.5);
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    private static void assertBlueEverywhere(VfxSpec spec) {
        FireVfxAssert.followsRamp(spec, VfxRamp.BLUE_FIRE);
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
    void theFlightTrailIsOneThickContinuousRibbonBehindTheFeetWithNoLongLivedEmbers() {
        VfxSpec spec = JetPropulsionVfx.exhaust(AT, new Vec3(0, 0, 1), VfxRamp.FIRE);
        VfxSpec.Ribbon body = spec.ribbons().get(0);
        assertEquals(1.0f, body.width(), 1e-6, "about one block wide");
        Vec3 far = body.points().get(0), near = body.points().get(body.points().size() - 1);
        assertEquals(JetPropulsionVfx.TRAIL_LENGTH, AT.z - far.z, 1e-4, "the trail is TRAIL_LENGTH long");
        assertTrue(far.z < AT.z - 5.0, "the far end is several blocks behind the feet: " + far);
        assertTrue(near.z > AT.z, "and it starts inside the body, ahead of the soles: " + near);
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertTrue(e.lifetimeTicks() <= 6, "no loose embers left hanging after the caster has passed");
        }
        assertTrue(body.lifetimeTicks() <= 8, "the trail fades in under half a second");
    }

    @Test
    void theWallBurstFiresDownAndAwayFromTheWall() {
        VfxSpec spec = JetPropulsionVfx.wallBurst(AT, 0, 1, VfxRamp.BLUE_FIRE); // wall toward +Z
        Vec3 axis = spec.emitters().get(0).axis();
        assertTrue(axis.y < 0, "down");
        assertTrue(axis.z < 0, "and back off the wall (-Z)");
    }

    @Test
    void aWallRunStepBurstsFlameFromBothFeetWithPaleCoresAndAHeatTrail() {
        VfxSpec spec = JetPropulsionVfx.wallBurst(AT, 0, 1, VfxRamp.FIRE);
        long shells = spec.meshes().stream().filter(m -> m.radius() > 0.3f).count();
        long cores = spec.meshes().stream().filter(m -> m.radius() < 0.3f && m.intensity() > 2f).count();
        assertEquals(2, shells, "an orange shell per foot");
        assertEquals(2, cores, "a pale core per foot");
        spec.meshes().forEach(m -> {
            assertTrue(m.axis().y < 0 && m.axis().z < 0, "thrust down and back off the wall: " + m.axis());
            assertTrue(m.length() >= 1.0f && m.length() <= 1.5f, "1-1.5 blocks long: " + m.length());
        });
        assertTrue(spec.emitters().stream().anyMatch(e -> e.shape() == EmitterShape.LINE), "a heat trail");
        assertFalse(spec.heatSources().isEmpty());
    }

    @Test
    void theWallRunExitFiresJetsFromTheFeetOnTheVaultTheBrakingPulsesAndTheLanding() {
        VfxSpec vault = JetPropulsionVfx.vaultBurst(AT, 0, 1, VfxRamp.FIRE);
        assertTrue(vault.meshes().stream().filter(m -> m.kind() == MeshKind.CONE).count() >= 4, "two layered jets per foot");
        assertTrue(vault.meshes().stream().anyMatch(m -> m.kind() == MeshKind.CONE && m.length() > JetPropulsionVfx.WALL_JET_LENGTH),
                "the vault jet is stronger than the climbing jet");
        VfxSpec brake = JetPropulsionVfx.brakePulse(AT, VfxRamp.FIRE);
        assertTrue(brake.meshes().stream().allMatch(m -> m.axis().y < 0), "braking jets point down");
        VfxSpec land = JetPropulsionVfx.landingBurst(AT, VfxRamp.FIRE);
        assertFalse(land.emitters().isEmpty());
        assertTrue(land.meshes().stream().anyMatch(m -> m.kind() == MeshKind.SHOCKWAVE));
    }

    @Test
    void theWallRunFiresItsJetsOnEveryStepTick() {
        assertTrue(JetPropulsionMath.isWallBurstTick(0), "the first tick");
        int bursts = 0;
        for (int t = 0; t < JetPropulsionMath.WALL_RUN_TICKS; t++) if (JetPropulsionMath.isWallBurstTick(t)) bursts++;
        assertEquals(JetPropulsionMath.WALL_RUN_TICKS / JetPropulsionMath.WALL_BURST_PERIOD, bursts);
        assertFalse(JetPropulsionMath.isWallBurstTick(-1));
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

    @Test
    void theImpactBurstIsSmallAndItsSmokeIsLightShortAndNotVanilla() {
        VfxSpec spec = FlameChargeVfx.impact(AT, VfxRamp.FIRE);
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertNotEquals("minecraft:large_smoke", e.sprite().toString(), "no vanilla pixel smoke on the impact");
            assertTrue(e.lifetimeTicks() <= 10, "nothing of the burst lingers past half a second");
            assertTrue(e.radius() <= 0.5f, "the burst sprays from a point, it does not engulf the caster");
        }
        assertTrue(spec.emitters().stream().anyMatch(e -> e.ramp() == VfxRamp.SMOKE), "a puff of smoke is kept");
    }
}
