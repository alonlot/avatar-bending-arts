package com.avatarbending.client.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ice sled's board: a flat, solid, outward-wound slab long enough to stand on. */
class SledBoardMeshTest {
    @Test
    void boardIsAFlatSlabAlongTheHeading() {
        WaterMeshes.Mesh m = WaterMeshes.board();
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < m.vertexCount(); i++) {
            minX = Math.min(minX, m.v()[i * 3]);
            maxX = Math.max(maxX, m.v()[i * 3]);
            minY = Math.min(minY, m.v()[i * 3 + 1]);
            maxY = Math.max(maxY, m.v()[i * 3 + 1]);
            minZ = Math.min(minZ, m.v()[i * 3 + 2]);
            maxZ = Math.max(maxZ, m.v()[i * 3 + 2]);
        }
        assertTrue(maxX - minX > 2.4f, "long enough for a rider's two feet");
        assertTrue(maxY - minY > 0.9f, "wide enough for a stance");
        assertTrue(maxZ - minZ < 0.5f, "a board, not a block");
        assertEquals(0, m.tri().length % 3);
    }

    @Test
    void everyFaceIsWoundOutwardAndHasArea() {
        WaterMeshes.Mesh m = WaterMeshes.board();
        for (int t = 0; t < m.tri().length; t += 3) {
            int a = m.tri()[t] * 3, b = m.tri()[t + 1] * 3, c = m.tri()[t + 2] * 3;
            float[] v = m.v();
            float ux = v[b] - v[a], uy = v[b + 1] - v[a + 1], uz = v[b + 2] - v[a + 2];
            float wx = v[c] - v[a], wy = v[c + 1] - v[a + 1], wz = v[c + 2] - v[a + 2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
            assertTrue(nx * nx + ny * ny + nz * nz > 1e-8f, "degenerate face " + t / 3);
            float cx = (v[a] + v[b] + v[c]) / 3, cy = (v[a + 1] + v[b + 1] + v[c + 1]) / 3, cz = (v[a + 2] + v[b + 2] + v[c + 2]) / 3;
            assertTrue(nx * cx + ny * cy + nz * cz > 0, "face " + t / 3 + " points inward");
        }
    }
}
