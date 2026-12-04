package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.earth.EarthLookMath;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Fight feel 2.4 (air): the numbers the clean-strokes, dust and speed pass pins. */
class AirFightFeelTest {
    private static final Vec3 N = new Vec3(0, 0, -1);

    @Test
    void airBladesRepeatEveryFiveTicksAtTheSameChiCost() {
        assertEquals(5, AirTuning.of(AirBlades.ID).cooldown());
        assertEquals(5, AirTuning.of(AirBlades.STAFF).cooldown());
        assertEquals(9f, AirTuning.of(AirBlades.ID).chi(), 1e-6, "chi per crescent is unchanged");
        assertEquals(10f, AirTuning.of(AirBlades.STAFF).chi(), 1e-6);
    }

    @Test
    void crescentsFlyThreeToFiveTicks() {
        for (boolean staff : new boolean[] {false, true}) {
            var p = AirBlades.blade(N, 0f, staff, 1f, 1f);
            int t = AirBlades.flightTicks(p.range(), p.speed());
            assertTrue(t >= 3 && t <= 5, "blade flight " + t + " (staff " + staff + ")");
        }
        var swipe = AirSwipe.crescent(N, 0f, 1.5f, 1f, 1f);
        int t = AirBlades.flightTicks(swipe.range(), swipe.speed());
        assertTrue(t >= 3 && t <= 5, "swipe flight " + t);
    }

    @Test
    void theSwipeIsDrawnAsAFanThatSpansItsHitWidth() {
        for (float charge : new float[] {0f, 0.5f, 1f}) {
            float half = AirSwipe.halfWidth(charge, 1f);
            var params = AirSwipe.crescent(N, charge, half, 1f, 1f);
            double hit = 2.0 * (params.halfWidth() + params.hitRadius());
            var fan = AirLook.swipeFan(N, half, charge);
            assertTrue(fan.size() >= 2 && fan.size() <= 3, "2-3 strokes, got " + fan.size());
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (var s : fan) {
                lo = Math.min(lo, s.centre() - s.span() / 2);
                hi = Math.max(hi, s.centre() + s.span() / 2);
                assertTrue(s.mesh().lifetimeTicks() >= 3 && s.mesh().lifetimeTicks() <= 5, "stroke life " + s.mesh().lifetimeTicks());
                assertTrue(s.mesh().length() <= 0.35f, "each stroke thin: " + s.mesh().length());
            }
            assertEquals(hit, hi - lo, hit * 0.10, "drawn fan span " + (hi - lo) + " vs hit width " + hit);
            // the strokes touch: no gap across the hit width
            for (int i = 1; i < fan.size(); i++) {
                var a = fan.get(i - 1);
                var b = fan.get(i);
                assertTrue(b.centre() - b.span() / 2 <= a.centre() + a.span() / 2 + 1e-6, "no gap between strokes");
            }
        }
    }

    @Test
    void everyHandCrescentIsAboutAMetreLongAndLivesFourTicks() {
        List<VfxSpec.Mesh> meshes = new ArrayList<>();
        meshes.add(AirLook.bladeBody(N, false));
        for (float p : new float[] {0f, 0.5f, 1f}) {
            meshes.addAll(AirVfx.bladeRelease(Vec3.ZERO, N, 0.35f, p, false).meshes());
            meshes.addAll(AirVfx.redirectRelease(Vec3.ZERO, N, Vec3.ZERO).meshes());
        }
        for (VfxSpec.Mesh m : meshes) {
            if (m.kind() != MeshKind.CRESCENT) continue;
            double chord = AirLook.chordOf(m);
            assertTrue(chord >= 0.9 - 1e-3 && chord <= 1.3 + 1e-3, "crescent chord " + chord);
            assertTrue(m.lifetimeTicks() >= 3 && m.lifetimeTicks() <= 5, "crescent life " + m.lifetimeTicks());
        }
    }

    @Test
    void aBladeIsOneCrescentAndOneEdgeStroke() {
        VfxSpec fly = AirVfx.bladeFlight(0.35f, N, 1f);
        assertEquals(1, fly.ribbons().size());
        assertTrue(fly.emitters().isEmpty() && fly.meshes().isEmpty() && !fly.hasAnchorTrail());
        VfxSpec rel = AirVfx.bladeRelease(Vec3.ZERO, N, 0.35f, 1f, false);
        assertEquals(1, rel.ribbons().size(), "one slash");
        assertEquals(1, rel.meshes().stream().filter(m -> m.kind() == MeshKind.CRESCENT).count(), "one crescent");
        assertTrue(rel.ribbons().get(0).lifetimeTicks() <= 5);
    }

    @Test
    void theCocoonIsThreeStrokes() {
        VfxSpec wrap = AirVfx.cocoonWrap(1.5f);
        assertEquals(3, wrap.meshes().size() + wrap.ribbons().size() + wrap.emitters().size());
    }

    @Test
    void theBlastIsOneTubeVisibleAboutSeventeenTicks() {
        assertEquals(17, AirVfx.STREAM_LIFE);
        assertEquals(16f, AirLook.PACKET_TUBE_MAX, 1e-6, "the tube is drawn up to 16 blocks");
        VfxSpec flight = AirVfx.flight(AirProjectileConstruct.Shape.PACKET, 1f, 0.3f, N);
        assertEquals(2, flight.ribbons().size(), "band and edge line");
        assertTrue(flight.emitters().isEmpty(), "nothing curled round the tube");
        for (var r : flight.ribbons()) assertTrue(r.lifetimeTicks() >= 15 && r.lifetimeTicks() <= 17);
    }

    private static List<VfxSpec> bombSpecs() {
        List<VfxSpec> out = new ArrayList<>();
        for (boolean sphere : new boolean[] {false, true}) for (float p : new float[] {0f, 1f}) {
            out.add(AirAreaVfx.bombBlast(Vec3.ZERO, 6f, p, sphere));
        }
        out.add(AirAreaVfx.bombArm(new Vec3(0, 1.2, 0), 1f));
        out.add(AirAreaVfx.bombArmed(1f));
        out.add(AirAreaVfx.explosionGather(1f));
        return out;
    }

    @Test
    void noAirBombVariantHasGreySmoke() {
        for (VfxSpec spec : bombSpecs()) {
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertNotEquals(VfxRamp.AIR_BILLOW, e.ramp(), "no grey-shaded billow ramp");
                assertNotEquals(VfxRamp.AIR_GREY, e.ramp());
                assertNotEquals(AirVfx.POOF, e.sprite(), "no vanilla poof smoke");
            }
            for (VfxSpec.Ribbon r : spec.ribbons()) assertNotEquals(VfxRamp.AIR_GREY, r.ramp());
        }
        VfxSpec blast = AirAreaVfx.bombBlast(Vec3.ZERO, 6f, 1f, false);
        long puffs = blast.emitters().stream().filter(e -> AirVfx.CLOUD.equals(e.sprite())).count();
        assertTrue(puffs >= 6, "the plumes are there");
        assertTrue(blast.emitters().stream().filter(e -> AirVfx.CLOUD.equals(e.sprite()))
                .allMatch(e -> e.ramp() == VfxRamp.AIR_BEIGE && e.lifetimeTicks() >= 10 && e.lifetimeTicks() <= 55), "beige puffs of 10-55 ticks");
    }

    @Test
    void theBeigeRampIsFlatTwoToneAndNeverGrey() {
        var stops = VfxRamp.AIR_BEIGE.ramp().stops();
        float[] light = VfxRamp.AIR_BEIGE.ramp().sample(0.3f), dark = VfxRamp.AIR_BEIGE.ramp().sample(0.7f);
        assertTrue(light[0] > dark[0] + 0.1f, "two tones with a hard step");
        for (float[] c : List.of(light, dark)) {
            assertTrue(c[0] > c[2] + 0.05f && c[0] >= c[1], "warm beige, red above blue: " + c[0] + "," + c[2]);
        }
        assertEquals(40, VfxRamp.AIR_BEIGE.wireId());
        assertTrue(stops.size() >= 4);
    }

    @Test
    void aGroundGustThrowsAVOfBeigeOnBothSidesFor10To20Ticks() {
        VfxSpec v = AirVfx.groundV(VfxSpec.builder(), Vec3.ZERO, N, AirVfx.GUST_V_LENGTH).build();
        assertEquals(2, v.ribbons().size());
        for (var r : v.ribbons()) assertTrue(r.width() >= 0.8f, "a wide band on the floor");
        assertTrue(v.emitters().size() >= 6 && v.emitters().stream().allMatch(e -> e.scale() >= 1.2f), "big puffs (was 0.9)");
        double x0 = v.ribbons().get(0).points().get(5).x, x1 = v.ribbons().get(1).points().get(5).x;
        assertTrue(x0 * x1 < 0, "both sides of the path");
        for (var r : v.ribbons()) {
            assertEquals(VfxRamp.AIR_BEIGE, r.ramp());
            assertTrue(r.lifetimeTicks() >= 10 && r.lifetimeTicks() <= 20);
            assertTrue(r.points().get(5).z > r.points().get(0).z, "opening back along the path (heading -z)");
        }
    }

    @Test
    void aRockCutByACrescentSplitsIntoTwoToFourSlabsFlyingApart() {
        assertEquals(2, EarthLookMath.splitSlabs(0.5f));
        assertEquals(3, EarthLookMath.splitSlabs(0.8f));
        assertEquals(4, EarthLookMath.splitSlabs(1.0f));
        double[][] v = EarthLookMath.splitVelocities(0, -1, 4);
        assertEquals(4, v.length);
        boolean left = false, right = false;
        for (int i = 0; i < v.length; i++) {
            assertTrue(v[i][1] > 0, "thrown up");
            if (v[i][0] > 0) right = true;
            if (v[i][0] < 0) left = true;
            for (int j = i + 1; j < v.length; j++) assertNotEquals(v[i][0], v[j][0], 1e-9, "no two slabs share a path");
        }
        assertTrue(left && right, "the pieces fly apart to both sides");
        VfxSpec split = AirVfx.rockSplit(Vec3.ZERO, N);
        int puff = split.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        assertTrue(puff <= 4, "a small puff, not a cloud: " + puff);
        assertTrue(split.emitters().stream().allMatch(e -> e.ramp() == VfxRamp.AIR_BEIGE));
    }

    @Test
    void cutSlabsAreFlatSlicesNotCubes() {
        for (float scale : new float[]{0.3f, 0.5f, 0.8f, 1.0f, 1.6f}) {
            int n = EarthLookMath.splitSlabs(scale);
            assertTrue(n >= 2 && n <= 4, "2-4 slabs: " + n);
            for (int i = 0; i < n; i++) {
                float t = EarthLookMath.slabThickness(i);
                assertTrue(t >= 0.25f && t <= 0.30f, "slab thickness " + t);
                assertTrue(t < EarthLookMath.SLAB_FACE / 2.5f, "much thinner than its face");
            }
        }
        assertEquals(0.85f, EarthLookMath.SLAB_FACE, 1e-6);
    }
}
