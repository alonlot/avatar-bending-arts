package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.vfx.BoltPaths;
import com.avatarbending.primitive.vfx.Flicker;
import com.avatarbending.primitive.vfx.StripMesh;
import com.avatarbending.primitive.vfx.View;
import com.avatarbending.vfx.VfxConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fire whips, blade arcs, water arcs, air currents: continuous ribbons along a spline (master spec
 * section 6, Layer 2). VFX engine upgrade: they are TEXTURED now - a tileable flame strip scrolled
 * along the ribbon over time, with soft edges from the texture, a cel-shaped body layer and a
 * narrower white-hot core layer, both depth-tested (hidden by walls) and never writing depth. A
 * ribbon in the LIGHTNING ramp is drawn as an electric strand instead: its centre line is
 * re-jagged every two ticks and drawn as a coloured glow with a thin white core.
 *
 * <p>Geometry comes from {@link RibbonTrail#prepare} (spline, taper, ramp colours); the strip
 * itself from the pure {@link StripMesh}. Each ribbon is its own run of independent quads in the
 * {@link VfxDrawQueue}, so two ribbons can never be bridged (amendment E still holds).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class RibbonRenderer {

    private static final List<RibbonTrail> ACTIVE = new CopyOnWriteArrayList<>();
    private static final int SEGMENTS_BASE = 24;

    private RibbonRenderer() {}

    /** Spawns a one-shot ribbon from its spec (from {@code ClientVfxHandler}). */
    public static void spawn(VfxSpec.Ribbon ribbon) {
        ACTIVE.add(new RibbonTrail(ribbon));
    }

    /** Adds a sustained effect's held ribbon; the effect releases it later. */
    public static void add(RibbonTrail trail) {
        ACTIVE.add(trail);
    }

    /** Removes a ribbon at once, without a fade (level change / logout). */
    public static void discard(RibbonTrail trail) {
        ACTIVE.remove(trail);
    }

    /** Drops every ribbon (level change / logout). */
    public static void clearAll() {
        ACTIVE.clear();
    }

    /** Ages ribbons on the 20 Hz client tick (I-1: never per frame). */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ACTIVE.isEmpty()) return;
        for (RibbonTrail trail : ACTIVE) trail.tick();
        ACTIVE.removeIf(RibbonTrail::isDead);
    }

    /** Queues every live ribbon for this frame (called by {@link VfxFrame}). */
    static void render(float partialTick) {
        if (ACTIVE.isEmpty()) return;
        int segments = VfxConfig.get().scaleRibbonSegments(SEGMENTS_BASE);
        View view = VfxDrawQueue.view();
        double time = MeshEffects.time(partialTick);
        for (RibbonTrail trail : ACTIVE) {
            if (!trail.prepare(segments, partialTick)) continue;
            if (WindPainter.handles(trail.rampKind)) {
                renderWind(trail, segments, partialTick, view, time);
            } else if (MeshPainter.isElectric(trail.rampKind)) {
                renderBolt(trail, segments, partialTick, view, time);
            } else if (MeshPainter.isMolten(trail.rampKind)) {
                renderLava(trail, segments, partialTick, view, time);
            } else if (MeshPainter.isLiquid(trail.rampKind)) {
                renderWater(trail, segments, partialTick, view, time, false);
            } else if (trail.rampKind == VfxRamp.SWAMP) {
                renderVine(trail, segments, partialTick, view, time);
            } else if (trail.rampKind == VfxRamp.ICE) {
                renderWater(trail, segments, partialTick, view, time, true);
            } else if (trail.rampKind == VfxRamp.VAPOR) {
                renderMist(trail, segments, partialTick, view, time);
            } else {
                VfxDrawQueue.flatScope(trail.rampKind.flat());
                try { renderFlame(trail, segments, partialTick, view, time); } finally { VfxDrawQueue.flatScope(false); }
            }
        }
    }

    private static float lifeAlpha(RibbonTrail trail, float partialTick) {
        float lifeFraction = trail.lifeFraction(partialTick);
        return (float) Math.sin(Math.PI * (1.0 - lifeFraction) + 1e-4); // fades in, then out
    }

    /** Flat fire draws every layer opaque, so its ribbons are cut to this share of the old (additive, faint-edged)
     *  width: the visible shape stays about a block across, like the show's, instead of the full ribbon width. */
    static final double FLAT_WIDTH = 0.27;

    private static void renderFlame(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float[] colors = trail.colors();
        float life = lifeAlpha(trail, partialTick);
        double widthK = trail.rampKind.flat() ? FLAT_WIDTH : 1.0;
        double[] pts = new double[n * 3];
        System.arraycopy(centers, 0, pts, 0, n * 3);
        double[] hw = new double[n];
        float[] alpha = new float[n];
        float r = 0, g = 0, b = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            double flick = 1.0 + 0.12 * Flicker.flicker(time * 6 + t * 4, trail.seed);
            hw[i] = halfWidths[i] * 2.0 * flick * widthK;
            alpha[i] = colors[i * 4 + 3] * (float) Math.sin(Math.PI * t + 1e-4);
            r += colors[i * 4];
            g += colors[i * 4 + 1];
            b += colors[i * 4 + 2];
        }
        r /= n;
        g /= n;
        b /= n;
        float scroll = (float) (-time * 2.2 + (trail.seed & 255) / 64.0);
        float a = life * Math.min(1.5f, trail.brightness);
        VfxTextures.Palette pal = VfxTextures.palette(trail.rampKind);
        // Body in the ramp's own orange (the ramp table's average tints it slightly toward its life).
        float[] body = pal.body();
        if (trail.rampKind.flat()) {
            // The darker rim (#af2809 for fire, #5191ba for blue fire): a wider strip under the body, so it shows as an edge.
            float[] rimTone = pal.rim();
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.BODY), view, pts, scaled(hw, 1.4), alpha, n,
                    scroll, 0.55f, rimTone[0], rimTone[1], rimTone[2], Math.min(1f, a));
        }
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.BODY), view, pts, hw, alpha, n,
                scroll, 0.55f, trail.rampKind.flat() ? body[0] : (body[0] * 2 + r) / 3, trail.rampKind.flat() ? body[1] : (body[1] * 2 + g) / 3,
                trail.rampKind.flat() ? body[2] : (body[2] * 2 + b) / 3, Math.min(1f, a));
        for (int i = 0; i < n; i++) hw[i] *= 0.35;
        float[] hot = pal.hot();
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.GLOW), view, pts, hw, alpha, n,
                scroll * 1.4f + 0.37f, 0.7f, hot[0], hot[1], hot[2], Math.min(1f, a * 0.5f));
        // Flat fire is a hard-edged cel shape (fight feel 1.7): no extra soft bloom halo around it.
        if (trail.rampKind.flat()) return;
        // Extra halo for the bloom only.
        for (int i = 0; i < n; i++) hw[i] *= 4.0;
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.GLOW_ONLY), view, pts, hw, alpha, n,
                scroll, 0.4f, r, g, b, Math.min(1f, a * 0.3f));
    }

    /**
     * Water and ice (the water look pass): the water texture scrolled along the ribbon, three
     * layers - a lacy foam edge a little wider than the body, the body itself in the ramp's blue
     * with its current lines, and a narrow bright core. Liquid is drawn LIQUID (it covers what is
     * behind it, keeps its colour and never blooms: water is not a light); ice is a paler, crisper
     * body with a thin additive glint line on top, the only part that blooms.
     */
    private static void renderWater(RibbonTrail trail, int segments, float partialTick, View view, double time,
                                    boolean ice) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float life = lifeAlpha(trail, partialTick);
        double[] pts = new double[n * 3];
        System.arraycopy(centers, 0, pts, 0, n * 3);
        double[] hw = new double[n];
        float[] alpha = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            double wave = 1.0 + 0.1 * Flicker.flicker(time * 4 + t * 5, trail.seed);
            hw[i] = halfWidths[i] * 2.0 * wave;
            // Full through the middle, thin at the very ends (the ramp's own alpha is for particles).
            alpha[i] = (float) Math.min(1.0, Math.sin(Math.PI * t + 1e-4) * 2.2);
        }
        float scroll = (float) (-time * 1.7 + (trail.seed & 255) / 64.0);
        float a = Math.min(1f, life * Math.min(1.5f, trail.brightness) * 1.15f);
        VfxTextures.Palette pal = VfxTextures.palette(trail.rampKind);
        float[] body = ice ? new float[] {0.80f, 0.94f, 1.0f} : lift(pal.body(), 1.35f);
        float[] core = ice ? new float[] {1f, 1f, 1f} : lift(pal.hot(), 1.25f);
        VfxDrawQueue.Style style = ice ? Style.BODY : Style.LIQUID;
        // Foam edge: wider than the body, scrolling faster.
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FOAM, ice ? Style.SOFT : Style.LIQUID), view, pts,
                scaled(hw, 1.15), alpha, n, scroll * 1.5f + 0.2f, 0.7f, 0.95f, 0.98f, 1f, Math.min(1f, a * (ice ? 0.8f : 0.85f)));
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, style), view, pts, hw, alpha, n,
                scroll, 0.5f, body[0], body[1], body[2], a);
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, style), view, pts, scaled(hw, 0.42), alpha, n,
                scroll * 1.7f + 0.37f, 0.8f, core[0], core[1], core[2], Math.min(1f, a * 0.95f));
        if (ice) {
            // A thin cold glint down the middle: the only bloom a stream of ice has.
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, Style.GLOW), view, pts, scaled(hw, 0.42 * 0.55), alpha, n,
                    scroll * 2.2f, 1f, 0.8f, 0.95f, 1f, Math.min(1f, a * 0.5f));
        }
    }


    /**
     * Lavabending: a thick, viscous stream of molten rock, not a flame and not an electric strand. A dark
     * rim a little wider than the body, the heavy body in the ramp's orange with its texture crawling
     * slowly along the ribbon, a narrow yellow-white core and a halo for the bloom. A crust ribbon
     * (cooling lava) is the covering body only, in its own charcoal and grey, and never glows.
     */
    private static void renderLava(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float life = lifeAlpha(trail, partialTick);
        boolean crust = trail.rampKind == VfxRamp.LAVA_CRUST;
        double[] pts = new double[n * 3];
        System.arraycopy(centers, 0, pts, 0, n * 3);
        double[] hw = new double[n];
        float[] alpha = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            double sag = 1.0 + 0.08 * Flicker.flicker(time * 2.0 + t * 3.0, trail.seed);
            hw[i] = halfWidths[i] * 2.2 * sag;
            alpha[i] = (float) Math.min(1.0, Math.sin(Math.PI * t + 1e-4) * 2.0);
        }
        float scroll = (float) (-time * 0.8 + (trail.seed & 255) / 64.0);
        float a = Math.min(1f, life * Math.min(1.5f, trail.brightness));
        VfxTextures.Palette pal = VfxTextures.palette(trail.rampKind);
        float[] body = pal.body(), rim = pal.rim(), hot = pal.hot();
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, crust ? Style.LIQUID : Style.SOFT), view, pts,
                scaled(hw, 1.22), alpha, n, scroll * 0.7f + 0.2f, 0.5f, rim[0], rim[1], rim[2], Math.min(1f, a * 0.9f));
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, crust ? Style.LIQUID : Style.BODY), view, pts, hw,
                alpha, n, scroll, 0.5f, body[0], body[1], body[2], a);
        if (crust) return;
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, Style.GLOW), view, pts, scaled(hw, 0.4), alpha, n,
                scroll * 1.5f + 0.37f, 0.8f, hot[0], hot[1], hot[2], Math.min(1f, a * 0.6f));
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, Style.GLOW_ONLY), view, pts, scaled(hw, 2.4), alpha, n,
                scroll, 0.4f, body[0], body[1], body[2], Math.min(1f, a * 0.35f));
    }

    /**
     * Plantbending vines: an opaque, matte, dark moss strand (no bloom, no additive glow): a dark body
     * in the ramp's own green with a thin lighter-moss band down the middle for a rope-like twist.
     */
    private static void renderVine(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] pts = new double[n * 3];
        System.arraycopy(trail.centers(), 0, pts, 0, n * 3);
        double[] halfWidths = trail.halfWidths();
        double[] hw = new double[n];
        float[] alpha = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            hw[i] = halfWidths[i] * 1.5;
            alpha[i] = (float) Math.min(1.0, Math.sin(Math.PI * t + 1e-4) * 3.0);
        }
        float a = Math.min(1f, lifeAlpha(trail, partialTick) * 1.6f);
        float k = Math.min(1f, trail.brightness);
        float[] dark = trail.ramp.sample(0.55f);
        float[] light = trail.ramp.sample(0.12f);
        float scroll = (float) (trail.seed & 255) / 64f;
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, Style.LIQUID), view, pts, hw, alpha, n,
                scroll, 0.3f, dark[0] * k, dark[1] * k, dark[2] * k, a);
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_WATER, Style.LIQUID), view, pts, scaled(hw, 0.4), alpha, n,
                scroll + 0.4f, 0.3f, light[0] * k, light[1] * k, light[2] * k, a * 0.8f);
    }

    private static double[] scaled(double[] hw, double k) {
        double[] out = new double[hw.length];
        for (int i = 0; i < hw.length; i++) out[i] = hw[i] * k;
        return out;
    }

    /** Mist: a wide, soft, slow ribbon of the ramp's grey-white. */
    private static void renderMist(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float life = lifeAlpha(trail, partialTick);
        double[] pts = new double[n * 3];
        System.arraycopy(centers, 0, pts, 0, n * 3);
        double[] hw = new double[n];
        float[] alpha = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            hw[i] = halfWidths[i] * 3.2;
            alpha[i] = (float) Math.sin(Math.PI * t + 1e-4);
        }
        float scroll = (float) (-time * 0.8 + (trail.seed & 255) / 64.0);
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FOAM, Style.SOFT), view, pts, hw, alpha, n,
                scroll, 0.6f, 0.92f, 0.95f, 1f, Math.min(1f, life * 0.8f));
    }

    private static float[] lift(float[] c, float k) {
        return new float[] {Math.min(1f, c[0] * k), Math.min(1f, c[1] * k), Math.min(1f, c[2] * k)};
    }

    /**
     * Air (AirLook): a band of parallel wind lines (the wind_strip texture), flowing from the
     * ribbon's FIRST point to its LAST, in the WIND style: no hot core, no bloom halo.
     */
    /** CONSTANT: a billow / grey ribbon at least this half-width (blocks) is drawn as a solid band; thinner ones stay edge lines. */
    private static final double SOLID_MIN_HALF_WIDTH = 0.14;

    private static void renderWind(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float[] colors = trail.colors();
        float life = lifeAlpha(trail, partialTick);
        double[] pts = new double[n * 3];
        System.arraycopy(centers, 0, pts, 0, n * 3);
        double[] hw = new double[n];
        float[] alpha = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            hw[i] = halfWidths[i] * 2.0;
            alpha[i] = Math.min(1f, colors[i * 4 + 3] * 1.6f) * (float) Math.sin(Math.PI * t + 1e-4);
        }
        float scroll = (float) (-time * 2.6 + (trail.seed & 255) / 64.0);
        float a = Math.min(1f, life * trail.brightness);
        float[] c = WindPainter.tint(trail.rampKind);
        double maxHalf = 0;
        for (int i = 0; i < n; i++) maxHalf = Math.max(maxHalf, halfWidths[i]);
        if ((trail.rampKind == VfxRamp.AIR_BILLOW || trail.rampKind == VfxRamp.AIR_GREY || trail.rampKind == VfxRamp.AIR_CYAN
                || trail.rampKind == VfxRamp.AIR_SAND || trail.rampKind == VfxRamp.AIR_LENS || trail.rampKind == VfxRamp.AIR_BEIGE)
                && (maxHalf >= SOLID_MIN_HALF_WIDTH || trail.rampKind == VfxRamp.AIR_LENS)) {
            // a broad billow / grey ribbon is a FILLED band (the show's cel-shaded gust body), not parallel wind lines
            StripMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_FILL, Style.WIND), view, pts, hw, alpha, n,
                    scroll * 0.25f, 0.2f, c[0], c[1], c[2], a);
            return;
        }
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_STRIP, Style.WIND), view, pts, hw, alpha, n,
                scroll, 0.45f, c[0], c[1], c[2], a);
        for (int i = 0; i < n; i++) hw[i] *= 0.55;
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.WIND_STRIP, Style.WIND_SOFT), view, pts, hw, alpha, n,
                scroll * 1.5f + 0.37f, 0.6f, c[0], c[1], c[2], a * 0.6f);
    }

    private static void renderBolt(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float life = lifeAlpha(trail, partialTick);
        // Re-jag the spline's centre line every two ticks: the bolt crackles along its own path.
        SplittableRandom rng = new SplittableRandom(trail.seed * 977 + (long) Math.floor(time * 10.0));
        double[] pts = new double[n * 3];
        double maxW = 0;
        for (int i = 0; i < n; i++) maxW = Math.max(maxW, halfWidths[i]);
        for (int i = 0; i < n; i++) {
            double env = (i == 0 || i == n - 1) ? 0 : 1;
            double j = maxW * 1.6 * env;
            pts[i * 3] = centers[i * 3] + (rng.nextDouble() * 2 - 1) * j;
            pts[i * 3 + 1] = centers[i * 3 + 1] + (rng.nextDouble() * 2 - 1) * j;
            pts[i * 3 + 2] = centers[i * 3 + 2] + (rng.nextDouble() * 2 - 1) * j;
        }
        List<BoltPaths.Channel> channels = new ArrayList<>();
        channels.add(new BoltPaths.Channel(pts, n, 1f, 0));
        MeshPainter.paintChannels(channels, Math.max(0.03, maxW * 0.8), Math.min(1f, life * trail.brightness * 0.5f),
                view, VfxTextures.palette(trail.rampKind));
    }
}
