package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.*;

class EmitterSamplingTest {

    private static final double[] ORIGIN = {10, 64, -3};
    private static final double EPS = 1e-9;

    private static DoubleSupplier rnd() {
        Random r = new Random(42);
        return r::nextDouble;
    }

    private static double dist(double[] a, double[] b) {
        double dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double len(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    @Test
    void pointStaysWithinJitterBoxAndMovesAtSpeed() {
        DoubleSupplier r = rnd();
        for (int i = 0; i < 200; i++) {
            EmitterSampling.Sample s = EmitterSampling.sample(EmitterShape.POINT, i, 200,
                    ORIGIN, new double[] {0, 0, 0}, 0.25, 0, 0.1, r);
            for (int k = 0; k < 3; k++) assertTrue(Math.abs(s.pos()[k] - ORIGIN[k]) <= 0.25 + EPS);
            assertEquals(0.1, len(s.vel()), 1e-9);
        }
    }

    @Test
    void lineDistributesEvenlyFromOriginToEndAlongAxis() {
        double[] axis = {6, 0, 8}; // length 10
        int count = 5;
        double previousFrac = 0;
        EmitterSampling.Sample last = null;
        for (int i = 0; i < count; i++) {
            EmitterSampling.Sample s = EmitterSampling.sample(EmitterShape.LINE, i, count,
                    ORIGIN, axis, 0, 0, 0.02, rnd());
            double frac = dist(s.pos(), ORIGIN) / 10.0;
            assertTrue(frac > previousFrac, "each sample is further along the line");
            previousFrac = frac;
            assertEquals(0.02, len(s.vel()), 1e-9);
            assertEquals(1.0, dot(s.vel(), axis) / (len(s.vel()) * 10.0), 1e-9, "moves along the axis");
            last = s;
        }
        assertEquals(0, dist(last.pos(), new double[] {16, 64, 5}), 1e-9, "last sample sits on the end point");
    }

    @Test
    void coneVelocitiesStayInsideTheHalfAngle() {
        double[] axis = {0, 0, 3};
        double half = Math.toRadians(20);
        DoubleSupplier r = rnd();
        for (int i = 0; i < 500; i++) {
            EmitterSampling.Sample s = EmitterSampling.sample(EmitterShape.CONE, i, 500,
                    ORIGIN, axis, 0, half, 0.3, r);
            double cos = dot(s.vel(), axis) / (len(s.vel()) * 3.0);
            assertTrue(cos >= Math.cos(half) - 1e-9, "outside the cone: cos=" + cos);
            assertEquals(0.3, len(s.vel()), 1e-9);
            assertEquals(0, dist(s.pos(), ORIGIN), 1e-9);
        }
    }

    @Test
    void sphereFillsTheBallAndMovesRadiallyOutward() {
        DoubleSupplier r = rnd();
        boolean sawInterior = false;
        for (int i = 0; i < 500; i++) {
            EmitterSampling.Sample s = EmitterSampling.sample(EmitterShape.SPHERE, i, 500,
                    ORIGIN, new double[] {0, 0, 0}, 2.0, 0, 0.05, r);
            double d = dist(s.pos(), ORIGIN);
            assertTrue(d <= 2.0 + EPS);
            if (d < 1.0) sawInterior = true;
            double[] radial = {s.pos()[0] - ORIGIN[0], s.pos()[1] - ORIGIN[1], s.pos()[2] - ORIGIN[2]};
            if (d > 1e-6) assertEquals(1.0, dot(radial, s.vel()) / (d * len(s.vel())), 1e-9);
        }
        assertTrue(sawInterior, "a sphere burst fills the volume, not just the shell");
    }

    @Test
    void ringLiesOnTheCircleInThePlaneNormalToTheAxis() {
        double[] normal = {1, 1, 0};
        DoubleSupplier r = rnd();
        Set<Long> octants = new HashSet<>();
        for (int i = 0; i < 16; i++) {
            EmitterSampling.Sample s = EmitterSampling.sample(EmitterShape.RING, i, 16,
                    ORIGIN, normal, 1.5, 0, 0.1, r);
            double[] rel = {s.pos()[0] - ORIGIN[0], s.pos()[1] - ORIGIN[1], s.pos()[2] - ORIGIN[2]};
            assertEquals(1.5, len(rel), 1e-9, "on the circle");
            assertEquals(0, dot(rel, normal), 1e-9, "in the plane");
            assertEquals(0, dot(s.vel(), normal), 1e-9, "expands within the plane");
            assertEquals(1.0, dot(rel, s.vel()) / (1.5 * 0.1), 1e-9, "radially outward");
            octants.add(Math.round(Math.atan2(rel[2], rel[0] - rel[1]) * 4 / Math.PI));
        }
        assertTrue(octants.size() >= 6, "evenly spread around the whole ring, not bunched");
    }

    @Test
    void degenerateAxisFallsBackToUpInsteadOfNaN() {
        for (EmitterShape shape : EmitterShape.values()) {
            EmitterSampling.Sample s = EmitterSampling.sample(shape, 0, 1,
                    ORIGIN, new double[] {0, 0, 0}, 1.0, Math.toRadians(30), 0.1, rnd());
            for (int k = 0; k < 3; k++) {
                assertTrue(Double.isFinite(s.pos()[k]), shape + " pos");
                assertTrue(Double.isFinite(s.vel()[k]), shape + " vel");
            }
        }
    }

    @Test
    void shapeWireIdsAreUniqueAndRoundTrip() {
        Set<Integer> seen = new HashSet<>();
        for (EmitterShape shape : EmitterShape.values()) {
            assertTrue(seen.add(shape.wireId()));
            assertSame(shape, EmitterShape.byWireId(shape.wireId()));
        }
        assertNull(EmitterShape.byWireId(77));
    }

    @Test
    void sampleIntoCallerBuffersMatchesSampleForEveryShape() {
        double[] axis = {0.3, 0.8, -0.5};
        double[] pos = new double[3], vel = new double[3];
        for (EmitterShape shape : EmitterShape.values()) {
            DoubleSupplier a = rnd(), b = rnd();
            for (int i = 0; i < 50; i++) {
                EmitterSampling.Sample s = EmitterSampling.sample(shape, i, 50, ORIGIN, axis, 0.4,
                        Math.toRadians(25), 0.2, a);
                EmitterSampling.sampleInto(shape, i, 50, ORIGIN, axis, 0.4, Math.toRadians(25), 0.2, b,
                        0, 0, 0, pos, vel);
                assertArrayEquals(s.pos(), pos, 1e-12, shape + " pos " + i);
                assertArrayEquals(s.vel(), vel, 1e-12, shape + " vel " + i);
            }
        }
    }

    @Test
    void sampleIntoAddsTheOriginOffsetForAnchoredEmitters() {
        double[] pos = new double[3], vel = new double[3];
        EmitterSampling.sampleInto(EmitterShape.POINT, 0, 1, new double[] {1, 2, 3}, new double[3], 0, 0, 0,
                rnd(), 100, 200, 300, pos, vel);
        assertArrayEquals(new double[] {101, 202, 303}, pos, 1e-12,
                "an anchored emitter's origin is an offset from the anchor's position");
    }
}
