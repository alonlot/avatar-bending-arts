package com.avatarbending.primitive.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MeshBuildersTest {

    private static final View VIEW = View.at(0, 0, 10);

    @Test
    void basisIsOrthonormalAndRightHandedForAnyAxis() {
        double[][] axes = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {0.3, -0.2, 0.9}, {0, 0, 0}, {Double.NaN, 0, 1}};
        for (double[] a : axes) {
            Basis f = Basis.around(a[0], a[1], a[2]);
            assertEquals(1, Math.sqrt(f.ux * f.ux + f.uy * f.uy + f.uz * f.uz), 1e-9);
            assertEquals(1, Math.sqrt(f.vx * f.vx + f.vy * f.vy + f.vz * f.vz), 1e-9);
            assertEquals(1, Math.sqrt(f.wx * f.wx + f.wy * f.wy + f.wz * f.wz), 1e-9);
            assertEquals(0, f.ux * f.vx + f.uy * f.vy + f.uz * f.vz, 1e-9);
            assertEquals(0, f.ux * f.wx + f.uy * f.wy + f.uz * f.wz, 1e-9);
            // u x v = w
            assertEquals(f.wx, f.uy * f.vz - f.uz * f.vy, 1e-9);
            assertEquals(f.wy, f.uz * f.vx - f.ux * f.vz, 1e-9);
            assertEquals(f.wz, f.ux * f.vy - f.uy * f.vx, 1e-9);
        }
    }

    @Test
    void horizontalAxisKeepsUHorizontal() {
        Basis f = Basis.around(1, 0.2, 0.5);
        assertEquals(0, f.uy, 1e-9, "u must stay level so walls and discs do not roll");
    }

    @Test
    void billboardFacesTheViewerAndHasTheRequestedSize() {
        RecordingSink sink = new RecordingSink();
        Billboards.quad(sink, VIEW, 0, 0, 0, 0.5, 0, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f);
        assertEquals(4, sink.vertices.size());
        for (RecordingSink.V v : sink.vertices) {
            assertEquals(0, v.z(), 1e-9, "a quad facing a viewer on +Z lies in the XY plane");
            assertEquals(0.5, Math.abs(v.x()), 1e-9);
            assertEquals(0.5, Math.abs(v.y()), 1e-9);
        }
    }

    @Test
    void axialQuadSpansTheSegmentAndFadesToItsTail() {
        RecordingSink sink = new RecordingSink();
        assertTrue(Billboards.axial(sink, VIEW, 0, 0, 0, 2, 0, 0, 0.1, 1f, 1f, 1f, 1f, 1f, 0f));
        assertEquals(1f, sink.vertices.get(0).a());
        assertEquals(0f, sink.vertices.get(1).a());
        assertEquals(2, sink.vertices.get(1).x(), 1e-9);
        assertFalse(Billboards.axial(new RecordingSink(), VIEW, 1, 1, 1, 1, 1, 1, 0.1, 1, 1, 1, 1, 1, 1),
                "a zero-length streak emits nothing");
    }

    @Test
    void stripHasOneQuadPerSegmentScrollingUAlongTheArc() {
        double[] pts = {0, 0, 0, 1, 0, 0, 2, 0, 0, 3, 0, 0};
        double[] hw = {0.1, 0.2, 0.2, 0.1};
        RecordingSink sink = new RecordingSink();
        int quads = StripMesh.build(sink, VIEW, pts, hw, new float[] {0f, 1f, 1f, 0f}, 4, 0.25f, 0.5f, 1, 1, 1, 1);
        assertEquals(3, quads);
        assertEquals(12, sink.vertices.size());
        assertEquals(0.25f, sink.vertices.get(0).u(), 1e-6);
        assertEquals(0.25f + 1.5f, sink.vertices.get(9).u(), 1e-6, "u = offset + arc length * uPerBlock");
        assertEquals(0f, sink.vertices.get(0).a(), "per-point alpha is applied");
        assertEquals(0.2, Math.abs(sink.vertices.get(1).y()), 1e-9, "half width at point 1");
        assertEquals(3.0, StripMesh.length(pts, 4), 1e-9);
    }

    @Test
    void stripSurvivesAViewerOnTheLineAndDuplicatePoints() {
        double[] pts = {0, 0, 0, 0, 0, 0, 0, 0, 5};
        RecordingSink sink = new RecordingSink();
        StripMesh.build(sink, View.at(0, 0, 10), pts, new double[] {0.1, 0.1, 0.1}, null, 3, 0, 1, 1, 1, 1, 1);
        assertEquals(1, sink.quads(), "the zero-length segment is skipped");
        assertTrue(sink.allFinite());
    }

    @Test
    void shellIsAClosedSphereOfTheRightRadius() {
        RecordingSink sink = new RecordingSink();
        Surface s = new Surface().fresnel(1f, 0.2f, 1f);
        int quads = ShellMesh.build(sink, VIEW, 1, 2, 3, Basis.around(0, 1, 0), 0.75, Math.PI, 1.0, 6, 10, 0, s);
        assertEquals(60, quads);
        for (RecordingSink.V v : sink.vertices) {
            double d = Math.sqrt((v.x() - 1) * (v.x() - 1) + (v.y() - 2) * (v.y() - 2) + (v.z() - 3) * (v.z() - 3));
            assertEquals(0.75, d, 1e-9);
        }
        assertTrue(sink.maxAlpha() > 0.9f, "the part facing the viewer is opaque-ish");
        assertTrue(sink.minAlpha() < 0.35f, "the silhouette is faded");
    }

    @Test
    void domeCapStopsAtItsAngleAndFadesItsEdge() {
        RecordingSink sink = new RecordingSink();
        ShellMesh.build(sink, VIEW, 0, 0, 0, Basis.around(0, 1, 0), 1.0, Math.PI / 2, 1.0, 4, 8, 0.25, new Surface());
        for (RecordingSink.V v : sink.vertices) assertTrue(v.y() >= -1e-9, "a hemisphere around +Y stays above its centre");
        assertEquals(0f, sink.minAlpha(), 1e-6, "the cap edge fades to nothing");
    }

    @Test
    void coneRadiusFollowsItsProfileAndFadesAtBothEnds() {
        assertEquals(0.2, ConeMesh.radiusAt(0, 0.2, 1.0, 0.5), 1e-9);
        assertEquals(1.0, ConeMesh.radiusAt(1, 0.2, 1.0, 0.5), 1e-9);
        assertTrue(ConeMesh.radiusAt(0.25, 0.2, 1.0, 0.5) > 0.2 + 0.8 * 0.25, "profile < 1 flares early");
        assertEquals(0, ConeMesh.fadeAt(0, 0.1, 0.2), 1e-9);
        assertEquals(1, ConeMesh.fadeAt(0.5, 0.1, 0.2), 1e-9);
        assertEquals(0, ConeMesh.fadeAt(1, 0.1, 0.2), 1e-9);
        RecordingSink sink = new RecordingSink();
        int q = ConeMesh.build(sink, VIEW, 0, 0, 0, Basis.around(1, 0, 0), 4, 0.1, 1, 1, 5, 8, 0.1, 0.2, 0.1, 0.5, new Surface());
        assertEquals(40, q);
        assertTrue(sink.allFinite());
        for (RecordingSink.V v : sink.vertices) assertTrue(v.x() >= -1e-9 && v.x() <= 4 + 1e-9, "the cone runs along its axis");
    }

    @Test
    void crescentIsThinAtTheTipsAndThickInTheMiddle() {
        assertEquals(0, CrescentMesh.thicknessAt(0, 0), 1e-9);
        assertEquals(0, CrescentMesh.thicknessAt(1, 0), 1e-9);
        assertEquals(1, CrescentMesh.thicknessAt(0.5, 0), 1e-9);
        assertEquals(1, CrescentMesh.thicknessAt(0.75, 0.5), 1e-9, "lead moves the fattest point forward");
        RecordingSink sink = new RecordingSink();
        assertEquals(12, CrescentMesh.build(sink, 0, 0, 0, Basis.around(0, 1, 0), 1.5, 0.4, Math.PI, 0, 12, 1, 1, 1, 1));
        for (RecordingSink.V v : sink.vertices) {
            assertEquals(0, v.y(), 1e-9, "the crescent lies flat in the plane normal to its axis");
            double r = Math.sqrt(v.x() * v.x() + v.z() * v.z());
            assertTrue(r <= 1.5 + 1e-9 && r >= 1.1 - 1e-9);
        }
    }

    @Test
    void curtainRingIsClosedAndAWallFadesItsEnds() {
        double[] ring = CurtainMesh.circle(0, 0, 0, Basis.around(0, 1, 0), 3, 16, 0);
        double[] heights = new double[16];
        java.util.Arrays.fill(heights, 1.5);
        RecordingSink sink = new RecordingSink();
        assertEquals(16, CurtainMesh.build(sink, ring, heights, 16, true, 0, 1, 0, 0, 0.5f, 0f, 1f, 0f, 0, 1, 1, 1, 1));
        double[] wall = {0, 0, 0, 2, 0, 0, 4, 0, 0};
        RecordingSink w = new RecordingSink();
        assertEquals(2, CurtainMesh.build(w, wall, new double[] {2, 2, 2}, 3, false, 0, 1, 0, 0, 0.5f, 0f, 1f, 0.2f, 1.0, 1, 1, 1, 1));
        assertEquals(0f, w.vertices.get(0).a(), 1e-6, "an open wall fades to nothing at its end");
        assertEquals(1f, CurtainMesh.endFactor(2, 4, 1), 1e-6);
    }

    @Test
    void annulusSpansItsRadii() {
        RecordingSink sink = new RecordingSink();
        assertEquals(24, AnnulusMesh.build(sink, 0, 0, 0, Basis.around(0, 1, 0), 1, 2, 24, 2, 0, 1f, 0f, 1, 1, 1, 1));
        for (RecordingSink.V v : sink.vertices) {
            double r = Math.sqrt(v.x() * v.x() + v.z() * v.z());
            assertTrue(Math.abs(r - 1) < 1e-9 || Math.abs(r - 2) < 1e-9);
        }
    }

    @Test
    void tubeKeepsItsRadiusAroundABentPath() {
        double[] pts = {0, 0, 0, 1, 0, 0, 2, 1, 0, 2, 2, 0};
        double[] radii = {0.2, 0.2, 0.2, 0.2};
        RecordingSink sink = new RecordingSink();
        assertEquals(3 * 6, TubeMesh.build(sink, VIEW, pts, radii, null, 4, 6, 0, 1, new Surface()));
        assertTrue(sink.allFinite());
        // Every vertex of a ring sits exactly one radius from its ring centre.
        RecordingSink.V v = sink.vertices.get(0);
        assertEquals(0.2, Math.sqrt(v.x() * v.x() + v.y() * v.y() + v.z() * v.z()), 1e-9);
    }

    @Test
    void surfaceFresnelBlendsFacingAndRim() {
        Surface s = new Surface().color(1, 1, 1, 0.5f).fresnel(1f, 0f, 1f);
        assertEquals(0.5f, s.alphaFor(1.0), 1e-6);
        assertEquals(0f, s.alphaFor(0.0), 1e-6);
        Surface rim = new Surface().fresnel(0.2f, 1f, 1f);
        assertTrue(rim.alphaFor(0.0) > rim.alphaFor(1.0), "a shield glows at its rim");
    }
}
