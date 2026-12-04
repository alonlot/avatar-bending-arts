package com.avatarbending.client.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.vfx.AnnulusMesh;
import com.avatarbending.primitive.vfx.Basis;
import com.avatarbending.primitive.vfx.Billboards;
import com.avatarbending.primitive.vfx.ConeMesh;
import com.avatarbending.primitive.vfx.CrescentMesh;
import com.avatarbending.primitive.vfx.CurtainMesh;
import com.avatarbending.primitive.vfx.ShellMesh;
import com.avatarbending.primitive.vfx.StripMesh;
import com.avatarbending.primitive.vfx.Surface;
import com.avatarbending.primitive.vfx.View;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.world.phys.Vec3;

/**
 * Air's look for the toolkit's mesh kinds (AirLook, {@code ability.air.AirLook}): a mesh whose ramp
 * is an air ramp is drawn here instead of with the flame layers of {@link MeshPainter}. Moving air
 * is translucent white-blue wind bands (the {@code wind_*} textures: white streak cores in darker
 * feathers, so they read against a bright sky AND a pale floor), drawn in the {@link Style#WIND}
 * styles - mostly painted over the scene, never white-hot, a whisper of bloom. Shapes are the same
 * pure builders fire uses; only layers, textures and motion differ:
 * <ul>
 *   <li>SHELL - a vortex shell: two band shells spinning at different rates and tilts, see-through
 *       in the middle and dense at the silhouette, plus a ring of wind round a dome's foot;</li>
 *   <li>ORB - a ball of compressed air: a fast-spinning band shell, a tilted inner shell and a
 *       spiral swirl at its heart; {@code length} streams wind lines back along {@code axis};</li>
 *   <li>CONE - a gust/stream: streaks flowing along the cone, twisting. {@code spin} &lt; 0 makes
 *       the wind flow toward the apex (suction); {@code arcDegrees}/360 is the apex radius as a
 *       fraction of {@code radius} (0 = a point, 1 = a straight column);</li>
 *   <li>RING - a compressed ring square to {@code axis} (a packet punching through the air), which
 *       snaps outward over a one-shot's life; SHOCKWAVE - a flat expanding ring of wind;</li>
 *   <li>CRESCENT - a wind blade: a crisp edge with streaks trailing in, ghosts behind a spinning one;</li>
 *   <li>FLASH - a puff: a spiral swirl that opens and fades (no flash of light);</li>
 *   <li>WALL - a curtain of sideways wind; BOLT - not an air shape (nothing drawn).</li>
 * </ul>
 * Client only.
 */
public final class WindPainter {

    private static final Surface SURFACE = new Surface();
    private static final float[] AIR = {0.83f, 0.91f, 0.91f};
    private static final float[] CYAN = {0.62f, 0.82f, 0.88f};
    private static final float[] DUST = {0.80f, 0.71f, 0.55f};
    private static final float[] TEAL = {0.51f, 0.75f, 0.75f};
    private static final float[] BILLOW = {0.84f, 0.83f, 0.78f};
    private static final float[] SAND = {0.847f, 0.694f, 0.435f};
    private static final float[] LENS = {0.749f, 0.890f, 0.910f};
    private static final float[] GREY = {0.576f, 0.639f, 0.643f};
    /** The ground shadow under a solid air body: near black, tinted warm. */
    private static final float[] SHADOW = {0.07f, 0.07f, 0.06f};

    private WindPainter() {}

    /** Whether this ramp is drawn as wind. */
    public static boolean handles(VfxRamp ramp) {
        return ramp == VfxRamp.AIR || ramp == VfxRamp.AIR_STREAK || ramp == VfxRamp.AIR_DUST
                || ramp == VfxRamp.AIR_CYAN || ramp == VfxRamp.AIR_BILLOW || ramp == VfxRamp.AIR_TEAL || ramp == VfxRamp.AIR_GREY
                || ramp == VfxRamp.AIR_SAND || ramp == VfxRamp.AIR_LENS;
    }

    static float[] tint(VfxRamp ramp) {
        return switch (ramp) {
            case AIR_DUST -> DUST;
            case AIR_TEAL -> TEAL;
            case AIR_BILLOW -> BILLOW;
            case AIR_GREY -> GREY;
            case AIR_CYAN -> CYAN;
            case AIR_SAND -> SAND;
            case AIR_LENS -> LENS;
            default -> AIR;
        };
    }

    /**
     * Draws a wind mesh at once this frame (an entity renderer drawing a body from its own synced
     * state, e.g. a travelling air current), held at full strength.
     */
    public static void paintNow(VfxSpec.Mesh m, double x, double y, double z, float partialTick, long seed, float fade) {
        paint(m, x, y, z, MeshEffects.time(partialTick), 0.5f, fade, seed, VfxDrawQueue.view(), VfxConfig.get(), false);
    }

    static void paint(VfxSpec.Mesh m, double x, double y, double z, double time, float life, float fade,
                      long seed, View view, VfxQuality q, boolean oneShot) {
        if (fade <= 0.003f) return;
        float a = Math.min(1f, fade * m.intensity()); // vertex alpha is a byte: never above 1
        float[] c = tint(m.ramp());
        switch (m.kind()) {
            case SHELL -> shell(m, x, y, z, time, a, view, q, c);
            case ORB -> orb(m, x, y, z, time, a, seed, view, q, c, oneShot ? 0.6 + 0.4 * Math.sqrt(life) : 1.0);
            case CONE -> cone(m, x, y, z, time, a, view, q, c);
            case RING -> ring(m, x, y, z, time, a, q, c, oneShot ? life : -1f);
            case SHOCKWAVE -> shockwave(m, x, y, z, time, life, a, q, c);
            case CRESCENT -> {
                if (m.ramp() == VfxRamp.AIR_STREAK) paintBlade(m, x, y, z, a); // a blade's bold afterimage
                else crescent(m, x, y, z, time, a, q, c);
            }
            case FLASH -> puff(m, x, y, z, time, life, a, seed, view, c);
            case WALL -> wall(m, x, y, z, time, a, q, c);
            case POOL -> {
                if (m.ramp() == VfxRamp.AIR_GREY) shadow(m, x, y, z, a);
                else slab(m, x, y, z, time, a, c);
            }
            case BOLT -> { }
        }
    }

    // ---------------------------------------------------------------- SHELL: the vortex shell

    private static void shell(VfxSpec.Mesh m, double x, double y, double z, double time, float a, View view,
                              VfxQuality q, float[] c) {
        double cap = Math.toRadians(Math.max(1f, Math.min(180f, m.arcDegrees())));
        float spin = m.spin() == 0f ? 0.5f : m.spin();
        double turn = time * spin * Math.PI * 2;
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        int rings = q.scaleMeshDetail(cap > 2 ? 12 : 7, 5);
        int segs = q.scaleMeshDetail(24, 12);
        double r = m.radius();
        float vRep = (float) Math.max(1.0, 1.6 * cap / Math.PI * Math.max(1.0, r));
        if (m.length() >= 1f) { // a solid body: a white cumulus puff, or (teal / billow ramps) a tinted ball
            if (m.ramp() == VfxRamp.AIR_TEAL || m.ramp() == VfxRamp.AIR_BILLOW) {
                SURFACE.color(c[0], c[1], c[2], 0.85f * Math.min(1f, a)).fresnel(1f, 1f, 1f).uv(1f, 1f, 0f, 0f); // even alpha: opaque body, no glass centre
            } else {
                SURFACE.color(0.98f, 0.99f, 1.0f, 1.0f).fresnel(1f, 1f, 1f).uv(1f, 1f, 0f, 0f);
            }
            ShellMesh.build(VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID), view, x, y, z, b, r, cap, 1.0, rings,
                    segs, 0.12, SURFACE);
            return;
        }
        // Outer bands: dense at the silhouette, open in the middle so the bender shows through.
        SURFACE.color(c[0], c[1], c[2], 0.95f * a).fresnel(0.16f, 1f, 0.9f)
                .uv(3f, vRep, (float) (time * spin * 0.35), (float) (time * 0.05));
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_BAND, Style.WIND), view, x, y, z, b.rotated(turn), r, cap,
                1.0, rings, segs, 0.25, SURFACE);
        // Inner bands turning faster the other way round a slightly tilted pole: the swirl has depth.
        Basis tilted = Basis.around(m.axis().x + 0.18, m.axis().y, m.axis().z - 0.12);
        SURFACE.color(c[0], c[1], c[2], 0.6f * a).fresnel(0.12f, 0.9f, 1.2f)
                .uv(2f, vRep * 0.8f, (float) (-time * spin * 0.55 + 0.37), (float) (-time * 0.08));
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_BAND, Style.WIND_SOFT), view, x, y, z,
                tilted.rotated(-turn * 1.4), r * 0.9, cap, 1.0, rings, segs, 0.25, SURFACE);
        if (cap < Math.PI - 0.01) {
            // A dome's foot: a ring of wind skimming the ground round its edge.
            double edgeR = r * Math.sin(cap);
            double edgeH = r * Math.cos(cap);
            AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_RING, Style.WIND), x + b.wx * edgeH, y + b.wy * edgeH + 0.03,
                    z + b.wz * edgeH, b.rotated(turn * 1.2), edgeR * 0.82, edgeR * 1.08, q.scaleMeshDetail(28, 14), 3f,
                    (float) (time * 0.3), 0.2f, 1f, c[0], c[1], c[2], 0.8f * a);
        }
    }

    // ---------------------------------------------------------------- ORB: a ball of compressed air

    private static void orb(VfxSpec.Mesh m, double x, double y, double z, double time, float a, long seed,
                            View view, VfxQuality q, float[] c, double swell) {
        double r = m.radius() * swell;
        float spin = m.spin() == 0f ? 1.6f : m.spin();
        double turn = time * spin * Math.PI * 2 + (seed & 63);
        int rings = q.scaleMeshDetail(8, 5), segs = q.scaleMeshDetail(16, 10);
        if (m.length() > 0.05 && m.axis().lengthSqr() > 1e-6) tail(m, x, y, z, time, a, r, view, c, seed);
        SURFACE.color(c[0], c[1], c[2], a).fresnel(0.35f, 1f, 0.7f).uv(2f, 1.5f, (float) (time * spin * 0.5), 0f);
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_BAND, Style.WIND), view, x, y, z,
                Basis.around(0.25, 1, 0.1).rotated(turn), r, Math.PI, 1.0, rings, segs, 0, SURFACE);
        SURFACE.color(c[0], c[1], c[2], 0.7f * a).fresnel(0.2f, 0.9f, 1f).uv(2f, 1f, (float) (-time * spin * 0.8), 0.5f);
        ShellMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_BAND, Style.WIND_SOFT), view, x, y, z,
                Basis.around(1, 0.3, -0.4).rotated(-turn * 1.3), r * 0.78, Math.PI, 1.0, rings, segs, 0, SURFACE);
        // The spiral heart: two counter-turning swirls.
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.WIND_SWIRL, Style.WIND_SOFT), view, x, y, z, r * 0.95, -turn * 0.8,
                0, 0, 1, 1, c[0], c[1], c[2], 0.75f * a);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.WIND_SWIRL, Style.WIND_SOFT), view, x, y, z, r * 0.7, -turn * 1.5 + 1.1,
                0, 0, 1, 1, c[0], c[1], c[2], 0.6f * a);
    }

    /** Wind lines streaming back from a travelling ball or packet along -axis. */
    private static void tail(VfxSpec.Mesh m, double x, double y, double z, double time, float a, double r, View view,
                             float[] c, long seed) {
        Vec3 dir = m.axis().normalize();
        int n = 6;
        double[] pts = new double[n * 3];
        double[] hw = new double[n];
        float[] al = new float[n];
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1);
            double wob = 0.1 * r * Math.sin(time * 8 + f * 4 + (seed & 7));
            pts[i * 3] = x - dir.x * m.length() * f + wob * dir.z;
            pts[i * 3 + 1] = y - dir.y * m.length() * f + wob * 0.4;
            pts[i * 3 + 2] = z - dir.z * m.length() * f - wob * dir.x;
            hw[i] = r * 0.95 * Math.pow(1 - f, 0.6);
            al[i] = (float) (1 - f * f);
        }
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_STRIP, Style.WIND), view, pts, hw, al, n,
                (float) (time * 3.0), 0.5f, c[0], c[1], c[2], 0.9f * a);
    }

    // ---------------------------------------------------------------- CONE: a gust or a suction

    private static void cone(VfxSpec.Mesh m, double x, double y, double z, double time, float a, View view,
                             VfxQuality q, float[] c) {
        double len = m.length();
        if (len < 0.05) return;
        float spin = m.spin();
        float flow = spin < 0 ? -1f : 1f;  // suction flows back toward the apex
        float twist = Math.max(0.3f, Math.abs(spin));
        double r1 = m.radius();
        double r0 = r1 * Math.max(0f, Math.min(1f, m.arcDegrees() / 360f));
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z).rotated(time * twist * Math.PI * 2 * flow);
        int rings = q.scaleMeshDetail(Math.max(4, (int) Math.ceil(len * 1.2)), 3);
        int segs = q.scaleMeshDetail(16, 10);
        float vRep = (float) Math.max(1.0, len / 2.5);
        float vScroll = (float) (-time * 1.6 * flow);
        SURFACE.color(c[0], c[1], c[2], 0.95f * a).fresnel(0.3f, 1f, 0.8f).uv(3f, vRep, 0f, vScroll);
        ConeMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_FLOW, Style.WIND), view, x, y, z, b, len,
                Math.max(0.04, r0), r1, 0.7, rings, segs, 0.12, 0.45, 0.06, time, SURFACE);
        SURFACE.color(c[0], c[1], c[2], 0.6f * a).fresnel(0.2f, 0.9f, 1f).uv(2f, vRep, 0.41f, vScroll * 1.4f);
        ConeMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_FLOW, Style.WIND_SOFT), view, x, y, z, b.rotated(-1.7), len * 0.92,
                Math.max(0.03, r0 * 0.7), r1 * 0.66, 0.8, rings, segs, 0.1, 0.35, 0.05, time + 2, SURFACE);
    }

    // ---------------------------------------------------------------- RING / SHOCKWAVE

    /** {@code life} &lt; 0: a held ring; otherwise a one-shot that snaps outward and thins. */
    private static void ring(VfxSpec.Mesh m, double x, double y, double z, double time, float a, VfxQuality q,
                             float[] c, float life) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        float spin = m.spin() == 0f ? 1f : m.spin();
        double grow = life < 0 ? 1.0 : 0.55 + 0.75 * (1 - Math.pow(1 - Math.min(1f, life), 2));
        double r = Math.max(0.1, m.radius() * grow);
        double band = Math.max(0.05, (m.length() > 0 ? m.length() : r * 0.35));
        int n = q.scaleMeshDetail(Math.max(16, (int) Math.ceil(r * 10)), 12);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_RING, Style.WIND), x, y, z, b.rotated(time * spin * Math.PI * 2),
                Math.max(0, r - band), r, n, 3f, 0f, 0.15f, 1f, c[0], c[1], c[2], a);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_RING, Style.WIND_SOFT), x, y, z,
                b.rotated(-time * spin * Math.PI * 3 + 0.8), Math.max(0, r * 0.7 - band * 0.6), r * 0.72, n, 2f, 0.3f,
                0.2f, 1f, c[0], c[1], c[2], 0.6f * a);
    }

    private static void shockwave(VfxSpec.Mesh m, double x, double y, double z, double time, float life, float a,
                                  VfxQuality q, float[] c) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        double e = 1 - Math.pow(1 - Math.max(0, Math.min(1, life)), 3);
        double outer = Math.max(0.05, m.radius() * (0.15 + 0.85 * e));
        double band = Math.max(0.12, (m.length() > 0 ? m.length() : m.radius() * 0.3) * (1 - 0.4 * life));
        float fadeOut = (float) Math.pow(1 - life, 1.3);
        int segs = q.scaleMeshDetail(36, 18);
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_RING, Style.WIND), x, y, z, b.rotated(time * 2.0),
                Math.max(0, outer - band), outer, segs, 4f, 0f, 0.1f, 1f, c[0], c[1], c[2], a * fadeOut);
        double o2 = outer * 0.72;
        AnnulusMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_RING, Style.WIND_SOFT), x, y, z, b.rotated(-time * 3.0 + 1),
                Math.max(0, o2 - band * 0.7), o2, segs, 3f, 0.5f, 0.1f, 1f, c[0], c[1], c[2], 0.7f * a * fadeOut);
    }

    // ---------------------------------------------------------------- CRESCENT: a wind blade

    private static void crescent(VfxSpec.Mesh m, double x, double y, double z, double time, float a, VfxQuality q,
                                 float[] c) {
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        double angle = 0;
        if (m.side().lengthSqr() > 1e-6) {
            Vec3 s = m.side();
            angle = Math.atan2(s.x * b.vx + s.y * b.vy + s.z * b.vz, s.x * b.ux + s.y * b.uy + s.z * b.uz);
        }
        angle += time * m.spin() * Math.PI * 2;
        double arc = Math.toRadians(Math.max(10f, Math.min(359f, m.arcDegrees())));
        int segs = q.scaleMeshDetail(20, 10);
        int ghosts = Math.abs(m.spin()) > 0.05f ? 2 : 0;
        double dir = Math.signum(m.spin());
        for (int g = ghosts; g >= 1; g--) {
            CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_CRESCENT, Style.WIND_SOFT), x, y, z,
                    b.rotated(angle - dir * 0.35 * g), m.radius(), m.length(), arc, 0.4, segs, c[0], c[1], c[2], 0.5f * a / g);
        }
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_CRESCENT, Style.WIND), x, y, z, b.rotated(angle),
                m.radius(), m.length(), arc, 0.35, segs, c[0], c[1], c[2], a);
        // A thinner echo just inside: the blade is a layered rush of air, not a solid sheet.
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_CRESCENT, Style.WIND_SOFT), x, y, z, b.rotated(angle + 0.05),
                m.radius() * 0.8, m.length() * 0.6, arc * 0.85, 0.35, segs, c[0], c[1], c[2], 0.65f * a);
    }

    // ---------------------------------------------------------------- BLADE: a bold flying crescent

    /**
     * An air blade's bold body (a crescent from {@code AirLook.bladeBody}) drawn with its arc centre at (x, y, z): a soft blue
     * glow, a short streak of fading echoes behind it, a pale-blue body and a white-hot core, so the
     * crescent reads at recorder distance against the sky and the floor.
     */
    public static void paintBlade(VfxSpec.Mesh m, double x, double y, double z, float fade) {
        if (fade <= 0.003f) return;
        VfxQuality q = VfxConfig.get();
        Basis b = Basis.around(m.axis().x, m.axis().y, m.axis().z);
        Vec3 s = m.side();
        double angle = Math.atan2(s.x * b.vx + s.y * b.vy + s.z * b.vz, s.x * b.ux + s.y * b.uy + s.z * b.uz);
        Basis at = b.rotated(angle);
        double cx = x, cy = y, cz = z;
        double arc = Math.toRadians(m.arcDegrees());
        double r = m.radius(), t = m.length();
        int segs = q.scaleMeshDetail(28, 14);
        // the short streak: echoes trailing back along the heading (the side axis points along it)
        for (int k = 3; k >= 1; k--) {
            double back = 0.45 * k;
            CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.WIND_SOFT),
                    cx - s.x * back, cy - s.y * back, cz - s.z * back, at, r * (1 - 0.05 * k), t * (1 - 0.18 * k), arc,
                    0.35, segs, 0.62f, 0.82f, 1.0f, 0.55f * fade / k);
        }
        // glow halo, then the blue body and the white core
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.GLOW), cx, cy, cz, at, r * 1.06, t * 2.4,
                arc * 1.04, 0.35, segs, 0.45f, 0.72f, 1.0f, 0.5f * fade);
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.BODY), cx, cy, cz, at, r * 1.02, t * 1.15,
                arc, 0.35, segs, 0.55f, 0.80f, 1.0f, 1.0f * fade);
        CrescentMesh.build(VfxDrawQueue.sink(VfxTextures.CRESCENT, Style.BODY), cx, cy, cz, at, r, t * 0.6, arc,
                0.35, segs, 0.97f, 0.99f, 1.0f, 1.0f * fade);
    }

    // ---------------------------------------------------------------- FLASH: a puff of air

    private static void puff(VfxSpec.Mesh m, double x, double y, double z, double time, float life, float a, long seed,
                             View view, float[] c) {
        float f = Math.max(0, Math.min(1, life));
        double r = m.radius() * (0.45 + 0.7 * Math.sqrt(f));
        float fade = (1 - f) * (1 - f * 0.5f);
        double roll = (seed % 628) / 100.0 - f * 2.5;
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.WIND_SWIRL, Style.WIND), view, x, y, z, r, roll, 0, 0, 1, 1,
                c[0], c[1], c[2], a * fade);
        Billboards.quad(VfxDrawQueue.sink(VfxTextures.WIND_SWIRL, Style.WIND_SOFT), view, x, y, z, r * 1.35, -roll * 0.7 + 1.3,
                0, 0, 1, 1, c[0], c[1], c[2], 0.6f * a * fade);
    }

    // ---------------------------------------------------------------- WALL: a curtain of wind

    private static void wall(VfxSpec.Mesh m, double x, double y, double z, double time, float a, VfxQuality q, float[] c) {
        Vec3 normal = new Vec3(m.axis().x, 0, m.axis().z);
        if (normal.lengthSqr() < 1e-6) normal = new Vec3(0, 0, 1);
        normal = normal.normalize();
        double ax = -normal.z, az = normal.x;
        double half = m.radius();
        int n = Math.max(3, q.scaleMeshDetail((int) Math.ceil(half * 3), 3) + 1);
        double[] pts = new double[n * 3];
        double[] h = new double[n];
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1) * 2 - 1;
            pts[i * 3] = x + ax * half * f;
            pts[i * 3 + 1] = y;
            pts[i * 3 + 2] = z + az * half * f;
            h[i] = m.length() * (1.0 - Math.pow(Math.abs(f), 4));
        }
        CurtainMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_BAND, Style.WIND), pts, h, n, false, 0, 1, 0,
                (float) (time * 0.8), 0.5f, 0f, 1f, 0.1f, 0.6, c[0], c[1], c[2], 0.9f * a);
    }

    // ---------------------------------------------------------------- POOL: a solid board slab

    /**
     * A crisp, opaque board: a thin slab lying flat at the origin along {@code axis} (the nose), half-length
     * {@code radius}, half-width {@code length} (0.3 when unset), 0.07 thick, pale blue-white, with a brighter
     * rim and a swirl of lighter streaks turning on its top.
     */
    /** A round dark patch on the ground under a solid air body (the scooter ball's cast shadow). */
    private static void shadow(VfxSpec.Mesh m, double x, double y, double z, float a) {
        double r = Math.max(0.2, m.radius());
        var sink = VfxDrawQueue.sink(VfxTextures.DECAL_WET, Style.DECAL);
        float al = Math.min(1f, 0.6f * a);
        double yy = y + 0.02;
        sink.vertex(x - r, yy, z - r, 0f, 0f, SHADOW[0], SHADOW[1], SHADOW[2], al);
        sink.vertex(x - r, yy, z + r, 0f, 1f, SHADOW[0], SHADOW[1], SHADOW[2], al);
        sink.vertex(x + r, yy, z + r, 1f, 1f, SHADOW[0], SHADOW[1], SHADOW[2], al);
        sink.vertex(x + r, yy, z - r, 1f, 0f, SHADOW[0], SHADOW[1], SHADOW[2], al);
    }

    private static void slab(VfxSpec.Mesh m, double x, double y, double z, double time, float a, float[] c) {
        double fx = m.axis().x, fz = m.axis().z;
        double fl = Math.sqrt(fx * fx + fz * fz);
        if (fl < 1e-6) { fx = 0; fz = 1; } else { fx /= fl; fz /= fl; }
        double sx = -fz, sz = fx;
        double hl = Math.max(0.2, m.radius());
        double hw = m.length() > 0f ? m.length() : 0.3;
        double top = y + 0.035, bot = y - 0.035;
        float u = (float) (time * 0.4);
        var sink = VfxDrawQueue.sink(VfxTextures.NOISE_FLAME, Style.LIQUID);
        quad(sink, x, z, fx, fz, sx, sz, hl, hw, top, u, 0f, 1.2f, 0.80f, 0.90f, 1.0f, a);
        quad(sink, x, z, fx, fz, sx, sz, hl, hw, bot, u, 0f, 1.2f, 0.62f, 0.78f, 0.95f, a);
        // the rim: a bright thin frame round the top
        double in = 0.09;
        quad(sink, x + fx * (hl - in / 2), z + fz * (hl - in / 2), fx, fz, sx, sz, in / 2, hw, top + 0.004, 0f, 0f, 1f, 1f, 1f, 1f, a);
        quad(sink, x - fx * (hl - in / 2), z - fz * (hl - in / 2), fx, fz, sx, sz, in / 2, hw, top + 0.004, 0f, 0f, 1f, 1f, 1f, 1f, a);
        quad(sink, x + sx * (hw - in / 2), z + sz * (hw - in / 2), fx, fz, sx, sz, hl, in / 2, top + 0.004, 0f, 0f, 1f, 1f, 1f, 1f, a);
        quad(sink, x - sx * (hw - in / 2), z - sz * (hw - in / 2), fx, fz, sx, sz, hl, in / 2, top + 0.004, 0f, 0f, 1f, 1f, 1f, 1f, a);
        // the swirl: two lighter bands turning across the top
        quad(VfxDrawQueue.sink(VfxTextures.WIND_BAND, Style.WIND), x, z, fx, fz, sx, sz, hl * 0.85, hw * 0.8, top + 0.008,
                u * 2f, 0f, 1f, 0.95f, 0.98f, 1.0f, 0.8f * a);
    }

    private static void quad(com.avatarbending.primitive.vfx.MeshSink sink, double x, double z, double fx, double fz,
                             double sx, double sz, double hl, double hw, double y, float u0, float v0, float tiles,
                             float r, float g, float b, float a) {
        sink.vertex(x - fx * hl - sx * hw, y, z - fz * hl - sz * hw, u0, v0, r, g, b, a);
        sink.vertex(x + fx * hl - sx * hw, y, z + fz * hl - sz * hw, u0 + tiles, v0, r, g, b, a);
        sink.vertex(x + fx * hl + sx * hw, y, z + fz * hl + sz * hw, u0 + tiles, v0 + tiles, r, g, b, a);
        sink.vertex(x - fx * hl + sx * hw, y, z - fz * hl + sz * hw, u0, v0 + tiles, r, g, b, a);
    }
}
