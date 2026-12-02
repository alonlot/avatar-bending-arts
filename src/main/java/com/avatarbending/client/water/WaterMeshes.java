package com.avatarbending.client.water;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Geometry for the water bodies, in plain arrays (no Minecraft types), so the VFX engine lane can
 * lift it as is: a unit icosphere for liquid globs, and seeded, irregular low-poly ice crystals
 * (a pointed, jittered prism) and an ice "chunk" (a jittered icosahedron core with crystals
 * growing out of it). Vertices are {x, y, z} triples; triangles index them, wound outward.
 *
 * <p>Ice meshes are built in a local frame whose +X is the crystal's long axis (the flight
 * direction for a projectile), Y the side, Z up.
 */
final class WaterMeshes {
    /** A mesh: vertex coordinates (3 per vertex) and triangle indices (3 per triangle). */
    record Mesh(float[] v, int[] tri) {
        int vertexCount() { return v.length / 3; }
        int triangleCount() { return tri.length / 3; }
    }

    /** The liquid body: an icosphere of 2 subdivisions (162 vertices, 320 triangles). */
    static final Mesh SPHERE = icosphere(2);

    private WaterMeshes() {}

    static Mesh icosphere(int subdivisions) {
        double t = (1 + Math.sqrt(5)) / 2;
        List<double[]> verts = new ArrayList<>();
        double[][] base = {
                {-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0},
                {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t},
                {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}};
        for (double[] b : base) verts.add(unit(b));
        int[][] faces = {
                {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
                {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
                {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        List<int[]> tris = new ArrayList<>(List.of(faces));
        for (int s = 0; s < subdivisions; s++) {
            Map<Long, Integer> mid = new HashMap<>();
            List<int[]> next = new ArrayList<>(tris.size() * 4);
            for (int[] f : tris) {
                int a = midpoint(verts, mid, f[0], f[1]);
                int b = midpoint(verts, mid, f[1], f[2]);
                int c = midpoint(verts, mid, f[2], f[0]);
                next.add(new int[] {f[0], a, c});
                next.add(new int[] {f[1], b, a});
                next.add(new int[] {f[2], c, b});
                next.add(new int[] {a, b, c});
            }
            tris = next;
        }
        float[] v = new float[verts.size() * 3];
        for (int i = 0; i < verts.size(); i++) {
            v[i * 3] = (float) verts.get(i)[0];
            v[i * 3 + 1] = (float) verts.get(i)[1];
            v[i * 3 + 2] = (float) verts.get(i)[2];
        }
        int[] tri = new int[tris.size() * 3];
        for (int i = 0; i < tris.size(); i++) {
            int[] f = tris.get(i);
            // The base table is wound so that, after projection to the unit sphere, normals point out.
            tri[i * 3] = f[0];
            tri[i * 3 + 1] = f[1];
            tri[i * 3 + 2] = f[2];
        }
        return orientOutward(new Mesh(v, tri), new float[] {0, 0, 0});
    }

    private static int midpoint(List<double[]> verts, Map<Long, Integer> cache, int i, int j) {
        long key = ((long) Math.min(i, j) << 32) | Math.max(i, j);
        Integer hit = cache.get(key);
        if (hit != null) return hit;
        double[] a = verts.get(i), b = verts.get(j);
        verts.add(unit(new double[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2}));
        cache.put(key, verts.size() - 1);
        return verts.size() - 1;
    }

    private static double[] unit(double[] p) {
        double l = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
        return new double[] {p[0] / l, p[1] / l, p[2] / l};
    }

    /**
     * A round, flat ice disc of unit radius whose face normal is +X: a bevelled rim ring, a raised face ring
     * on each side ({@code face} of the radius) and a slightly domed centre. Regular, not jittered, so it reads
     * as a cut disc; {@code thickness} is the half-thickness at the rim.
     */
    static Mesh disc(int sides, float thickness, float face) {
        int n = Math.max(6, sides);
        float[] v = new float[(3 * n + 2) * 3];
        for (int i = 0; i < n; i++) {
            double a = i * (Math.PI * 2 / n);
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            put(v, i, 0f, c, s);                                          // rim
            put(v, n + i, thickness, c * face, s * face);                 // front face ring
            put(v, 2 * n + i, -thickness, c * face, s * face);            // back face ring
        }
        put(v, 3 * n, thickness * 1.5f, 0f, 0f);
        put(v, 3 * n + 1, -thickness * 1.5f, 0f, 0f);
        int[] tri = new int[(6 * n) * 3];
        int t = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            t = tri(tri, t, 3 * n, n + i, n + j);
            t = tri(tri, t, i, j, n + j);
            t = tri(tri, t, i, n + j, n + i);
            t = tri(tri, t, i, 2 * n + j, j);
            t = tri(tri, t, i, 2 * n + i, 2 * n + j);
            t = tri(tri, t, 3 * n + 1, 2 * n + j, 2 * n + i);
        }
        return orientOutward(new Mesh(v, tri), new float[] {0, 0, 0});
    }

    /**
     * One ice crystal along +X: a pointed, jittered prism (front tip, two rings of {@code sides}
     * vertices, back tip). {@code front}/{@code back} are the tip distances, {@code width}/{@code
     * height} the ring half-widths (Y, Z). Seeded, so the same entity keeps the same crystal.
     */
    static Mesh crystal(long seed, int sides, float front, float back, float width, float height) {
        Random rnd = new Random(seed);
        int n = Math.max(3, sides);
        float[] v = new float[(2 + 2 * n) * 3];
        // tips, nudged off-axis so they read as broken, not machined
        put(v, 0, front, jitter(rnd, 0.12f) * width, jitter(rnd, 0.12f) * height);
        put(v, 1, -back, jitter(rnd, 0.2f) * width, jitter(rnd, 0.2f) * height);
        float ring1 = front * (0.15f + 0.2f * rnd.nextFloat());
        float ring2 = -back * (0.35f + 0.25f * rnd.nextFloat());
        float twist = rnd.nextFloat() * 6.2832f;
        for (int r = 0; r < 2; r++) {
            float x = r == 0 ? ring1 : ring2;
            float shrink = r == 0 ? 1f : 0.7f + 0.25f * rnd.nextFloat();
            for (int i = 0; i < n; i++) {
                double a = twist + (i + jitter(rnd, 0.3f)) * (Math.PI * 2 / n) + r * 0.35;
                float k = shrink * (0.72f + 0.5f * rnd.nextFloat());
                put(v, 2 + r * n + i, x + jitter(rnd, 0.08f) * front,
                        (float) Math.cos(a) * width * k, (float) Math.sin(a) * height * k);
            }
        }
        int[] tri = new int[(4 * n) * 3];
        int t = 0;
        for (int i = 0; i < n; i++) {
            int a1 = 2 + i, b1 = 2 + (i + 1) % n;
            int a2 = 2 + n + i, b2 = 2 + n + (i + 1) % n;
            t = tri(tri, t, 0, a1, b1);
            t = tri(tri, t, a1, a2, b2);
            t = tri(tri, t, a1, b2, b1);
            t = tri(tri, t, 1, b2, a2);
        }
        return orientOutward(new Mesh(v, tri), new float[] {(front - back) * 0.25f, 0, 0});
    }

    /**
     * A chunk of ice of unit radius: a jittered icosahedron core with {@code spikes} crystals
     * growing out of it in seeded directions.
     */
    static Mesh chunk(long seed, int spikes) {
        Random rnd = new Random(seed * 31 + 7);
        Mesh ico = icosphere(0);
        float[] cv = ico.v().clone();
        for (int i = 0; i < cv.length / 3; i++) {
            float k = 0.6f + 0.3f * rnd.nextFloat();
            cv[i * 3] *= k * (0.85f + 0.3f * rnd.nextFloat());
            cv[i * 3 + 1] *= k;
            cv[i * 3 + 2] *= k;
        }
        List<Mesh> parts = new ArrayList<>();
        parts.add(orientOutward(new Mesh(cv, ico.tri()), new float[] {0, 0, 0}));
        for (int s = 0; s < spikes; s++) {
            Mesh c = crystal(seed + 101L * (s + 1), 5, 0.75f + 0.35f * rnd.nextFloat(), 0.25f,
                    0.22f + 0.1f * rnd.nextFloat(), 0.22f + 0.1f * rnd.nextFloat());
            double yaw = rnd.nextDouble() * Math.PI * 2;
            double pitch = (rnd.nextDouble() - 0.35) * 1.6;
            parts.add(rotated(c, yaw, pitch, 0.35f));
        }
        return merge(parts);
    }

    /**
     * A sled board of ice along +X (y side, z up): a flat slab, pointed and upturned at the nose, squared
     * at the tail, about 2.7 long and 1.1 wide at scale 1, its top face at z = +0.1.
     */
    static Mesh board() {
        float[][] outline = {{1.45f, 0f}, {0.85f, 0.52f}, {-0.9f, 0.56f}, {-1.25f, 0.34f},
                {-1.25f, -0.34f}, {-0.9f, -0.56f}, {0.85f, -0.52f}};
        float[] topZ = {0.30f, 0.17f, 0.10f, 0.10f, 0.10f, 0.10f, 0.17f};
        int n = outline.length;
        float[] v = new float[(2 * n + 2) * 3];
        for (int i = 0; i < n; i++) {
            put(v, i, outline[i][0], outline[i][1], topZ[i]);
            put(v, n + i, outline[i][0] * 0.96f, outline[i][1] * 0.94f, -0.10f);
        }
        put(v, 2 * n, 0f, 0f, 0.12f);
        put(v, 2 * n + 1, 0f, 0f, -0.10f);
        int[] tri = new int[(4 * n) * 3];
        int t = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            t = tri(tri, t, 2 * n, i, j);
            t = tri(tri, t, 2 * n + 1, n + j, n + i);
            t = tri(tri, t, i, n + i, n + j);
            t = tri(tri, t, i, n + j, j);
        }
        return orientOutward(new Mesh(v, tri), new float[] {0f, 0f, 0f});
    }

    /** {@code m} rotated so its +X points along (yaw, pitch), then pushed {@code out} along it. */
    static Mesh rotated(Mesh m, double yaw, double pitch, float out) {
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        float[] v = new float[m.v().length];
        for (int i = 0; i < m.vertexCount(); i++) {
            double x = m.v()[i * 3] + out, y = m.v()[i * 3 + 1], z = m.v()[i * 3 + 2];
            // pitch about Y (tilts +X toward +Z), then yaw about Z
            double x1 = x * cp - z * sp, z1 = x * sp + z * cp;
            double x2 = x1 * cy - y * sy, y2 = x1 * sy + y * cy;
            v[i * 3] = (float) x2;
            v[i * 3 + 1] = (float) y2;
            v[i * 3 + 2] = (float) z1;
        }
        return new Mesh(v, m.tri());
    }

    static Mesh merge(List<Mesh> parts) {
        int nv = 0, nt = 0;
        for (Mesh m : parts) {
            nv += m.v().length;
            nt += m.tri().length;
        }
        float[] v = new float[nv];
        int[] tri = new int[nt];
        int vo = 0, to = 0;
        for (Mesh m : parts) {
            System.arraycopy(m.v(), 0, v, vo, m.v().length);
            int base = vo / 3;
            for (int i = 0; i < m.tri().length; i++) tri[to + i] = m.tri()[i] + base;
            vo += m.v().length;
            to += m.tri().length;
        }
        return new Mesh(v, tri);
    }

    /** Flips any triangle whose normal faces toward {@code centre} (each part is star-shaped about it). */
    static Mesh orientOutward(Mesh m, float[] centre) {
        float[] v = m.v();
        int[] tri = m.tri().clone();
        for (int t = 0; t < tri.length; t += 3) {
            int a = tri[t] * 3, b = tri[t + 1] * 3, c = tri[t + 2] * 3;
            float ux = v[b] - v[a], uy = v[b + 1] - v[a + 1], uz = v[b + 2] - v[a + 2];
            float wx = v[c] - v[a], wy = v[c + 1] - v[a + 1], wz = v[c + 2] - v[a + 2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
            float mx = (v[a] + v[b] + v[c]) / 3 - centre[0];
            float my = (v[a + 1] + v[b + 1] + v[c + 1]) / 3 - centre[1];
            float mz = (v[a + 2] + v[b + 2] + v[c + 2]) / 3 - centre[2];
            if (nx * mx + ny * my + nz * mz < 0) {
                int swap = tri[t + 1];
                tri[t + 1] = tri[t + 2];
                tri[t + 2] = swap;
            }
        }
        return new Mesh(v, tri);
    }

    private static void put(float[] v, int i, float x, float y, float z) {
        v[i * 3] = x;
        v[i * 3 + 1] = y;
        v[i * 3 + 2] = z;
    }

    private static int tri(int[] tri, int t, int a, int b, int c) {
        tri[t] = a;
        tri[t + 1] = b;
        tri[t + 2] = c;
        return t + 3;
    }

    private static float jitter(Random rnd, float amount) {
        return (rnd.nextFloat() * 2 - 1) * amount;
    }
}
