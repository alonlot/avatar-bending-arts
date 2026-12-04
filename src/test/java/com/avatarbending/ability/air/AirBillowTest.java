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

    private static List<VfxSpec.Emitter> beigePuffs(VfxSpec s) {
        return s.emitters().stream().filter(e -> AirVfx.CLOUD.equals(e.sprite()) && e.ramp() == VfxRamp.AIR_BEIGE).toList();
    }

    private static boolean noPixelDust(VfxSpec s) {
        return s.emitters().stream().noneMatch(e -> AirVfx.DUST.equals(e.sprite()));
    }

    @Test
    void theBombLandsInBillowsRisingTwoBodyHeights() {
        VfxSpec blast = AirAreaVfx.bombBlast(Vec3.ZERO, 6f, 1f, false);
        assertTrue(noPixelDust(blast), "no brown pixel dust");
        List<VfxSpec.Emitter> p = beigePuffs(blast);
        assertTrue(p.size() >= 2);
        assertTrue(blast.emitters().stream().anyMatch(e -> e.shape() == EmitterShape.RING && AirVfx.CLOUD.equals(e.sprite())), "the ring stays");
        for (VfxSpec.Emitter e : p) {
            assertTrue(e.lifetimeTicks() >= 12 && e.lifetimeTicks() <= 16, "life 12-16 ticks: " + e.lifetimeTicks());
        }
        // a puff coasts about speed * 7.7 in 14 ticks (friction 0.9): the upward ones reach 3-4 blocks
        double rise = p.stream().filter(e -> e.shape() == EmitterShape.CONE)
                .mapToDouble(e -> e.speed() * 7.7 * e.axis().normalize().y).max().orElse(0);
        assertTrue(rise >= 3.0 && rise <= 4.5, "rise " + rise);
        int puffCount = p.stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        assertTrue(puffCount >= 8 && puffCount <= 12, "about 10 puffs, not a wall: " + puffCount);
        assertTrue(p.stream().filter(e -> e.shape() == EmitterShape.CONE).allMatch(e -> e.origin().horizontalDistance() >= 1.0),
                "the jets start outside the caster so the bender stays visible");
    }

    @Test
    void thePushIsOneRollingWaveThenOnlyStreaks() {
        Vec3 dir = new Vec3(0, 0, 1);
        assertTrue(puffs(AirVfx.push(dir, 10f, 20f)).isEmpty(), "the sustained push holds no wall that would hide the targets");
        VfxSpec wave = AirVfx.pushWave(Vec3.ZERO, dir, 10f);
        List<VfxSpec.Emitter> p = puffs(wave);
        assertTrue(p.size() >= 3, "puffs in depth");
        for (VfxSpec.Emitter e : p) {
            assertTrue(e.axis().normalize().dot(dir) > 0.99);
            assertTrue(e.scale() >= 2f && e.scale() <= 3f);
            assertTrue(e.lifetimeTicks() <= 12, "gone by about 0.6 s: " + e.lifetimeTicks());
            assertTrue(e.speed() * 5.7 >= 5.0, "reaches the targets within ~0.4 s (8 ticks)");
            double span = 2 * e.radius();
            assertTrue(span >= 3.0 && span <= 5.0, "3-5 blocks tall: " + span);
        }
        assertTrue(AirVfx.push(dir, 10f, 20f).emitters().stream().anyMatch(e -> AirVfx.STREAK.equals(e.sprite())), "streaks go on");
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
        var vee = flight.ribbons().stream().filter(r -> r.ramp() == VfxRamp.AIR_BEIGE).toList();
        assertEquals(2, vee.size(), "a V of flat beige dust on both sides of the path");
        assertTrue(vee.get(0).points().get(vee.get(0).points().size() - 1).x * vee.get(1).points().get(vee.get(1).points().size() - 1).x < 0, "both sides");
        assertTrue(vee.stream().allMatch(r -> r.lifetimeTicks() >= 10 && r.lifetimeTicks() <= 20), "10-20 ticks");
        assertTrue(flight.emitters().stream().anyMatch(e -> e.ramp() == VfxRamp.AIR_BEIGE && e.baseCount() >= 1), "beige dust every tick");
    }

    @Test
    void theAirRampsAreCyanGreyAndTheBlastStreamIsACyanTube() {
        float[] air = com.avatarbending.primitive.air.AirRamps.AIR.sample(0.15f);
        assertEquals(0.83f, air[0], 0.01f);
        assertEquals(0.91f, air[1], 0.01f);
        assertEquals(0.91f, air[2], 0.01f);
        float[] streak = com.avatarbending.primitive.air.AirRamps.AIR_STREAK.sample(0.10f);
        assertEquals(0.88f, streak[0], 0.01f);
        assertEquals(0.94f, streak[2], 0.01f);
        float[] billow = com.avatarbending.primitive.air.AirRamps.AIR_BILLOW.sample(0.12f);
        assertEquals(0.839f, billow[0], 0.01f, "big gusts keep the cream body (#D6D4C6)");
        float[] cyan = com.avatarbending.primitive.air.AirRamps.AIR_CYAN.sample(0.12f);
        assertTrue(cyan[3] >= 0.45f && cyan[3] <= 0.6f && cyan[2] > cyan[0], "a 45-60 % cyan body");
        var m = AirLook.currentBody(AirProjectileConstruct.Shape.PACKET, 0.5f, 0.2f, new Vec3(0, 0, 1), 10f);
        assertEquals(VfxRamp.AIR_CYAN, m.ramp());
        assertEquals(10.0, m.length(), 1e-6, "continuous from where it left to where it is");
        assertEquals(0.35, m.radius(), 1e-6);
        assertEquals(0.125 / 0.35, m.arcDegrees() / 360.0, 1e-3, "0.25 wide at the hand, 0.7 at the head");
        assertEquals(-10.0, AirLook.bodyShift(AirProjectileConstruct.Shape.PACKET, new Vec3(0, 0, 1), 10f).z, 1e-6);
    }

    @Test
    void theImpactThrowsAHalfFanOfCurledStreaksBack() {
        Vec3 d = new Vec3(0, 0, 1);
        VfxSpec hit = AirVfx.impact(new Vec3(0, 1, 5), 0.5f, d);
        var fan = hit.ribbons().stream().filter(r -> r.ramp() == VfxRamp.AIR_STREAK).toList();
        assertTrue(fan.size() >= 1 && fan.size() <= 3, "1-3 strokes: " + fan.size());
        for (var r : fan) {
            assertEquals(AirVfx.FAN_LIFE, r.lifetimeTicks());
            var pts = r.points();
            Vec3 span = pts.get(pts.size() - 1).subtract(pts.get(0));
            assertTrue(span.length() >= 0.7 && span.length() <= 1.3, "length " + span.length());
            assertTrue(span.dot(d) < 0, "faces back along the heading");
            assertTrue(span.y > -0.2, "a half fan, up from the ground");
        }
    }

    @Test
    void thePushIsADenseConeFromTheJoinedPalms() {
        Vec3 d = new Vec3(0, 0, 1);
        VfxSpec push = AirVfx.push(d, 10f, 20f);
        var cone = push.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).findFirst().orElseThrow();
        assertTrue(Math.abs(cone.origin().x) < 1e-6 && cone.origin().y > 1.4 && cone.origin().y < 1.8, "at the palm midpoint, face height");
        double half = Math.toDegrees(Math.atan(cone.radius() / cone.length()));
        assertTrue(half >= 14 && half <= 18, "half angle about 16 degrees: " + half);
        assertTrue(cone.radius() * 2 >= 2.5 && cone.radius() * 2 <= 3.6, "about 3 blocks across: " + cone.radius() * 2);
        assertTrue(push.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).allMatch(m -> m.spin() > 0),
                "every spinning layer winds the same way");
    }
}
