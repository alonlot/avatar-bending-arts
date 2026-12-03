package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Flame Shield's looks as data: the held disc, the placed wall, the sphere, the flare, the cast. */
class FlameShieldVfxTest {

    private static final Vec3 SOUTH = new Vec3(0, 0, 1);

    @Test
    void theDiscIsAnAnchoredRingOnTheRealRadiusFacingItsNormal() {
        Vec3 normal = new Vec3(0.6, 0.0, 0.8);
        VfxSpec spec = FlameShieldVfx.deflect(normal, VfxRamp.FIRE);
        VfxSpec.Emitter rim = spec.emitters().get(0);
        assertEquals(EmitterShape.RING, rim.shape());
        assertEquals(Vec3.ZERO, rim.origin(), "anchor-relative: centred on the shield entity");
        assertEquals(normal, rim.axis(), "the ring lies in the disc's plane");
        assertEquals((float) FlameShieldMath.DEFLECT_RADIUS, rim.radius(), 1e-6,
                "the drawn disc is the disc that stops projectiles");
        assertFalse(spec.hasAnchorTrail());
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertTrue(e.baseCount() <= 8, "sustained bases are per client tick: keep them small");
            assertTrue(e.radius() <= (float) FlameShieldMath.DEFLECT_RADIUS + 1e-6f);
        }
        spec.heatSources().forEach(h -> assertEquals(Vec3.ZERO, h.position()));
    }

    @Test
    void theWallIsRowsOfFlameAcrossItsWidthAndStandsOnItsFoot() {
        // Facing +Z: the width runs along X.
        VfxSpec south = FlameShieldVfx.wall(0, 1, VfxRamp.FIRE);
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        int rows = 0;
        for (VfxSpec.Emitter e : south.emitters()) {
            if (e.shape() != EmitterShape.LINE) continue;
            rows++;
            // Facing +Z the width axis is (-nz, nx) = (-1, 0): the row runs from +X end to -X end.
            assertEquals(FlameShieldMath.WALL_HALF_WIDTH, Math.abs(e.origin().x), 1e-9, "from one end of the wall");
            assertEquals(2 * FlameShieldMath.WALL_HALF_WIDTH, Math.abs(e.axis().x), 1e-9,
                    "to the other end: the real width");
            assertEquals(0.0, e.origin().z, 1e-9);
            assertEquals(0.0, e.axis().z, 1e-9);
            minY = Math.min(minY, e.origin().y);
            maxY = Math.max(maxY, e.origin().y);
        }
        assertTrue(rows >= 3, "several rows so it reads as a wall, not a line");
        assertTrue(minY >= 0.0 && minY < 0.5, "starts at the foot");
        assertTrue(maxY <= FlameShieldMath.WALL_HEIGHT && maxY > FlameShieldMath.WALL_HEIGHT - 1.0, "reaches the top");
        // Facing +X: the width runs along Z.
        VfxSpec east = FlameShieldVfx.wall(1, 0, VfxRamp.FIRE);
        VfxSpec.Emitter row = east.emitters().get(0);
        assertEquals(0.0, row.axis().x, 1e-9);
        assertEquals(2 * FlameShieldMath.WALL_HALF_WIDTH, Math.abs(row.axis().z), 1e-9,
                "a wall facing +X is wide along Z");
    }

    @Test
    void theSphereIsRingsOnTheRealRadiusAndNothingGreyInside() {
        VfxSpec spec = FlameShieldVfx.sphere(VfxRamp.FIRE);
        long rings = spec.emitters().stream().filter(e -> e.shape() == EmitterShape.RING).count();
        assertTrue(rings >= 3, "at least three perpendicular rings read as a sphere from any angle");
        spec.emitters().stream().filter(e -> e.shape() == EmitterShape.RING).forEach(e -> {
            assertEquals((float) FlameShieldMath.SPHERE_RADIUS, e.radius(), 1e-6f);
            assertEquals(Vec3.ZERO, e.origin());
        });
        // The mask is the fire shell: every emitter is flame on the rim, none fills the middle and
        // none is vanilla smoke, so the caster stays readable.
        assertEquals(spec.emitters().size(), rings, "only rim rings, no volume emitter inside the shell");
        spec.emitters().forEach(e -> assertEquals(VfxSpec.FLAME_EMBER, e.sprite(), "no vanilla smoke"));
        VfxSpec cast = FlameShieldVfx.cast(Vec3.ZERO, VfxRamp.FIRE, FlameShieldMath.SPHERE_RADIUS);
        cast.emitters().forEach(e -> assertEquals(VfxSpec.FLAME_EMBER, e.sprite(), "the cast leaves no grey smoke"));
    }

    @Test
    void everyFlameHonoursTheRampSoMasterTierBurnsBlue() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            for (VfxSpec spec : new VfxSpec[] {
                    FlameShieldVfx.deflect(SOUTH, ramp), FlameShieldVfx.wall(0, 1, ramp), FlameShieldVfx.sphere(ramp),
                    FlameShieldVfx.flare(Vec3.ZERO, SOUTH, ramp), FlameShieldVfx.cast(Vec3.ZERO, ramp, 0.0),
                    FlameShieldVfx.cast(Vec3.ZERO, ramp, FlameShieldMath.SPHERE_RADIUS)}) {
                spec.emitters().stream().filter(e -> VfxSpec.FLAME_EMBER.equals(e.sprite()))
                        .forEach(e -> assertEquals(ramp, e.ramp()));
            }
        }
    }

    @Test
    void theFlareThrowsBackAlongTheFaceNormal() {
        Vec3 at = new Vec3(10.5, 64, -3.5);
        VfxSpec spec = FlameShieldVfx.flare(at, SOUTH, VfxRamp.FIRE);
        VfxSpec.Emitter jet = spec.emitters().stream().filter(e -> e.shape() == EmitterShape.CONE).findFirst().orElseThrow();
        assertEquals(at, jet.origin());
        assertEquals(SOUTH, jet.axis());
        assertTrue(jet.speed() > 0f);
    }

    @Test
    void theSphereCastClosesRoundTheCasterAndTheWallCastIsAFlashAtTheHands() {
        Vec3 c = new Vec3(1, 2, 3);
        VfxSpec sphere = FlameShieldVfx.cast(c, VfxRamp.FIRE, FlameShieldMath.SPHERE_RADIUS);
        VfxSpec.Emitter ring = sphere.emitters().stream().filter(e -> e.shape() == EmitterShape.RING).findFirst().orElseThrow();
        assertEquals(c, ring.origin());
        assertEquals((float) FlameShieldMath.SPHERE_RADIUS, ring.radius(), 1e-6f);
        VfxSpec wall = FlameShieldVfx.cast(c, VfxRamp.FIRE, 0.0);
        assertTrue(wall.emitters().stream().noneMatch(e -> e.shape() == EmitterShape.RING));
        assertFalse(wall.emitters().isEmpty());
    }

    @Test
    void theWallGrowsFromTheFloorAndIsOneContinuousSheet() {
        VfxSpec young = FlameShieldVfx.wall(0, 1, VfxRamp.FIRE, 0);
        VfxSpec grown = FlameShieldVfx.wall(0, 1, VfxRamp.FIRE, FlameShieldVfx.WALL_GROW_TICKS);
        assertEquals(grown.meshes().size(), young.meshes().size());
        assertTrue(young.meshes().get(1).length() < 0.4f * grown.meshes().get(1).length(), "starts low");
        assertEquals((float) FlameShieldMath.WALL_HEIGHT, grown.meshes().get(1).length(), 1e-5, "ends at the hit height");
        assertTrue(FlameShieldVfx.wallGrowth(10) > FlameShieldVfx.wallGrowth(0));
        assertEquals(1.0, FlameShieldVfx.wallGrowth(500), 1e-12);
        // a continuous base band under the curtain, and overlapping tongue cards (spin opts in)
        assertTrue(grown.meshes().get(0).length() < grown.meshes().get(1).length(), "a low base band");
        grown.meshes().forEach(m -> assertTrue(m.spin() > 0f));
        assertEquals(grown, FlameShieldVfx.wall(0, 1, VfxRamp.FIRE));
    }
}
