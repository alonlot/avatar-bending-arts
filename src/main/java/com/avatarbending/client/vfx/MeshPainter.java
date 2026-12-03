package com.avatarbending.client.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.vfx.AnnulusMesh;
import com.avatarbending.primitive.vfx.Basis;
import com.avatarbending.primitive.vfx.Billboards;
import com.avatarbending.primitive.vfx.BoltPaths;
import com.avatarbending.primitive.vfx.ConeMesh;
import com.avatarbending.primitive.vfx.CrescentMesh;
import com.avatarbending.primitive.vfx.CurtainMesh;
import com.avatarbending.primitive.vfx.Flicker;
import com.avatarbending.primitive.vfx.MeshSink;
import com.avatarbending.primitive.vfx.ShellMesh;
import com.avatarbending.primitive.vfx.StripMesh;
import com.avatarbending.primitive.vfx.Surface;
import com.avatarbending.primitive.vfx.View;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Turns one {@link VfxSpec.Mesh} into layered, textured geometry for this frame: the look of each
 * {@link com.avatarbending.primitive.MeshKind}. All shapes come from the pure builders in
 * {@code primitive.vfx}; this class only chooses layers, textures, colours (the ramp's
 * {@link VfxTextures.Palette}) and motion (scroll, spin, flicker). Element neutral: a water or air
 * ramp gets the same shapes in its own colours.
 *
 * <p>Layering rule of thumb for the show's look: a soft additive halo (GLOW), a cel-shaped BODY
 * that keeps its silhouette in daylight, and a small white-hot core (GLOW, hot band).
 */
final class MeshPainter {

    private static final Surface SURFACE = new Surface();

    private MeshPainter() {}

    /**
     * @param x,y,z  world position of the mesh origin this frame
     * @param time   seconds, smooth (client ticks + partial tick, over 20)
     * @param life   0..1 through a one-shot's life; for a sustained mesh, its fade-in/out phase
     * @param fade   overall alpha (fade in/out), 0..1
     */
    static void paint(VfxSpec.Mesh m, double x, double y, double z, double time, float life, float fade,
                      long seed, View view, VfxQuality q, boolean oneShot) {
        if (fade <= 0.003f) return;
        if (WindPainter.handles(m.ramp())) { // air is wind bands, not flame layers (AirLook)
            WindPainter.paint(m, x, y, z, time, life, fade, seed, view, q, oneShot);
            return;
        }
        VfxTextures.Palette pal = VfxTextures.palette(m.ramp());
        float k = Math.min(2f, m.intensity());
        switch (m.kind()) {
            case ORB -> orb(m, x, y, z, time, fade * k, seed, view, pal, q,
                    oneShot ? 0.45 + 0.75 * Math.sqrt(life) : 1.0);
            case CONE -> cone(m, x, y, z, time, fade * k, view, pal, q);
            case SHELL -> shell(m, x, y, z, time, fade * k, view, pal, q);
            case WALL -> wall(m, x, y, z, time, fade * k, seed, view, pal, q);
            case RING -> {
                double grow = oneShot ? 0.15 + 0.85 * (1 - Math.pow(1 - Math.min(1f, life), 3)) : 1.0;
                if (isMolten(m.ramp())) moltenColumn(m, x, y, z, time, fade * k, seed, pal, q, grow);
                else ring(m, x, y, z, time, fade * k, seed, view, pal, q, grow);
            }
            case CRESCENT -> {
                if (m.ramp() == VfxRamp.LAVA && m.arcDegrees() >= 358f) moltenDisc(m, x, y, z, time, fade * k, pal, q);
                else crescent(m, x, y, z, time, fade * k, pal, q);
            }
            case BOLT -> bolt(m, x, y, z, time, fade * k, seed, view, pal, q);
            case SHOCKWAVE -> shockwave(m, x, y, z, life, fade * k, pal, q);
            case FLASH -> flash(m, x, y, z, life, fade * k, seed, view, pal);
            case POOL -> pool(m, x, y, z, time, fade * k, seed, pal, q);
        }
    }

    /** Rough radius of the space a mesh occupies, for culling. */
    static double extent(VfxSpec.Mesh m) {
        return switch (m.kind()) {
            case CONE, BOLT -> m.length() + m.radius();
            case WALL -> Math.max(m.radius(), m.length());
            case ORB -> m.radius() * 2.5 + m.length();
            default -> m.radius() + m.length() + 0.5;
        };
    }

    // ---------------------------------------------------------------- ORB

    private static void orb(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                            View view, VfxTextures.Palette pal, VfxQuality q, double swell) {
        double r = m.radius() * swell;
        double flick = 1.0 + 0.09 * Flicker.flicker(time * 7.0, seed);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        // Halo: a wide soft light around the ball.
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, r * 2.4 * flick, 0,
                0, 0, 1, 1, rim[0], rim[1], rim[2], 0.3f * a);
        // Comet tail streaming back against the travel direction.
        if (m.length() > 0.05 && m.axis().lengthSqr() > 1e-6) {
            Vec3 dir = m.axis().normalize();
            int n = 7;
            double[] pts = new double[n * 3];
            double[] hw = new double[n];
            float[] al = new float[n];
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1);
                double wob = 0.12 * r * Math.sin(time * 9 + f * 5 + seed % 7);
                pts[i * 3] = x - dir.x * m.length() * f + wob * dir.z;
                pts[i * 3 + 1] = y - dir.y * m.length() * f + wob * 0.5;
                pts[i * 3 + 2] = z - dir.z * m.length() * f - wob * dir.x;
                hw[i] = r * 1.05 * Math.pow(1 - f, 0.8);
                al[i] = (float) (1 - f * f);
            }
            float scroll = (float) (time * 2.8);
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.BODY), view, pts, hw, al, n, scroll, 0.6f,
                    body[0], body[1], body[2], 0.9f * a);
            for (int i = 0; i < n; i++) hw[i] *= 0.45;
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.GLOW), view, pts, hw, al, n, scroll * 1.3f, 0.6f,
                    hot[0], hot[1], hot[2], 0.8f * a);
        }
        // Body: two counter-rotating flame-ringed discs.
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.ORB_BODY, Style.BODY), view, x, y, z, r * 1.3 * flick,
                time * 2.6 + seed, 0, 0, 1, 1, body[0], body[1], body[2], 0.95f * a);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.ORB_BODY, Style.BODY), view, x, y, z, r * 0.85 * flick,
                -time * 3.3 + seed * 0.37, 0, 0, 1, 1, hot[0], hot[1], hot[2], 0.85f * a);
        // A churning noise shell gives the ball volume from every angle (High and up).
        if (q.ordinal() >= VfxQuality.HIGH.ordinal()) {
            SURFACE.color(rim[0], rim[1], rim[2], 0.5f * a).fresnel(0.9f, 0.0f, 1.2f)
                    .uv(2f, 1f, (float) (time * 0.21), (float) (-time * 0.9));
            ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.SOFT), view, x, y, z,
                    Basis.around(0, 1, 0).rotated(time * 0.7), r * 0.95 * flick, Math.PI, 1.0,
                    q.scaleMeshDetail(6, 4), q.scaleMeshDetail(10, 6), 0, SURFACE);
        }
        // White-hot heart.
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, r * 0.45, 0,
                0, 0, 1, 1, 1f, 0.97f, 0.9f, 0.55f * a);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW_ONLY), view, x, y, z, r * 1.8, 0,
                0, 0, 1, 1, hot[0], hot[1], hot[2], 0.8f * a);
    }

    // ---------------------------------------------------------------- CONE

    private static void cone(VfxSpec.Mesh m, double x, double y, double z, double time, float a, View view,
                             VfxTextures.Palette pal, VfxQuality q) {
        double len = m.length();
        if (len < 0.05) return;
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z).rotated(time * 1.3);
        int rings = q.scaleMeshDetail(Math.max(4, (int) Math.ceil(len * 1.5)), 3);
        int segs = q.scaleMeshDetail(12, 8);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        float vRep = (float) Math.max(1.0, len / 2.0);
        SURFACE.color(rim[0], rim[1], rim[2], 0.75f * a).fresnel(1f, 0.1f, 0.8f)
                .uv(2f, vRep, (float) (time * 0.13), (float) (-time * 2.4));
        ConeMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.SOFT), view, x, y, z, b, len,
                0.1, m.radius() * 1.08, 0.55, rings, segs, 0.04, 0.3, 0.1, time, SURFACE);
        SURFACE.color(body[0], body[1], body[2], 0.95f * a).fresnel(1f, 0.15f, 0.9f)
                .uv(2f, vRep, (float) (-time * 0.17), (float) (-time * 3.1));
        ConeMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.BODY), view, x, y, z, b.rotated(1.1), len * 0.95,
                0.08, m.radius() * 0.85, 0.6, rings, segs, 0.04, 0.32, 0.08, time + 3, SURFACE);
        SURFACE.color(hot[0], hot[1], hot[2], 0.55f * a).fresnel(1f, 0.0f, 1.0f)
                .uv(1f, vRep, 0f, (float) (-time * 4.0));
        ConeMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.GLOW), view, x, y, z, b.rotated(2.3), len * 0.7,
                0.05, m.radius() * 0.4, 0.7, rings, Math.max(6, segs - 4), 0.03, 0.45, 0.05, time + 7, SURFACE);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, 0.35 + m.radius() * 0.15, 0,
                0, 0, 1, 1, hot[0], hot[1], hot[2], 0.8f * a);
    }

    // ---------------------------------------------------------------- SHELL

    private static void shell(VfxSpec.Mesh m, double x, double y, double z, double time, float a, View view,
                              VfxTextures.Palette pal, VfxQuality q) {
        if (m.ramp() == VfxRamp.LAVA_CRUST) {
            rockChip(m, x, y, z, time, a, view, q);
            return;
        }
        double cap = Math.toRadians(Math.max(1f, Math.min(180f, m.arcDegrees())));
        double spin = time * m.spin() * Math.PI * 2;
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z).rotated(spin);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        int rings = q.scaleMeshDetail(cap > 2 ? 10 : 6, 4);
        int segs = q.scaleMeshDetail(18, 10);
        // Outer skin: glowing rim, see-through face (a shield you can see the caster behind).
        SURFACE.color(body[0], body[1], body[2], 0.9f * a).fresnel(0.06f, 1f, 1.3f)
                .uv(3f, 2f, (float) (time * 0.05), (float) (-time * 0.7));
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.BODY), view, x, y, z, b, m.radius(), cap, 1.0,
                rings, segs, 0.2, SURFACE);
        SURFACE.color(hot[0], hot[1], hot[2], 0.35f * a).fresnel(0.05f, 1f, 2.2f)
                .uv(2f, 1.5f, (float) (-time * 0.08), (float) (-time * 1.1));
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.GLOW), view, x, y, z, b.rotated(0.7),
                m.radius() * 0.97, cap, 1.0, rings, segs, 0.2, SURFACE);
        if (cap < Math.PI - 0.01) {
            // A dome/shield cap: a ring of licking flame along its edge.
            double edgeR = m.radius() * Math.sin(cap);
            double edgeH = m.radius() * Math.cos(cap);
            int n = q.scaleMeshDetail(20, 10);
            double[] pts = CurtainMesh.circle(x + b.wx * edgeH, y + b.wy * edgeH, z + b.wz * edgeH, b, edgeR, n, 0);
            double[] h = new double[n];
            for (int i = 0; i < n; i++) h[i] = m.radius() * (0.25 + 0.1 * Flicker.noise(time * 3 + i, 5));
            CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.CURTAIN_FLAME, Style.BODY), pts, h, n, true,
                    b.wx, b.wy, b.wz, 0f, 0.8f, (float) (time * 1.6), 1f, 0f, 0, rim[0], rim[1], rim[2], 0.85f * a);
        }
    }

    // ---------------------------------------------------------------- WALL

    private static void wall(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                             View view, VfxTextures.Palette pal, VfxQuality q) {
        Vec3 normal = new Vec3(m.axis().x, 0, m.axis().z);
        if (normal.lengthSqr() < 1e-6) normal = new Vec3(0, 0, 1);
        normal = normal.normalize();
        double ax = -normal.z, az = normal.x; // along the wall
        double half = m.radius();
        int n = Math.max(3, q.scaleMeshDetail((int) Math.ceil(half * 3), 3) + 1);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        for (int layer = 0; layer < 3; layer++) {
            double depth = (layer - 1) * 0.4;
            double[] pts = new double[n * 3];
            double[] h = new double[n];
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1) * 2 - 1;
                pts[i * 3] = x + ax * half * f + normal.x * depth;
                pts[i * 3 + 1] = y;
                pts[i * 3 + 2] = z + az * half * f + normal.z * depth;
                double edge = 1.0 - Math.pow(Math.abs(f), 4);
                h[i] = m.length() * edge * (0.78 + 0.22 * Flicker.flicker(time * 2.5 + i * 0.7 + layer * 3, seed + layer));
            }
            float vScroll = (float) (time * (0.9 + layer * 0.25));
            float uOff = (float) (layer * 0.37 + Math.sin(time * 0.7 + layer) * 0.05);
            switch (layer) {
                case 0 -> CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.CURTAIN_FLAME, Style.SOFT), pts, h, n, false,
                        0, 1, 0, uOff, 0.45f, vScroll, 1f, 0.1f, 0.6, rim[0], rim[1], rim[2], 0.9f * a);
                case 1 -> CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.CURTAIN_FLAME, Style.BODY), pts, h, n, false,
                        0, 1, 0, uOff, 0.5f, vScroll, 1f, 0.15f, 0.6, body[0], body[1], body[2], a);
                default -> {
                    for (int i = 0; i < n; i++) h[i] *= 0.55;
                    CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.CURTAIN_FLAME, Style.GLOW), pts, h, n, false,
                            0, 1, 0, uOff, 0.6f, vScroll * 1.3f, 1f, 0.2f, 0.6, hot[0], hot[1], hot[2], 0.55f * a);
                }
            }
        }
        // Tongue cards along the wall's middle line: volume from every angle.
        boolean dense = m.spin() > 0f; // opt-in: tongue cards overlap into one sheet (no gaps)
        int tn = Math.max(3, (int) Math.ceil(half * (dense ? 5.0 : 2.2)));
        double[] tb = new double[tn * 3];
        double[] th = new double[tn];
        for (int i = 0; i < tn; i++) {
            double f = tn == 1 ? 0 : i / (double) (tn - 1) * 2 - 1;
            tb[i * 3] = x + ax * half * f * 0.92;
            tb[i * 3 + 1] = y;
            tb[i * 3 + 2] = z + az * half * f * 0.92;
            th[i] = m.length() * (1.0 - 0.6 * Math.pow(Math.abs(f), 3)) * 0.95;
        }
        tongues(tb, th, tn, Math.max(0.3, half / tn * (dense ? 2.0 : 1.4)), 0, 1, 0, time, seed, 0.9f * a, view, pal);
    }

    /**
     * Camera-facing flame tongues standing on base points: a card turned about its own vertical
     * axis to face the viewer, so a wall or ring keeps its volume seen edge on (VFX polish: the
     * flat curtain layers alone read as stripes from the side).
     */
    private static void tongues(double[] base, double[] heights, int n, double halfWidth, double upX, double upY,
                                double upZ, double time, long seed, float a, View view, VfxTextures.Palette pal) {
        float[] hot = pal.hot(), body = pal.body();
        MeshSink bodySink = VfxDrawQueue.sink(VfxTextures.TONGUE, Style.BODY);
        MeshSink hotSink = VfxDrawQueue.sink(VfxTextures.TONGUE, Style.GLOW);
        for (int i = 0; i < n; i++) {
            double h = heights[i] * (0.85 + 0.3 * Flicker.flicker(time * 3.1 + i * 1.7, seed + i));
            double sway = 0.12 * h * Flicker.noise(time * 2.0 + i, seed + 31 * i);
            double bx = base[i * 3], by = base[i * 3 + 1], bz = base[i * 3 + 2];
            double tx = bx + upX * h + sway, ty = by + upY * h, tz = bz + upZ * h + sway * 0.5;
            Billboards.axial(bodySink, view, bx, by, bz, tx, ty, tz, halfWidth, body[0], body[1], body[2], a, 1f, 0.9f);
            Billboards.axial(hotSink, view, bx, by, bz, bx + (tx - bx) * 0.6, by + (ty - by) * 0.6, bz + (tz - bz) * 0.6,
                    halfWidth * 0.5, hot[0], hot[1], hot[2], 0.6f * a, 1f, 0.6f);
        }
    }

    // ---------------------------------------------------------------- RING

    private static void ring(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                             View view, VfxTextures.Palette pal, VfxQuality q, double grow) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        double r = Math.max(0.2, m.radius() * grow);
        int n = q.scaleMeshDetail(Math.max(16, (int) Math.ceil(r * 7)), 12);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        double spin = time * m.spin() * Math.PI * 2;
        double[] pts = CurtainMesh.circle(x, y, z, b, r, n, spin);
        double[] h = new double[n];
        for (int i = 0; i < n; i++) h[i] = m.length() * (0.8 + 0.2 * Flicker.flicker(time * 2.2 + i * 0.9, 77));
        float uPer = (float) (1.0 / Math.max(0.5, r));
        CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.CURTAIN_FLAME, Style.BODY), pts, h, n, true,
                b.wx, b.wy, b.wz, 0f, uPer * 1.2f, (float) (time * 1.0), 1f, 0.1f, 0, body[0], body[1], body[2], a);
        double[] inner = CurtainMesh.circle(x, y, z, b, r * 0.97, n, spin + 0.2);
        for (int i = 0; i < n; i++) h[i] *= 0.55;
        CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.CURTAIN_FLAME, Style.GLOW), inner, h, n, true,
                b.wx, b.wy, b.wz, 0.3f, uPer * 1.5f, (float) (time * 1.4), 1f, 0.2f, 0, hot[0], hot[1], hot[2], 0.5f * a);
        // Tongue cards round the circle (every other base point): volume from any angle.
        int tn = Math.max(6, n / 2);
        double[] tb = CurtainMesh.circle(x, y, z, b, r, tn, spin + 0.13);
        double[] th = new double[tn];
        java.util.Arrays.fill(th, m.length() * 1.05);
        tongues(tb, th, tn, Math.max(0.25, Math.PI * r / tn * 0.9), b.wx, b.wy, b.wz, time, seed, 0.85f * a, view, pal);
        // The burning line on the ground under it.
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.SHOCKWAVE, Style.GLOW), x, y + 0.02, z, b, r - 0.3, r + 0.25, n,
                3f, (float) (time * 0.1), 0.2f, 1f, rim[0], rim[1], rim[2], 0.4f * a);
    }

    // ---------------------------------------------------------------- lava: rock chip and palm disc

    private static final float[] ROCK = {0.26f, 0.21f, 0.17f};

    /**
     * A chunk of rock (SHELL with the lava crust ramp; {@code length} 0..1 is how hot it is): an opaque dark
     * brown-grey lump that tumbles, glowing orange through its cracks as it heats and ending a molten
     * ball. Covers what is behind it and never blooms white.
     */
    private static void rockChip(VfxSpec.Mesh m, double x, double y, double z, double time, float a, View view,
                                 VfxQuality q) {
        float heat = Math.max(0f, Math.min(1f, m.length()));
        float[] lava = VfxTextures.palette(VfxRamp.LAVA).body();
        float[] c = mix(ROCK, lava, heat * heat);
        double r = m.radius();
        Basis b = Basis.around(0.3, 1, 0.2).rotated(time * 2.2);
        int rings = q.scaleMeshDetail(6, 4), segs = q.scaleMeshDetail(10, 6);
        SURFACE.color(c[0], c[1], c[2], 0.98f * a).fresnel(1f, 1f, 1f).uv(2f, 1.5f, 0f, 0f);
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), view, x, y, z, b, r, Math.PI, 0.85,
                rings, segs, 0, SURFACE);
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), view, x, y, z, b.rotated(2.1), r * 0.92,
                Math.PI, 0.85, rings, segs, 0, SURFACE);
        if (heat > 0.02f) {
            SURFACE.color(lava[0], lava[1], lava[2], 0.75f * heat * a).fresnel(1f, 1f, 1f).uv(1.6f, 1.2f, (float) (time * 0.1), 0f);
            ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.GLOW), view, x, y, z, b.rotated(1.3),
                    r * 1.03, Math.PI, 0.85, rings, segs, 0, SURFACE);
            Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, r * 1.7, 0, 0, 0, 1, 1,
                    lava[0], lava[1], lava[2], 0.3f * heat * a);
        }
    }

    /**
     * A flat, whole, spinning disc of molten rock (CRESCENT, lava ramp, arc 359; {@code radius} is its
     * radius): opaque orange-red with dark veins and a brighter orange crawl turning against each other and
     * a rim in orange (never white), so it reads as a solid glowing disc on the palm, not a flash.
     */
    private static void moltenDisc(VfxSpec.Mesh m, double x, double y, double z, double time, float a,
                                   VfxTextures.Palette pal, VfxQuality q) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        float[] vein = mix(body, rim, 0.8f);
        float[] bright = mix(body, hot, 0.3f);
        float turn = (float) (time * m.spin());
        double r = m.radius();
        int segs = q.scaleMeshDetail(28, 14);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x, y, z, b, 0, r * 1.04, segs, 2f, turn,
                1f, 1f, body[0], body[1], body[2], 0.98f * a);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x + b.wx * 0.004, y + b.wy * 0.004, z + b.wz * 0.004, b, 0, r * 0.9, segs, 3f,
                -turn * 1.6f, 1f, 1f, vein[0] * 0.5f, vein[1] * 0.4f, vein[2] * 0.4f, 0.5f * a);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x + b.wx * 0.008, y + b.wy * 0.008, z + b.wz * 0.008, b, 0, r * 0.62, segs, 2f,
                turn * 2.2f + 0.5f, 1f, 1f, bright[0], bright[1], bright[2], 0.45f * a);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x + b.wx * 0.012, y + b.wy * 0.012, z + b.wz * 0.012, b, r * 0.86, r * 1.06,
                segs, 5f, turn * 3f, 1f, 1f, bright[0], bright[1] * 0.9f, bright[2], 0.95f * a);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), VfxDrawQueue.view(), x, y + 0.05, z, r * 1.8, 0,
                0, 0, 1, 1, body[0], body[1], body[2], 0.3f * a);
    }

    // ---------------------------------------------------------------- CRESCENT

    private static void crescent(VfxSpec.Mesh m, double x, double y, double z, double time, float a,
                                 VfxTextures.Palette pal, VfxQuality q) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        double angle = 0;
        if (m.side().lengthSqr() > 1e-6) {
            Vec3 s = m.side();
            angle = Math.atan2(s.x * b.vx + s.y * b.vy + s.z * b.vz, s.x * b.ux + s.y * b.uy + s.z * b.uz);
        }
        angle += time * m.spin() * Math.PI * 2;
        double arc = Math.toRadians(Math.max(10f, Math.min(359f, m.arcDegrees())));
        int segs = q.scaleMeshDetail(16, 8);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        // Motion ghosts trail a spinning disc.
        int ghosts = Math.abs(m.spin()) > 0.05f ? 2 : 0;
        double dir = Math.signum(m.spin());
        for (int g = ghosts; g >= 1; g--) {
            CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.SOFT), x, y, z,
                    b.rotated(angle - dir * 0.35 * g), m.radius(), m.length(), arc, 0.4, segs,
                    rim[0], rim[1], rim[2], 0.45f * a / g);
        }
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.BODY), x, y, z, b.rotated(angle),
                m.radius(), m.length(), arc, 0.35, segs, body[0], body[1], body[2], a);
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.GLOW), x, y, z, b.rotated(angle),
                m.radius() * 1.02, m.length() * 0.4, arc * 0.9, 0.35, segs, hot[0], hot[1], hot[2], 0.6f * a);
    }


    // ---------------------------------------------------------------- POOL (a molten or crusted patch)

    /**
     * A flat square patch of surface. Molten rock: a glowing frame on the cell edge (so a ring of cells
     * reads as one continuous glowing circle), a bright body, a hot skin crawling in the other direction
     * and a low additive glow sprite that stays visible from a low camera over the neighbouring blocks'
     * edges. A crust (cooling lava) is drawn LIQUID (it covers, keeps its colour, never blooms).
     *
     * <p>{@code length} (0..1) is the phase change of a cell that is setting: 0 bright orange, then dark
     * red, charcoal crust and finally stone grey at 1, with the glow dying away with it.
     */
    private static void pool(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                             VfxTextures.Palette pal, VfxQuality q) {
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        float cool = Math.max(0f, Math.min(1f, m.length()));
        boolean crust = m.ramp() == VfxRamp.LAVA_CRUST;
        float glow = 1f;
        if (cool > 0f) {
            VfxTextures.Palette cr = VfxTextures.palette(VfxRamp.LAVA_CRUST);
            float[] charcoal = cr.body(), grey = cr.rim();
            float[] nb;
            if (cool < 0.34f) nb = mix(body, rim, cool / 0.34f);
            else if (cool < 0.67f) nb = mix(rim, charcoal, (cool - 0.34f) / 0.33f);
            else nb = mix(charcoal, grey, (cool - 0.67f) / 0.33f);
            hot = mix(hot, nb, Math.min(1f, cool * 1.6f));
            rim = mix(rim, nb, Math.min(1f, cool * 1.3f));
            body = nb;
            crust = cool >= 0.5f;
            glow = Math.max(0f, 1f - cool * 1.25f);
        }
        double h = Math.max(0.1, m.radius());
        float uo = (float) ((x * 0.37 + z * 0.23) % 1.0);
        float vo = (float) ((z * 0.41 - x * 0.19) % 1.0);
        float drift = (float) (time * 0.05);
        double pulse = 0.85 + 0.15 * Flicker.flicker(time * 1.6 + x * 0.7 + z * 0.5, seed);
        if (cool <= 0f && !crust) {
            // Molten rock: an opaque orange-red covering body (LIQUID, no bloom), dark veins drifting slowly,
            // a thin brighter orange crawl and a frame in rim orange so neighbouring cells knit into one ring.
            float[] vein = mix(body, rim, 0.7f);
            float[] crawl = mix(body, hot, 0.3f);
            flat(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x, y + 0.012, z, h * 1.02, uo + drift,
                    vo - drift, 1.3f, body[0], body[1], body[2], 0.98f * a);
            flat(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x, y + 0.016, z, h * 0.96,
                    uo + 0.4f - drift * 0.6f, vo + 0.2f + drift * 0.5f, 2.1f, vein[0] * 0.45f, vein[1] * 0.3f,
                    vein[2] * 0.3f, 0.42f * a);
            flat(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x, y + 0.02, z, h * 0.9,
                    uo - drift * 1.7f + 0.5f, vo + drift * 0.8f, 1.7f, crawl[0], crawl[1], crawl[2],
                    0.26f * (float) pulse * a);
            frame(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), x, y + 0.026, z, h * 1.02, 0.12,
                    uo + 0.7f, vo + 0.2f, rim[0], rim[1], rim[2], 0.9f * a);
            return;
        }
        flat(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.SOFT), x, y + 0.004, z, h * 1.1, uo + 0.3f, vo, 1f,
                rim[0], rim[1], rim[2], 0.85f * a);
        flat(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, crust ? Style.LIQUID : Style.BODY), x, y + 0.012, z, h, uo + drift,
                vo - drift, 1.3f, body[0], body[1], body[2], 0.96f * a);
        flat(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, crust ? Style.LIQUID : Style.GLOW), x, y + 0.02, z, h * 0.82,
                uo - drift * 1.7f + 0.5f, vo + drift * 0.8f, 1.7f, hot[0], hot[1], hot[2],
                (crust ? 0.7f : 0.7f * glow) * (float) pulse * a);
        if (glow > 0.05f) {
            // The glowing rim on the cell's edge: a thin hot frame, so neighbouring cells knit into one ring.
            frame(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.GLOW), x, y + 0.026, z, h * 1.02, 0.17,
                    uo + 0.7f, vo + 0.2f, hot[0], hot[1], hot[2], 0.85f * glow * (float) pulse * a);
            // A low additive sprite above the cell: from a low camera it shows over the neighbours' edges.
            Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), VfxDrawQueue.view(), x, y + 0.14, z,
                    h * 1.35, 0, 0, 0, 1, 1, body[0], body[1], body[2], 0.42f * glow * a);
            if (q.ordinal() >= VfxQuality.MEDIUM.ordinal()) {
                Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW_ONLY), VfxDrawQueue.view(), x, y + 0.2, z,
                        h * 2.0, 0, 0, 0, 1, 1, body[0], body[1], body[2], 0.5f * glow * a);
            }
        }
    }

    private static float[] mix(float[] a, float[] b, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        return new float[] {a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
    }

    /** A square frame of half-width {@code h} and edge width {@code w}, as four strips. */
    private static void frame(MeshSink sink, double x, double y, double z, double h, double w, float u0, float v0,
                              float r, float g, float b, float a) {
        double in = h - w;
        strip(sink, x - h, z - h, x + h, z - in, y, u0, v0, r, g, b, a);
        strip(sink, x - h, z + in, x + h, z + h, y, u0, v0, r, g, b, a);
        strip(sink, x - h, z - in, x - in, z + in, y, u0, v0, r, g, b, a);
        strip(sink, x + in, z - in, x + h, z + in, y, u0, v0, r, g, b, a);
    }

    private static void strip(MeshSink sink, double x0, double z0, double x1, double z1, double y, float u0, float v0,
                              float r, float g, float b, float a) {
        sink.vertex(x0, y, z0, u0, v0, r, g, b, a);
        sink.vertex(x1, y, z0, u0 + 1f, v0, r, g, b, a);
        sink.vertex(x1, y, z1, u0 + 1f, v0 + 0.3f, r, g, b, a);
        sink.vertex(x0, y, z1, u0, v0 + 0.3f, r, g, b, a);
    }

    /** A horizontal square of half-width {@code h}, its texture tiled {@code tiles} times from (u0, v0). */
    private static void flat(MeshSink sink, double x, double y, double z, double h, float u0, float v0, float tiles,
                             float r, float g, float b, float a) {
        sink.vertex(x - h, y, z - h, u0, v0, r, g, b, a);
        sink.vertex(x + h, y, z - h, u0 + tiles, v0, r, g, b, a);
        sink.vertex(x + h, y, z + h, u0 + tiles, v0 + tiles, r, g, b, a);
        sink.vertex(x - h, y, z + h, u0, v0 + tiles, r, g, b, a);
    }

    // ---------------------------------------------------------------- RING in lava: a molten column

    /**
     * A thick upright column of molten rock (the lava column; RING with a lava ramp): viscous, not a
     * fire pillar. A dark red wobbling skin, the heavy body in a deep orange-red that covers what is behind it
     * (LIQUID: no white-hot band, no bloom), a thin hot core glowing through, and dark crust blotches
     * crawling slowly up the surface while it is molten. A crust draws only the covering body.
     */
    private static void moltenColumn(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                                     VfxTextures.Palette pal, VfxQuality q, double grow) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        boolean crust = m.ramp() == VfxRamp.LAVA_CRUST;
        double r = Math.max(0.2, m.radius() * grow);
        int n = q.scaleMeshDetail(Math.max(16, (int) Math.ceil(r * 14)), 10);
        float[] hot = pal.hot(), body = pal.body(), rim = pal.rim();
        float[] deep = crust ? body : mix(body, rim, 0.38f);
        float uPer = (float) (1.2 / Math.max(0.5, r));
        double[] h = new double[n];
        for (int i = 0; i < n; i++) h[i] = m.length() * (0.96 + 0.04 * Flicker.flicker(time * 2.0 + i * 0.8, seed));
        double[] outer = wobbleCircle(x, y, z, b, r * 1.08, n, time, seed, 0.07);
        CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, crust ? Style.LIQUID : Style.SOFT), outer, h, n, true,
                b.wx, b.wy, b.wz, 0.2f, uPer * 0.8f, (float) (time * 0.18), 1f, 0.9f, 0,
                rim[0], rim[1], rim[2], 0.9f * a);
        double[] mid = wobbleCircle(x, y, z, b, r, n, time + 3, seed + 1, 0.05);
        CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), mid, h, n, true,
                b.wx, b.wy, b.wz, 0f, uPer, (float) (time * 0.3), 1f, 1f, 0,
                deep[0], deep[1], deep[2], 0.97f * a);
        if (crust) return;
        // A thin hot core showing through the skin: veins, not a glowing shell.
        double[] inner = wobbleCircle(x, y, z, b, r * 0.94, n, time + 7, seed + 2, 0.04);
        double[] h2 = new double[n];
        for (int i = 0; i < n; i++) h2[i] = h[i] * 0.97;
        CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.GLOW), inner, h2, n, true,
                b.wx, b.wy, b.wz, 0.5f, uPer * 1.4f, (float) (time * 0.45 + 0.4), 0.5f, 1f, 0,
                hot[0], hot[1], hot[2], 0.22f * a);
        // Dark crust blotches creeping up the surface (charcoal, covering, never glowing).
        if (m.length() >= 1.2) {
            float[] ch = VfxTextures.palette(VfxRamp.LAVA_CRUST).body();
            int blots = 4;
            double bh = Math.min(1.4, m.length() * 0.45);
            for (int k = 0; k < blots; k++) {
                double f = (time * 0.16 + k / (double) blots + 0.13 * (k % 2)) % 1.0;
                double by = f * Math.max(0.1, m.length() - bh);
                float fadeB = (float) Math.sin(Math.PI * f);
                double centreAng = k * 2.399 + 0.6; // golden-angle spread so they never line up
                double[] ring = CurtainMesh.circle(x, y + by, z, b, r * 1.035, n, 0);
                double[] hb = new double[n];
                for (int i = 0; i < n; i++) {
                    double ang = 2 * Math.PI * i / n;
                    double d = Math.abs(Math.atan2(Math.sin(ang - centreAng), Math.cos(ang - centreAng)));
                    double w = 0.95 + 0.3 * Math.sin(k * 1.7);
                    hb[i] = d < w ? bh * Math.sqrt(1 - (d / w) * (d / w)) : 0;
                }
                CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), ring, hb, n, true,
                        b.wx, b.wy, b.wz, 0.1f * k, uPer * 1.6f, (float) (time * 0.1 + k), 1f, 1f, 0,
                        ch[0], ch[1], ch[2], 0.95f * fadeB * a);
            }
        }
    }

    private static double[] wobbleCircle(double x, double y, double z, Basis b, double r, int n, double time, long seed,
                                         double amount) {
        double[] pts = CurtainMesh.circle(x, y, z, b, r, n, time * 0.15);
        for (int i = 0; i < n; i++) {
            double k = 1.0 + amount * Flicker.noise(time * 0.9 + i * 0.7, seed + i * 3L);
            pts[i * 3] = x + (pts[i * 3] - x) * k;
            pts[i * 3 + 1] = y + (pts[i * 3 + 1] - y) * k;
            pts[i * 3 + 2] = z + (pts[i * 3 + 2] - z) * k;
        }
        return pts;
    }

    // ---------------------------------------------------------------- BOLT

    /** Bolts longer than this (blocks; the 3-block cast spark stays small) get extra jagged points and short, few branches. */
    private static final double LONG_BOLT = 3.5;

    private static void bolt(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                             View view, VfxTextures.Palette pal, VfxQuality q) {
        if (m.length() < 0.05 || m.axis().lengthSqr() < 1e-9) return;
        Vec3 d = m.axis().normalize().scale(m.length());
        // A new shape every 2 ticks: the bolt crackles.
        long crackle = seed * 31 + (long) Math.floor(time * 10.0);
        int passes = q.ordinal() >= VfxQuality.HIGH.ordinal() ? 5 : 4;
        List<BoltPaths.Channel> channels;
        if (m.length() > LONG_BOLT) {
            // A long channel (lightning from the hand to a far wall): a fairly direct jagged line (strays at most
            // ~8% of its length, capped at 0.8 block) with many small kinks, and 4 short side branches (1.5-3 blocks).
            passes += m.length() > 4 * LONG_BOLT ? 3 : 2;
            double maxOff = Math.min(0.8, 0.08 * m.length());
            channels = BoltPaths.generateDirect(x, y, z, x + d.x, y + d.y, z + d.z, crackle, passes, 0.3, maxOff, 4, 3.0);
        } else {
            channels = BoltPaths.generate(x, y, z, x + d.x, y + d.y, z + d.z, crackle, passes,
                    0.32, q.ordinal() >= VfxQuality.MEDIUM.ordinal() ? 0.14 : 0.06);
        }
        paintChannels(channels, m.radius(), a, view, pal);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, m.radius() * 4, 0,
                0, 0, 1, 1, pal.body()[0], pal.body()[1], pal.body()[2], 0.7f * a);
    }

    /** Draws jagged channels as electric strands: a wide coloured glow and a thin white core. */
    static void paintChannels(List<BoltPaths.Channel> channels, double width, float a, View view, VfxTextures.Palette pal) {
        float[] body = pal.rim();
        MeshSink glow = VfxDrawQueue.sink(VfxTextures.STRIP_BOLT, Style.GLOW);
        for (BoltPaths.Channel c : channels) {
            int n = c.n();
            double[] hw = new double[n];
            float[] al = new float[n];
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1);
                double taper = c.depth() == 0 ? 1.0 : (1.0 - f);
                hw[i] = width * c.width() * 2.6 * (0.4 + 0.6 * taper);
                al[i] = (float) (0.3 + 0.7 * taper);
            }
            StripMesh.build(glow, view, c.points(), hw, al, n, 0f, 0.5f, body[0], body[1], body[2], a);
            for (int i = 0; i < n; i++) hw[i] *= 0.28;
            StripMesh.build(glow, view, c.points(), hw, al, n, 0f, 0.5f, 1f, 1f, 1f, a);
        }
    }

    // ---------------------------------------------------------------- SHOCKWAVE / FLASH

    private static void shockwave(VfxSpec.Mesh m, double x, double y, double z, float life, float a,
                                  VfxTextures.Palette pal, VfxQuality q) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        double e = 1 - Math.pow(1 - Math.max(0, Math.min(1, life)), 3); // ease out
        double outer = Math.max(0.05, m.radius() * e);
        double band = Math.max(0.1, (m.length() > 0 ? m.length() : m.radius() * 0.3) * (1 - 0.5 * life));
        double inner = Math.max(0, outer - band);
        float fadeOut = (float) Math.pow(1 - life, 1.4);
        float[] hot = pal.hot(), body = pal.body();
        int segs = q.scaleMeshDetail(32, 16);
        if (isLiquid(m.ramp()) || m.ramp() == VfxRamp.LAVA_CRUST) {
            // A splash ring: a blue band with a foam crest, covering the ground, not glowing.
            AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.SHOCKWAVE, Style.LIQUID), x, y, z, b, inner, outer, segs,
                    4f, 0f, 0.2f, 1f, Math.min(1f, body[0] * 1.3f), Math.min(1f, body[1] * 1.3f), Math.min(1f, body[2] * 1.2f),
                    Math.min(1f, a * fadeOut * 1.1f));
            AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.SHOCKWAVE, Style.LIQUID), x, y, z, b, inner + band * 0.45, outer,
                    segs, 4f, 0.5f, 0.0f, 1f, 0.95f, 0.98f, 1f, Math.min(1f, a * fadeOut * 0.55f));
            return;
        }
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.SHOCKWAVE, Style.BODY), x, y, z, b, inner, outer, segs,
                4f, 0f, 0.2f, 1f, body[0], body[1], body[2], a * fadeOut);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.SHOCKWAVE, Style.GLOW), x, y, z, b, inner + band * 0.5, outer,
                segs, 4f, 0.5f, 0.0f, 1f, hot[0], hot[1], hot[2], a * fadeOut);
    }

    private static void flash(VfxSpec.Mesh m, double x, double y, double z, float life, float a, long seed,
                              View view, VfxTextures.Palette pal) {
        float f = Math.max(0, Math.min(1, life));
        double r = m.radius() * (0.55 + 0.75 * Math.sqrt(f));
        float fade = (1 - f) * (1 - f);
        float[] hot = pal.hot(), body = pal.body();
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, r * 1.7, 0, 0, 0, 1, 1,
                body[0], body[1], body[2], 0.7f * a * fade);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.FLASH, Style.GLOW), view, x, y, z, r, (seed % 628) / 100.0,
                0, 0, 1, 1, hot[0], hot[1], hot[2], a * fade);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.GLOW, Style.GLOW), view, x, y, z, r * 0.5, 0, 0, 0, 1, 1,
                1f, 1f, 1f, a * fade);
    }

    /** True for the lava family's ramps (molten rock and its cooling crust): drawn as a heavy surface, not a flame. */
    static boolean isMolten(VfxRamp ramp) {
        return ramp == VfxRamp.LAVA || ramp == VfxRamp.LAVA_CRUST;
    }

    /** True for the water family's liquid ramps: drawn with the water look (never bloomed). */
    static boolean isLiquid(VfxRamp ramp) {
        return ramp == VfxRamp.WATER || ramp == VfxRamp.HEALING || ramp == VfxRamp.BLOOD;
    }

    /** True for ramps whose ribbons should be drawn as electric bolts instead of flame. */
    static boolean isElectric(VfxRamp ramp) {
        return ramp == VfxRamp.LIGHTNING;
    }
}
