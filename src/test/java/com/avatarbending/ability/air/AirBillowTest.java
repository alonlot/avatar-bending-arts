package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The big air gusts are filled cloud billows (soft cloud puffs in the billow ramp), not wire cages. */
class AirBillowTest {
    private static List<VfxSpec.Emitter> puffs(VfxSpec s) {
        return s.emitters().stream().filter(e -> AirVfx.CLOUD.equals(e.sprite()) && e.ramp() == VfxRamp.AIR_BILLOW).toList();
    }

    private static boolean noPixelDust(VfxSpec s) {
        return s.emitters().stream().noneMatch(e -> AirVfx.DUST.equals(e.sprite()));
    }

    @Test
    void theBombLandsInBillowsRisingTwoBodyHeights() {
        VfxSpec blast = AirAreaVfx.bombBlast(Vec3.ZERO, 6f, 1f, false);
        assertTrue(noPixelDust(blast), "no brown pixel dust");
        List<VfxSpec.Emitter> p = puffs(blast);
        assertTrue(p.size() >= 2);
        assertTrue(blast.emitters().stream().anyMatch(e -> e.shape() == EmitterShape.RING && AirVfx.CLOUD.equals(e.sprite())), "the ring stays");
        for (VfxSpec.Emitter e : p) {
            assertTrue(e.lifetimeTicks() >= 12 && e.lifetimeTicks() <= 16, "life 12-16 ticks: " + e.lifetimeTicks());
        }
        // a puff coasts about speed * 7.7 in 14 ticks (friction 0.9): the upward ones reach 3-4 blocks
        double rise = p.stream().filter(e -> e.shape() == EmitterShape.CONE).mapToDouble(e -> e.speed() * 7.7).max().orElse(0);
        assertTrue(rise >= 3.0 && rise <= 4.5, "rise " + rise);
    }

    @Test
    void thePushRollsAThickBillowWallAtItsFront() {
        Vec3 dir = new Vec3(0, 0, 1);
        VfxSpec push = AirVfx.push(dir, 10f, 20f);
        List<VfxSpec.Emitter> p = puffs(push);
        assertFalse(p.isEmpty());
        VfxSpec.Emitter wall = p.stream().filter(e -> e.radius() >= 1.4f).findFirst().orElseThrow();
        assertTrue(wall.axis().normalize().dot(dir) > 0.99 && wall.speed() > 0.1f, "advances with the push");
        assertTrue(wall.scale() >= 2f && wall.scale() <= 3f && wall.lifetimeTicks() >= 10 && wall.lifetimeTicks() <= 14);
        double span = 2 * wall.radius();   // the box the puffs spawn in is as tall as it is wide
        assertTrue(span >= 3.0 && span <= 5.0, "3-5 blocks tall at the front: " + span);
        assertTrue(wall.origin().z > 3.0, "stands out at the front of the cone, not at the hands");
        assertTrue(push.emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite())), "a few streaks stay on top");
    }

    @Test
    void theTornadoIsTallNarrowAndBuiltOfBillowBands() {
        for (float[] c : new float[][]{{1.6f, 6f, 0.5f}, {3f, 7f, 1f}, {4.8f, 18f, 1f}}) {
            VfxSpec v = AirAreaVfx.vortex(c[0], c[1], c[2]);
            assertTrue(noPixelDust(v), "puffs, not pixel dust");
            assertFalse(puffs(v).isEmpty(), "billow puffs at the base");
            long bands = v.ribbons().stream().filter(r -> r.ramp() == VfxRamp.AIR_BILLOW).count();
            assertTrue(bands >= 6 && bands <= 8, "6-8 spiral ribbons: " + bands);
            double height = v.ribbons().stream().flatMap(r -> r.points().stream()).mapToDouble(p -> p.y).max().orElse(0);
            double width = 2 * v.ribbons().stream().flatMap(r -> r.points().stream()).mapToDouble(p -> Math.abs(p.x)).max().orElse(0);
            assertTrue(height / width >= 3.0, "height " + height + " width " + width);
        }
        double h = AirAreaVfx.vortex(1.6f, 6f, 0.5f).ribbons().get(0).points().get(19).y;
        assertTrue(h >= 6.0, "about 6+ blocks tall for the tap tornado: " + h);
    }

    @Test
    void theRideColumnIsTallAndNarrowToo() {
        VfxSpec v = AirAreaVfx.rideVortex(1.2f, 2.6f, 0.6f);
        assertTrue(noPixelDust(v));
        assertFalse(puffs(v).isEmpty());
        double lo = v.ribbons().stream().flatMap(r -> r.points().stream()).mapToDouble(p -> p.y).min().orElse(0);
        double hi = v.ribbons().stream().flatMap(r -> r.points().stream()).mapToDouble(p -> p.y).max().orElse(0);
        double width = 2 * v.ribbons().stream().flatMap(r -> r.points().stream()).mapToDouble(p -> Math.abs(p.x)).max().orElse(0);
        assertTrue((hi - lo) / width >= 3.0, "height " + (hi - lo) + " width " + width);
        assertTrue(hi > 0.5, "the bands climb on past the rider's feet");
    }

    @Test
    void theKickPacketSkimsTheGroundAndRakesTanDust() {
        assertEquals(0.3, AirCast.ANKLE_HEIGHT, 1e-9);
        var params = AirBlast.kick(new Vec3(0, 0.6, 0.8), 0.5f, 1f, 1f);
        assertEquals(0.0, params.direction().y, 1e-9, "level heading: pitch is ignored");
        assertEquals(AirProjectileConstruct.Shape.SWEEP, params.shape());
        assertTrue(params.halfHeight() + 0.3 >= 0.6, "the hit box still covers a standing body's legs and hips");
        VfxSpec flight = AirVfx.flight(AirProjectileConstruct.Shape.SWEEP, 0.5f, 0.3f, new Vec3(0, 0, 1));
        assertTrue(flight.ribbons().stream().anyMatch(r -> r.isAnchorTrail() && r.ramp() == VfxRamp.AIR_DUST
                && r.anchorTrailTicks() * params.speed() >= 2.0 && r.anchorTrailTicks() * params.speed() <= 4.0), "2-3 blocks of tan trail");
        assertTrue(flight.emitters().stream().anyMatch(e -> e.ramp() == VfxRamp.AIR_DUST && e.baseCount() >= 1), "dust every tick");
    }
}
