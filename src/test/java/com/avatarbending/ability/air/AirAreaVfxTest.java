package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import com.avatarbending.primitive.MeshKind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirAreaVfxTest {
    @Test
    void theWakeBodyCurtainsStandFootToHeadAroundTheAnchor() {
        // Review finding 12. Red if wakeBody's WALL meshes lose their `foot = -h / 2` lowering (the body floats a half-height high).
        float h = 2f;
        VfxSpec spec = AirAreaVfx.wakeBody(new Vec3(0, 0, 1), 0.5f, h, 0.5f);
        assertTrue(spec.meshes().size() >= 3, "a body of layered curtains");
        for (VfxSpec.Mesh m : spec.meshes()) {
            assertEquals(-h / 2f, m.origin().y, 1e-4, "each curtain starts at the foot");
            assertTrue(m.length() <= h + 1e-4 && m.length() > 0.8f * h, "and rises about one body height");
        }
    }

    @Test
    void theReturningCycloneIsFiveCountableBandsInsideTheSpecRadiusNotAFrameFillingShell() {
        float r = DirectedFunnel.RETURN_RADIUS;
        assertTrue(r >= 3f && r <= 4f, "spec: a cyclone of 3-4 blocks radius");
        VfxSpec spec = AirAreaVfx.cyclone(r, 3.2f, 0.6f);
        long bands = spec.meshes().stream().filter(m -> m.kind() == MeshKind.RING && m.origin().y > 0.2).count();
        assertEquals(5, bands, "five bands up the funnel");
        assertTrue(spec.meshes().stream().noneMatch(m -> m.kind() == MeshKind.SHELL), "no see-through shell filling the frame");
        for (VfxSpec.Mesh m : spec.meshes()) {
            if (m.kind() == MeshKind.RING) assertTrue(m.radius() <= r + 1e-4, "no band wider than the cyclone: " + m.radius());
            assertTrue(m.intensity() >= 1.0f || m.kind() != MeshKind.RING, "bands are bright enough to read");
        }
        assertTrue(spec.ribbons().size() >= 2, "helices of streaks show the rotation");
    }

    @Test
    void theSpoutColumnIsASolidBodyOfBandsFromTheGroundToTheFeet() {
        for (float h : new float[] {2f, 6f, 10f}) {
            VfxSpec spec = AirMobilityVfx.spoutColumn(h);
            long cones = spec.meshes().stream().filter(m -> m.kind() == MeshKind.CONE).count();
            assertTrue(cones >= 2, "the body itself, two counter-wound cones: " + cones);
            for (VfxSpec.Mesh m : spec.meshes()) {
                if (m.kind() == MeshKind.CONE) {
                    // a trumpet: the narrow end under the soles, opening downward to the ground (wide at the ground)
                    assertEquals(0.0, m.origin().y, 0.1, "its narrow end is under the feet");
                    assertTrue(m.axis().y < -0.9, "and it opens downward");
                    assertTrue(m.length() >= h * 0.95f, "to the ground");
                    assertTrue(m.arcDegrees() < 360f * 0.5f, "the foot is much narrower than the ground end");
                }
            }
            long bands = spec.meshes().stream().filter(m -> m.kind() == MeshKind.RING && m.origin().y < -0.5).count();
            assertTrue(bands >= Math.min(3, Math.round(h / 0.7f) - 1), "dense bands up the column at height " + h + ": " + bands);
        }
    }

    @Test
    void theFunnelTurnSweepsTheMouthFromTheOldAxisToTheNew() {
        VfxSpec spec = AirAreaVfx.funnelTurn(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 3f);
        assertTrue(spec.ribbons().size() >= 2, "a sweep for the muzzle and one for the intake");
        java.util.List<Vec3> sweep = spec.ribbons().get(0).points();
        assertEquals(1.5, sweep.get(0).x, 1e-6, "the muzzle starts where it pointed");
        assertEquals(1.5, sweep.get(sweep.size() - 1).z, 1e-6, "and ends where it points now");
    }

    @Test
    void breathOfWindSendsSoundRingsToEachChime() {
        Vec3 mouth = new Vec3(0, 2.5, 0);
        Vec3 chime = new Vec3(1, 3.5, 5);
        VfxSpec spec = AirAreaVfx.chimeRings(mouth, chime);
        assertTrue(spec.meshes().stream().filter(m -> m.kind() == MeshKind.RING).count() >= 5, "rings along the way");
        java.util.List<Vec3> band = spec.ribbons().get(0).points();
        assertEquals(0, band.get(0).distanceTo(mouth), 0.5, "the band leaves the mouth");
        assertTrue(band.get(band.size() - 1).distanceTo(chime) < 0.4, "and arrives at the chime (the helix radius is 0.35)");
    }

    @Test
    void theWakeTrailGrowsWithEveryLapWalked() {
        double[] reach = new double[4];
        for (int laps = 0; laps <= 3; laps++) {
            VfxSpec t = AirAreaVfx.wakeLapTrail(Vec3.ZERO, new Vec3(0, 0, -1), laps);
            for (VfxSpec.Ribbon r : t.ribbons()) {
                for (Vec3 pt : r.points()) reach[laps] = Math.max(reach[laps], pt.horizontalDistance());
            }
        }
        for (int laps = 1; laps <= 3; laps++) assertTrue(reach[laps] > reach[laps - 1] + 0.5, "lap " + laps + " trails further: " + java.util.Arrays.toString(reach));
    }

    @Test
    void theWakeBodyIsDrawnAsABodyTallOutlineSeenFromTheSide() {
        VfxSpec body = AirAreaVfx.wakeBody(new Vec3(0, 0, 1), 0.5f, 2f, 1f);
        long tall = body.ribbons().stream().filter(r -> {
            double lo = r.points().stream().mapToDouble(v -> v.y).min().orElse(0), hi = r.points().stream().mapToDouble(v -> v.y).max().orElse(0);
            return hi - lo >= 1.7;
        }).count();
        assertTrue(tall >= 3, "three body-tall outline arcs, found " + tall);
    }

    @Test
    void theTwistingWindGoesOnRingingAndTheCloudIsSoftNotSquare() {
        VfxSpec wave = AirAreaVfx.twistingWave(new Vec3(0, 1.6, 0), 5f, 1f);
        assertTrue(wave.meshes().stream().anyMatch(m -> m.radius() >= 4.9f), "a later ring grows out to the shout's radius");
        VfxSpec cloud = AirMobilityVfx.cloudPlatform(1.5f);
        assertTrue(cloud.emitters().stream().noneMatch(e -> AirMobilityVfx.CLOUD.equals(e.sprite())),
                "no hard-edged square cloud particles on the platform");
    }

    @Test
    void theSpoutBoardIsAFlatSlabAboutOneAndAHalfBlocksByTwoThirds() {
        VfxSpec board = AirMobilityVfx.board(new Vec3(0, 0, 1));
        VfxSpec.Ribbon outline = board.ribbons().stream().filter(r -> !r.isAnchorTrail()).findFirst().orElseThrow();
        double zLo = outline.points().stream().mapToDouble(v -> v.z).min().orElse(0), zHi = outline.points().stream().mapToDouble(v -> v.z).max().orElse(0);
        double xLo = outline.points().stream().mapToDouble(v -> v.x).min().orElse(0), xHi = outline.points().stream().mapToDouble(v -> v.x).max().orElse(0);
        assertEquals(1.5, zHi - zLo, 0.05, "1.5 blocks long along the heading");
        assertEquals(0.6, xHi - xLo, 0.05, "0.6 blocks wide");
        assertTrue(board.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.POOL
                && m.radius() >= 0.7f && m.intensity() >= 1f), "a solid slab mesh fills the outline");
        assertTrue(board.hasAnchorTrail(), "with a trail behind it");
        assertTrue(outline.points().stream().allMatch(v -> v.y < 0), "under the soles");
    }
}
