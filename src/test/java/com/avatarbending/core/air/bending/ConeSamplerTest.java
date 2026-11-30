package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConeSamplerTest {
    @Test
    void everyCentreIsABlockCentreInsideTheCone() {
        Vec apex = new Vec(0.5, 64.5, 0.5);
        Vec dir = new Vec(0, 0, 1);
        List<Vec> pts = ConeSampler.blockCentres(apex, dir, 8, 30);
        assertFalse(pts.isEmpty());
        for (Vec p : pts) {
            assertTrue(TargetingMath.inCone(apex, dir, p, 8, 30), "outside: " + p);
            assertEquals(0.5, p.x() - Math.floor(p.x()), 1e-9, "a block centre");
        }
        assertTrue(pts.contains(new Vec(0.5, 64.5, 4.5)), "the block straight ahead is included");
    }

    @Test
    void theConeWidensWithDistanceAndNearestComesFirst() {
        List<Vec> pts = ConeSampler.blockCentres(new Vec(0.5, 0.5, 0.5), new Vec(1, 0, 0), 8, 30);
        long near = pts.stream().filter(p -> p.x() < 2.6).count();
        long far = pts.stream().filter(p -> p.x() > 6).count();
        assertTrue(far > near, "more blocks far away than near (" + near + " vs " + far + ")");
        for (int i = 1; i < pts.size(); i++) {
            assertTrue(dist2(pts.get(i - 1)) <= dist2(pts.get(i)) + 1e-9, "sorted nearest first (edits budget the near blocks first)");
        }
    }

    @Test
    void theCountIsBounded() {
        assertTrue(ConeSampler.blockCentres(new Vec(0, 0, 0), new Vec(0, 1, 0), 64, 89).size() <= ConeSampler.MAX_POINTS);
    }

    private static double dist2(Vec p) {
        double dx = p.x() - 0.5, dy = p.y() - 0.5, dz = p.z() - 0.5;
        return dx * dx + dy * dy + dz * dz;
    }
}
