package com.avatarbending.client.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.vfx.Basis;
import com.avatarbending.primitive.vfx.LavaBlob;
import com.avatarbending.primitive.vfx.MeshSink;
import com.avatarbending.primitive.vfx.Surface;
import com.avatarbending.primitive.vfx.View;

/**
 * Molten lava as the show draws it: OPAQUE. A dark red-brown crust of plates ({@code lava_crust}, about
 * #5a1e10 down to #3a1408) shaded by a fixed light, with glowing yellow-orange cracks between the plates
 * laid over it ({@code lava_crack} wide and orange, {@code lava_crack_core} thin and yellow, drawn as
 * emissive layers that do not depend on the light). The texture creeps slowly, the body is uneven and
 * blobby, and drops run off it and fall. Used for the lava spout (RING, lava ramp) and the glob (SHELL,
 * lava ramp). The pure shapes are {@link LavaBlob}. Client only.
 */
final class LavaPainter {
    private static final float[] CRUST = {0.353f, 0.118f, 0.063f};
    private static final float[] CRACK = {1.0f, 0.478f, 0.063f};
    private static final float[] CORE = {1.0f, 0.69f, 0.125f};
    /** Light for the crust's shading (towards the light), normalised. */
    private static final double LX = 0.48, LY = 0.72, LZ = 0.5;
    /** World size of one texture tile: about six plates across it. */
    private static final double TILE = 4.6;

    private static final Surface DROP = new Surface();

    private LavaPainter() {}

    /** A rows x (cols + 1) grid of surface points with normals and texture coordinates. */
    private static final class Grid {
        final int rows, cols;
        final double[] p, n;
        final float[] u, v;

        Grid(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
            int c = rows * (cols + 1);
            p = new double[c * 3];
            n = new double[c * 3];
            u = new float[c];
            v = new float[c];
        }

        void set(int row, int col, double x, double y, double z, double nx, double ny, double nz, float uu, float vv) {
            int i = row * (cols + 1) + col;
            p[i * 3] = x; p[i * 3 + 1] = y; p[i * 3 + 2] = z;
            double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-9) { nx = 0; ny = 1; nz = 0; l = 1; }
            n[i * 3] = nx / l; n[i * 3 + 1] = ny / l; n[i * 3 + 2] = nz / l;
            u[i] = uu; v[i] = vv;
        }

        /** Emits the grid as quads, pushed {@code lift} along the normals, tinted and (when {@code shade}) lit. */
        void draw(MeshSink sink, double lift, float[] tint, float alpha, boolean shade, float uShift, float vShift) {
            for (int r = 0; r < rows - 1; r++) {
                for (int c = 0; c < cols; c++) {
                    vert(sink, r, c, lift, tint, alpha, shade, uShift, vShift);
                    vert(sink, r, c + 1, lift, tint, alpha, shade, uShift, vShift);
                    vert(sink, r + 1, c + 1, lift, tint, alpha, shade, uShift, vShift);
                    vert(sink, r + 1, c, lift, tint, alpha, shade, uShift, vShift);
                }
            }
        }

        private void vert(MeshSink sink, int r, int c, double lift, float[] tint, float alpha, boolean shade, float us, float vs) {
            int i = r * (cols + 1) + c;
            float k = 1f;
            if (shade) {
                double d = n[i * 3] * LX + n[i * 3 + 1] * LY + n[i * 3 + 2] * LZ;
                k = (float) (0.62 + 0.38 * Math.max(0, d));
            }
            sink.vertex(p[i * 3] + n[i * 3] * lift, p[i * 3 + 1] + n[i * 3 + 1] * lift, p[i * 3 + 2] + n[i * 3 + 2] * lift,
                    u[i] + us, v[i] + vs, tint[0] * k, tint[1] * k, tint[2] * k, alpha);
        }
    }

    /** The crust, then the cracks and their hot core over it, then a faint bloom halo on the cracks. */
    private static void layers(Grid g, double time, float a, float heat) {
        float us = (float) (time * 0.012), vs = (float) (-time * 0.035);
        g.draw(VfxDrawQueue.sink(VfxTextures.LAVA_CRUST, Style.LIQUID), 0, CRUST, 0.99f * a, true, us, vs);
        float pulse = (float) (0.88 + 0.12 * Math.sin(time * 1.6));
        g.draw(VfxDrawQueue.sink(VfxTextures.LAVA_CRACK, Style.LIQUID), 0.012, CRACK, 0.98f * a * heat, false, us, vs);
        g.draw(VfxDrawQueue.sink(VfxTextures.LAVA_CRACK_CORE, Style.LIQUID), 0.02, CORE, 0.98f * a * heat * pulse, false, us, vs);
        g.draw(VfxDrawQueue.sink(VfxTextures.LAVA_CRACK, Style.GLOW), 0.03, CRACK, 0.2f * a * heat * pulse, false, us, vs);
    }

    // ---------------------------------------------------------------- spout

    /**
     * The lava spout (RING, lava ramp; {@code length} tall, {@code radius} wide at the foot): an opaque, blobby
     * column that bulges as it crawls up, a lumpy dome on top, crust plates with glowing cracks, and drops that
     * run down its side and fly off its top.
     */
    static void spout(VfxSpec.Mesh m, double x, double y, double z, double time, float a, VfxQuality q, double grow) {
        double r = Math.max(0.2, m.radius() * grow);
        double len = Math.max(0.3, m.length());
        int cols = q.scaleMeshDetail(26, 12);
        int bodyRows = Math.max(3, (int) Math.ceil(len * 3));
        int domeRows = 4;
        Grid g = new Grid(bodyRows + 1 + domeRows, cols);
        int tilesAround = Math.max(1, (int) Math.round(2 * Math.PI * r / TILE));
        double[] top = new double[cols + 1];
        for (int j = 0; j <= cols; j++) {
            double ang = 2 * Math.PI * j / cols;
            double ca = Math.cos(ang), sa = Math.sin(ang);
            float u = tilesAround * j / (float) cols;
            for (int k = 0; k <= bodyRows; k++) {
                double yy = len * k / bodyRows;
                double rad = LavaBlob.columnRadius(r, yy, ang, time);
                g.set(k, j, x + ca * rad, y + yy, z + sa * rad, ca, 0.15, sa, u, (float) (yy / TILE));
                if (k == bodyRows) top[j] = rad;
            }
            double dh = LavaBlob.domeHeight(r, ang, time);
            for (int d = 1; d <= domeRows; d++) {
                double phi = Math.PI / 2 * d / domeRows;
                double rad = top[j] * Math.cos(phi);
                double yy = len + dh * Math.sin(phi);
                g.set(bodyRows + d, j, x + ca * rad, y + yy, z + sa * rad, ca * Math.cos(phi), Math.sin(phi), sa * Math.cos(phi),
                        u, (float) (yy / TILE));
            }
        }
        layers(g, time, a, 1f);
        View view = VfxDrawQueue.view();
        for (int i = 0; i < LavaBlob.DROPS; i++) {
            double[] d = LavaBlob.drop(i, time, r, len);
            if (d[3] <= 0.02) continue;
            drop(view, x + d[0], y + d[1], z + d[2], 0.075 + 0.03 * (i % 2), (float) d[3], a, time + i);
        }
    }

    /** One glowing drop: a small opaque orange blob. */
    private static void drop(View view, double x, double y, double z, double radius, float size, float a, double time) {
        DROP.color(1.0f, 0.5f, 0.08f, 0.98f * a).fresnel(1f, 1f, 1f).uv(1f, 1f, (float) (time * 0.1), 0f);
        Basis b = Basis.around(0.3, 1, 0.2).rotated(time * 3);
        com.avatarbending.primitive.vfx.ShellMesh.build(VfxDrawQueue.sink(VfxTextures.LAVA_CRUST, Style.LIQUID), view, x, y, z, b,
                radius * size, Math.PI, 1.25, 4, 7, 0, DROP);
    }

    // ---------------------------------------------------------------- glob

    /**
     * A glob of lava (SHELL, lava ramp; {@code radius} is its size, {@code length} 0..1 how molten it is, 1
     * when it is 0): a heavy lumpy ball of the same crust and cracks, tumbling slowly. Opaque, so it covers what
     * is behind it and never blooms white.
     */
    static void glob(VfxSpec.Mesh m, double x, double y, double z, double time, float a, VfxQuality q) {
        double r = m.radius();
        Basis b = Basis.around(0.3, 1, 0.2).rotated(time * (0.9 + m.spin()));
        int rings = q.scaleMeshDetail(10, 6), segs = q.scaleMeshDetail(16, 10);
        Grid g = new Grid(rings + 1, segs);
        double[] p = new double[3], nrm = new double[3];
        for (int i = 0; i <= rings; i++) {
            double th = Math.PI * i / rings;
            for (int j = 0; j <= segs; j++) {
                double ph = 2 * Math.PI * j / segs;
                double ca = Math.sin(th) * Math.cos(ph), cb = Math.sin(th) * Math.sin(ph), cc = Math.cos(th);
                double rad = r * LavaBlob.globLump(ca, cb, cc, time);
                b.point(x, y, z, ca * rad, cb * rad, cc * rad, p);
                b.point(0, 0, 0, ca, cb, cc, nrm);
                g.set(i, j, p[0], p[1], p[2], nrm[0], nrm[1], nrm[2], 2f * j / segs, 1.2f * i / rings);
            }
        }
        layers(g, time * 1.6, a, 1f);
    }
}
