package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.air.AirRipple;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * The directional air-ripple cue (Air spec line 98): when the server senses an unseen threat, a few
 * soft, pale-blue arcs swell outward around the crosshair on the side it comes from and fade like
 * rings on water. A mob reads as a broad push; a projectile as a sharper, whiter front with a small
 * inward-pointing chevron ("incoming"). Each arc is a gradient strip (transparent edges, bright
 * centre line, fading towards its tips) over a faint dark halo so it stays readable on snow and
 * bright sky. The shape is the pure {@link AirRipple}; this class only draws it.
 *
 * <p>Bounded queue; ages advance on {@link TickEvent.ClientTickEvent} (20 Hz, paused with the game)
 * and are interpolated with the partial tick, never counted in frames.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class HypersensitivityHud {
    public static final int MAX_CUES = 8;

    private static final int MOB_RGB = 0xDDF3FF;
    private static final int PROJECTILE_RGB = 0xFFFFFF;
    private static final int HALO_RGB = 0x08121C;
    private static final float HALO_ALPHA = 0.45f;
    private static final float SEGMENT_DEGREES = 2f;

    private static final class Cue {
        final float yaw;
        final float intensity;
        final boolean projectile;
        int age;

        Cue(float yaw, float intensity, boolean projectile) {
            this.yaw = yaw;
            this.intensity = intensity;
            this.projectile = projectile;
        }
    }

    private static final Deque<Cue> CUES = new ArrayDeque<>();

    private HypersensitivityHud() {}

    /** Called by the cue packet on the client thread. Values are already bounded by the decoder. */
    public static void push(float relativeYaw, float intensity, boolean projectile) {
        if (CUES.size() >= MAX_CUES) CUES.removeFirst();
        CUES.addLast(new Cue(relativeYaw, intensity, projectile));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { CUES.clear(); return; }
        if (mc.isPaused()) return;
        for (Iterator<Cue> it = CUES.iterator(); it.hasNext(); ) {
            Cue cue = it.next();
            if (++cue.age >= AirRipple.LIFETIME_TICKS) it.remove();
        }
    }

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        if (CUES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        float cx = width / 2f;
        float cy = height / 2f;
        VertexConsumer vc = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        for (Cue cue : CUES) {
            float age = cue.age + partialTick;
            int rgb = cue.projectile ? PROJECTILE_RGB : MOB_RGB;
            for (int wave = AirRipple.WAVES - 1; wave >= 0; wave--) {
                float p = AirRipple.progress(wave, age);
                float a = AirRipple.alpha(p, cue.intensity, wave);
                if (a <= 0.004f) continue;
                float r = AirRipple.radius(p);
                float half = AirRipple.halfWidthDegrees(p, cue.projectile);
                float t = AirRipple.thickness(p, cue.projectile);
                // Dark halo first (wider, faint), then the bright front on top.
                arc(vc, pose, cx, cy, cue.yaw, half + 3f, r, t + 2.5f, HALO_RGB, a * HALO_ALPHA);
                arc(vc, pose, cx, cy, cue.yaw, half, r, t, rgb, a);
                if (cue.projectile && wave == 0) chevron(vc, pose, cx, cy, cue.yaw, r + t + 3f, rgb, a);
            }
        }
        graphics.flush();
    };

    /**
     * One front: a strip from {@code r - t} to {@code r + t} centred on {@code yaw}, transparent at
     * both radial edges and bright on the centre line, fading to nothing towards its angular tips.
     */
    private static void arc(VertexConsumer vc, Matrix4f pose, float cx, float cy, float yaw,
                            float half, float r, float t, int rgb, float alpha) {
        int segments = Math.max(2, (int) Math.ceil(2f * half / SEGMENT_DEGREES));
        float step = 2f * half / segments;
        float inner = Math.max(0f, r - t);
        float outer = r + t;
        float core = t * AirRipple.CORE_FRACTION;
        for (int s = 0; s < segments; s++) {
            float o0 = -half + s * step;
            float o1 = o0 + step;
            float a0 = alpha * AirRipple.edgeFalloff(o0, half);
            float a1 = alpha * AirRipple.edgeFalloff(o1, half);
            float y0 = yaw + o0;
            float y1 = yaw + o1;
            // Feathered outer edge (clear) in to the bright core.
            quad(vc, pose, cx, cy, y0, y1, outer, r + core, rgb, 0f, 0f, a0, a1);
            // The bright core band.
            quad(vc, pose, cx, cy, y0, y1, r + core, r - core, rgb, a0, a1, a0, a1);
            // The bright core out to the feathered inner edge (clear).
            quad(vc, pose, cx, cy, y0, y1, r - core, inner, rgb, a0, a1, 0f, 0f);
        }
    }

    /**
     * A ring-segment quad between angles y0 < y1 and radii far > near, wound like
     * {@link GuiGraphics#fill}: far@y0, near@y0, near@y1, far@y1.
     */
    private static void quad(VertexConsumer vc, Matrix4f pose, float cx, float cy, float y0, float y1,
                             float far, float near, int rgb,
                             float farA0, float farA1, float nearA0, float nearA1) {
        vertex(vc, pose, cx + AirRipple.screenX(y0, far), cy + AirRipple.screenY(y0, far), rgb, farA0);
        vertex(vc, pose, cx + AirRipple.screenX(y0, near), cy + AirRipple.screenY(y0, near), rgb, nearA0);
        vertex(vc, pose, cx + AirRipple.screenX(y1, near), cy + AirRipple.screenY(y1, near), rgb, nearA1);
        vertex(vc, pose, cx + AirRipple.screenX(y1, far), cy + AirRipple.screenY(y1, far), rgb, farA1);
    }

    /** A small solid arrowhead just outside the front, its tip pointing at the crosshair. */
    private static void chevron(VertexConsumer vc, Matrix4f pose, float cx, float cy, float yaw,
                                float tipRadius, int rgb, float alpha) {
        float baseRadius = tipRadius + 7f;
        float spread = (float) Math.toDegrees(4.5f / baseRadius);
        float x0 = cx + AirRipple.screenX(yaw - spread, baseRadius), y0 = cy + AirRipple.screenY(yaw - spread, baseRadius);
        float x1 = cx + AirRipple.screenX(yaw, tipRadius), y1 = cy + AirRipple.screenY(yaw, tipRadius);
        float x2 = cx + AirRipple.screenX(yaw + spread, baseRadius), y2 = cy + AirRipple.screenY(yaw + spread, baseRadius);
        float xm = cx + AirRipple.screenX(yaw, baseRadius - 2.5f), ym = cy + AirRipple.screenY(yaw, baseRadius - 2.5f);
        // Tip, base-right, notch, base-left: the quad splits into the two non-overlapping halves of
        // the arrowhead (tip/base-right/notch and notch/base-left/tip), same winding as the arcs.
        vertex(vc, pose, x1, y1, rgb, alpha);
        vertex(vc, pose, x2, y2, rgb, alpha);
        vertex(vc, pose, xm, ym, rgb, alpha * 0.6f);
        vertex(vc, pose, x0, y0, rgb, alpha);
    }

    private static void vertex(VertexConsumer vc, Matrix4f pose, float x, float y, int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        vc.vertex(pose, x, y, 0f).color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a).endVertex();
    }
}
