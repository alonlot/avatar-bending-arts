package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.core.earth.SeismicOverlayModel;
import com.avatarbending.core.earth.SeismicOverlayStyle;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Everything the seismic overlay draws (earth spec #12: "an overlay marking entities, blocks and
 * cavities through walls and dust"), in ONE class so a later VFX pass can re-skin it. Shader-free:
 * vanilla's position-colour and lines shaders with the no-depth types of
 * {@link SeismicRenderTypes}, so everything shows through walls and floors.
 *
 * <ul>
 *   <li><b>Rings</b> - while the sense is on, bands of vibration sweep out across the ground from
 *       the bender's feet, one every second, easing out to the sense's reach and fading as they
 *       spread (boots: short rings; sand: ochre rings).</li>
 *   <li><b>Creatures</b> - a felt creature the client knows is drawn as its own live, animated
 *       body in one glowing colour (a soft halo, then the body), through any wall; colour by kind
 *       (red hostile, green passive, pale blue player). Each ring flares the body as it passes. A
 *       creature the client cannot see at all (or a fuzzy sand blob) is a pulsing box.</li>
 *   <li><b>Heartbeat</b> - the subject of a truth-seeing read beats pink at the read heart rate.</li>
 *   <li><b>Cells</b> - cavity cells are translucent deep-blue cubes with edges; metal is a grey-white
 *       wire cube.</li>
 * </ul>
 * Pulses run on the 20 Hz client tick counter plus partial ticks, never on frames.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class SeismicOverlayRenderer {
    private static final int RING_SEGMENTS = 72;
    private static final float HALO_SCALE = 1.1f;
    private static final int FULL_BRIGHT = 0xF000F0;

    private static boolean reported;

    private SeismicOverlayRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        SeismicOverlayModel model = ClientSeismicState.model();
        List<SeismicMarker> markers = model.markers();
        if (!model.active() && markers.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;

        float partial = event.getPartialTick();
        int ticks = ClientSeismicState.ticks();
        Vec3 cam = event.getCamera().getPosition();
        Vec3 feet = new Vec3(Mth.lerp(partial, player.xo, player.getX()), Mth.lerp(partial, player.yo, player.getY()),
                Mth.lerp(partial, player.zo, player.getZ()));
        float breath = SeismicOverlayStyle.alpha(ticks, partial);
        SeismicFidelity fidelity = model.fidelity();
        float reach = SeismicOverlayStyle.ringReach(fidelity);
        float[] rings = model.active()
                ? SeismicOverlayStyle.ringRadii(ClientSeismicState.ticksOn() - SeismicOverlayStyle.REVEAL_TOGGLE_TICKS, partial, reach) : new float[0];

        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        try {
            // 1. rings and cells (flat fills)
            VertexConsumer fill = buffers.getBuffer(SeismicRenderTypes.fill());
            float[] ringRgb = SeismicOverlayStyle.ringRgb(fidelity);
            for (SeismicMarker m : markers) {
                if (m.kind() != SeismicMarker.CAVITY || !m.finite()) continue;
                float[] c = SeismicOverlayStyle.rgb(m.kind());
                cube(pose, fill, SeismicOverlayStyle.bounds(m), c, 0.4f + 0.3f * breath);
            }
            buffers.endBatch(SeismicRenderTypes.fill());

            // 1b. ground rings, the stomp's shock ring and the heartbeat ripples: depth-tested, so the
            // caster's own body and the walls cover them like painted ground
            VertexConsumer ground = buffers.getBuffer(SeismicRenderTypes.fillDepth());
            float gy = (float) feet.y + 0.06f;
            for (float r : rings) {
                if (r < 0.9f) continue;
                ring(pose, ground, feet.x, gy, feet.z, r, SeismicOverlayStyle.ringWidth(r), ringRgb,
                        SeismicOverlayStyle.ringAlpha(r, reach));
            }
            float stompAge = ClientSeismicState.stompAge(partial);
            if (stompAge >= 0f && stompAge < SeismicOverlayStyle.STOMP_RING_TICKS) {
                Vec3 o = ClientSeismicState.stompOrigin();
                float r = SeismicOverlayStyle.stompRingRadius(stompAge, ClientSeismicState.stompReach());
                float a = SeismicOverlayStyle.stompRingAlpha(stompAge);
                ring(pose, ground, o.x, o.y + 0.07, o.z, r, Math.max(0.9f, 0.35f * r), ringRgb, 0.55f * a);
                ring(pose, ground, o.x, o.y + 0.08, o.z, r, Math.max(0.35f, 0.12f * r), new float[]{1f, 0.95f, 0.8f}, a);
            }
            for (SeismicMarker m : markers) {
                if (m.kind() == SeismicMarker.HEART && m.finite()) {
                    heartbeatGround(pose, ground, feet, m, model.heartBpm(), ticks, partial);
                }
            }
            buffers.endBatch(SeismicRenderTypes.fillDepth());

            // 2. creatures the client knows: their own bodies, flat and glowing, through walls
            SilhouetteBuffers bodies = new SilhouetteBuffers(buffers.getBuffer(SeismicRenderTypes.silhouette()));
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            boolean[] drawnBody = new boolean[markers.size()];
            java.util.Set<Integer> heard = new java.util.HashSet<>();
            for (SeismicMarker m : markers) if (m.kind() == SeismicMarker.HEART) heard.add(m.entityId());
            dispatcher.setRenderShadow(false);
            try {
                for (int i = 0; i < markers.size(); i++) {
                    SeismicMarker m = markers.get(i);
                    if (!SeismicMarker.isCreature(m.kind()) || m.entityId() == SeismicMarker.NO_ENTITY) continue;
                    if (m.kind() != SeismicMarker.HEART && heard.contains(m.entityId())) {
                        drawnBody[i] = true; // its heartbeat silhouette stands for it
                        continue;
                    }
                    Entity e = level.getEntity(m.entityId());
                    if (!(e instanceof LivingEntity living) || !living.isAlive() || e == player) continue;
                    float glow = glow(m, living.position(), feet, rings, breath, model.heartBpm(), ticks, partial);
                    drawnBody[i] = body(dispatcher, bodies, pose, living, partial, SeismicOverlayStyle.rgb(m.kind()), glow);
                }
            } finally {
                dispatcher.setRenderShadow(mc.options.entityShadows().get());
            }
            buffers.endBatch(SeismicRenderTypes.silhouette());

            // 3. edges: unseen creatures as pulsing boxes, cells as wire cubes
            VertexConsumer lines = buffers.getBuffer(SeismicRenderTypes.lines());
            for (int i = 0; i < markers.size(); i++) {
                SeismicMarker m = markers.get(i);
                if (drawnBody[i] || !m.finite()) continue;
                double[] b = SeismicOverlayStyle.bounds(m);
                float[] c = SeismicOverlayStyle.rgb(m.kind());
                float a = SeismicMarker.isCreature(m.kind())
                        ? Math.min(1f, glow(m, new Vec3(m.x(), m.y(), m.z()), feet, rings, breath, model.heartBpm(), ticks, partial) + 0.3f)
                        : breath;
                LevelRenderer.renderLineBox(pose, lines, b[0], b[1], b[2], b[3], b[4], b[5], c[0], c[1], c[2], a);
            }
            buffers.endBatch(SeismicRenderTypes.lines());
        } catch (RuntimeException ex) {
            if (!reported) {
                reported = true;
                AvatarBending.LOGGER.error("Seismic overlay failed to draw (logged once)", ex);
            }
        } finally {
            pose.popPose();
        }
    }

    /**
     * Truth-seeing on the ground: a faint ripple line from the caster's foot to the subject's feet that
     * brightens with each beat, and two rings ("lub-dub") that pulse out from the subject's feet.
     */
    private static void heartbeatGround(PoseStack pose, VertexConsumer out, Vec3 feet, SeismicMarker m, int bpm,
                                        int ticks, float partial) {
        float[] pink = SeismicOverlayStyle.rgb(SeismicMarker.HEART);
        float beat = SeismicOverlayStyle.heartbeat(bpm, ticks, partial);
        double y = m.y() + 0.07;
        Matrix4f mat = pose.last().pose();
        double dx = m.x() - feet.x, dz = m.z() - feet.z;
        double len = Math.hypot(dx, dz);
        if (len > 1.5) {
            double nx = -dz / len * 0.22, nz = dx / len * 0.22;
            double sx = feet.x + dx / len * 0.9, sz = feet.z + dz / len * 0.9;
            float a = 0.4f + 0.55f * beat;
            vertex(out, mat, sx - nx, feet.y + 0.07, sz - nz, pink, a);
            vertex(out, mat, sx + nx, feet.y + 0.07, sz + nz, pink, a);
            vertex(out, mat, m.x() + nx, y, m.z() + nz, pink, a);
            vertex(out, mat, m.x() - nx, y, m.z() - nz, pink, a);
        }
        float phase = SeismicOverlayStyle.beatPhase(bpm, ticks, partial);
        float lub = SeismicOverlayStyle.beatRingProgress(phase, 0f, 0.3f);
        float dub = SeismicOverlayStyle.beatRingProgress(phase, 0.22f, 0.3f);
        if (lub >= 0f) {
            float r = SeismicOverlayStyle.BEAT_RING_MIN + SeismicOverlayStyle.BEAT_RING_SPAN * lub;
            ring(pose, out, m.x(), y, m.z(), r, 0.6f, pink, 1f - 0.3f * lub);
        }
        if (dub >= 0f) {
            float r = SeismicOverlayStyle.BEAT_RING_MIN + 0.8f * SeismicOverlayStyle.BEAT_RING_SPAN * dub;
            ring(pose, out, m.x(), y, m.z(), r, 0.5f, pink, 0.9f * (1f - dub));
        }
    }

    /** A creature's brightness: the slow breath, a flare as each ring passes it, a heartbeat if read. */
    private static float glow(SeismicMarker m, Vec3 at, Vec3 feet, float[] rings, float breath, int bpm,
                              int ticks, float partial) {
        if (m.kind() == SeismicMarker.HEART) {
            return 0.25f + 0.6f * SeismicOverlayStyle.heartbeat(bpm, ticks, partial);
        }
        double d = Math.hypot(at.x - feet.x, at.z - feet.z);
        float flare = 0f;
        for (float r : rings) flare = Math.max(flare, SeismicOverlayStyle.ringFlare(d, r));
        return Math.min(0.9f, 0.3f * breath + 0.45f * flare + 0.15f);
    }

    /** Draws {@code e}'s own model twice in one colour: a wide faint halo, then the body. */
    private static boolean body(EntityRenderDispatcher dispatcher, SilhouetteBuffers bodies, PoseStack pose,
                                LivingEntity e, float partial, float[] rgb, float alpha) {
        double x = Mth.lerp(partial, e.xo, e.getX());
        double y = Mth.lerp(partial, e.yo, e.getY());
        double z = Mth.lerp(partial, e.zo, e.getZ());
        float yaw = Mth.lerp(partial, e.yRotO, e.getYRot());
        double mid = y + e.getBbHeight() / 2.0;
        try {
            pose.pushPose();
            pose.translate(x, mid, z);
            pose.scale(HALO_SCALE, HALO_SCALE, HALO_SCALE);
            pose.translate(-x, -mid, -z);
            bodies.colour(rgb, alpha * 0.4f);
            dispatcher.render(e, x, y, z, yaw, partial, pose, bodies, FULL_BRIGHT);
            pose.popPose();
            bodies.colour(rgb, alpha);
            dispatcher.render(e, x, y, z, yaw, partial, pose, bodies, FULL_BRIGHT);
            return true;
        } catch (RuntimeException ex) {
            if (!reported) {
                reported = true;
                AvatarBending.LOGGER.error("Seismic overlay could not draw {}; drawing boxes instead", e, ex);
            }
            return false;
        }
    }

    private static void ring(PoseStack pose, VertexConsumer out, double cx, double y, double cz, float radius,
                             float width, float[] rgb, float alpha) {
        if (alpha <= 0.01f || radius <= 0.05f) return;
        Matrix4f m = pose.last().pose();
        float in = Math.max(0f, radius - width / 2f);
        float outR = radius + width / 2f;
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a0 = Math.PI * 2 * i / RING_SEGMENTS;
            double a1 = Math.PI * 2 * (i + 1) / RING_SEGMENTS;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            vertex(out, m, cx + c0 * in, y, cz + s0 * in, rgb, alpha * 0.5f);
            vertex(out, m, cx + c0 * outR, y, cz + s0 * outR, rgb, alpha);
            vertex(out, m, cx + c1 * outR, y, cz + s1 * outR, rgb, alpha);
            vertex(out, m, cx + c1 * in, y, cz + s1 * in, rgb, alpha * 0.5f);
        }
    }

    private static void cube(PoseStack pose, VertexConsumer out, double[] b, float[] rgb, float a) {
        Matrix4f m = pose.last().pose();
        double x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        double[][] faces = {
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1},
        };
        for (double[] f : faces) {
            for (int v = 0; v < 4; v++) vertex(out, m, f[v * 3], f[v * 3 + 1], f[v * 3 + 2], rgb, a);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f m, double x, double y, double z, float[] rgb, float a) {
        out.vertex(m, (float) x, (float) y, (float) z).color(rgb[0], rgb[1], rgb[2], a).endVertex();
    }

    /**
     * Hands an entity renderer one flat-colour consumer for every entity-model layer it asks for
     * (body, armour, held items: the {@code NEW_ENTITY} format) and swallows everything else (name
     * tags, glints, shadows), so the creature becomes a single-colour silhouette.
     */
    private static final class SilhouetteBuffers implements MultiBufferSource {
        private final FlatColour flat;
        private final VertexConsumer none = new Discard();

        SilhouetteBuffers(VertexConsumer target) {
            this.flat = new FlatColour(target);
        }

        void colour(float[] rgb, float alpha) {
            flat.r = rgb[0];
            flat.g = rgb[1];
            flat.b = rgb[2];
            flat.a = Math.max(0f, Math.min(1f, alpha));
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return type.format() == DefaultVertexFormat.NEW_ENTITY && type.mode() == com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS
                    ? flat : none;
        }
    }

    /** Keeps each vertex's position; replaces its colour; drops uv, overlay, light and normal. */
    private static final class FlatColour implements VertexConsumer {
        private final VertexConsumer target;
        float r, g, b, a;

        FlatColour(VertexConsumer target) {
            this.target = target;
        }

        @Override public VertexConsumer vertex(double x, double y, double z) { target.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() { target.color(r, g, b, a).endVertex(); }
        @Override public void defaultColor(int red, int green, int blue, int alpha) {}
        @Override public void unsetDefaultColor() {}
    }

    private static final class Discard implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
        @Override public VertexConsumer color(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int red, int green, int blue, int alpha) {}
        @Override public void unsetDefaultColor() {}
    }
}
