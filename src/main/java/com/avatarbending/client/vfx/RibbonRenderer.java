package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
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
            } else {
                renderFlame(trail, segments, partialTick, view, time);
            }
        }
    }

    private static float lifeAlpha(RibbonTrail trail, float partialTick) {
        float lifeFraction = trail.lifeFraction(partialTick);
        return (float) Math.sin(Math.PI * (1.0 - lifeFraction) + 1e-4); // fades in, then out
    }

    private static void renderFlame(RibbonTrail trail, int segments, float partialTick, View view, double time) {
        int n = segments + 1;
        double[] centers = trail.centers();
        double[] halfWidths = trail.halfWidths();
        float[] colors = trail.colors();
        float life = lifeAlpha(trail, partialTick);
        double[] pts = new double[n * 3];
        System.arraycopy(centers, 0, pts, 0, n * 3);
        double[] hw = new double[n];
        float[] alpha = new float[n];
        float r = 0, g = 0, b = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) segments;
            double flick = 1.0 + 0.12 * Flicker.flicker(time * 6 + t * 4, trail.seed);
            hw[i] = halfWidths[i] * 2.0 * flick;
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
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.BODY), view, pts, hw, alpha, n,
                scroll, 0.55f, (body[0] * 2 + r) / 3, (body[1] * 2 + g) / 3, (body[2] * 2 + b) / 3, Math.min(1f, a));
        for (int i = 0; i < n; i++) hw[i] *= 0.35;
        float[] hot = pal.hot();
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.GLOW), view, pts, hw, alpha, n,
                scroll * 1.4f + 0.37f, 0.7f, hot[0], hot[1], hot[2], Math.min(1f, a * 0.5f));
        // Extra halo for the bloom only.
        for (int i = 0; i < n; i++) hw[i] *= 4.0;
        StripMesh.build(VfxDrawQueue.sink(VfxTextures.STRIP_FLAME, Style.GLOW_ONLY), view, pts, hw, alpha, n,
                scroll, 0.4f, r, g, b, Math.min(1f, a * 0.3f));
    }

    /**
     * Air (AirLook): a band of parallel wind lines (the wind_strip texture), flowing from the
     * ribbon's FIRST point to its LAST, in the WIND style: no hot core, no bloom halo.
     */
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
