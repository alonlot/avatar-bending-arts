package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The body of a travelling air current (Air Blast's packet, a kick, a ball of air ...), drawn every
 * frame so it reads even when it lives only three or four ticks: a fist-sized spinning swirl of
 * translucent curls at the head, a ring of compressed air square to the heading, two curl strands
 * corkscrewing round the flight axis behind it, and thin wind lines streaming back along the
 * heading. The particles of {@code AirVfx.flight} (shed curls, speed lines) come on top through the
 * VFX seam. Pale white-blue and see-through: moving air, never a sheet, never a glow.
 *
 * <p>Uses the air particle frames as plain textures (greyscale, tinted here). Sizes follow the
 * current's synced shape, power and half-width.
 */
final class AirCurrentRenderer extends EntityRenderer<AirProjectileConstruct> {
    private static final ResourceLocation WISP = tex("air_wisp_0");
    private static final ResourceLocation SWIRL = tex("air_swirl_1");
    private static final ResourceLocation STREAK = tex("air_streak_0");
    private static final float R = 0.86f, G = 0.93f, B = 1.0f;
    /** Strands of the corkscrew and curls per strand. */
    private static final int STRANDS = 2, CURLS = 7;
    private static final int LINES = 6;
    /** Where each current was first drawn: its trail never reaches back past where it came from. */
    private static final Map<AirProjectileConstruct, Vec3> FIRST_SEEN = new WeakHashMap<>();

    AirCurrentRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(AvatarBending.MODID, "textures/particle/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(AirProjectileConstruct entity) { return WISP; }

    @Override
    public void render(AirProjectileConstruct entity, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        Vec3 d = heading(entity);
        float power = Mth.clamp(entity.lookPower(), 0f, 1f);
        float size = coreSize(entity.lookShape(), power, entity.lookHalfWidth());
        float time = entity.tickCount + partialTicks;
        int light = LightTexture.pack(Math.max(12, LightTexture.block(packedLight)), LightTexture.sky(packedLight));

        // Basis round the flight axis.
        Vec3 u = d.cross(new Vec3(0, 1, 0));
        u = u.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : u.normalize();
        Vec3 v = u.cross(d).normalize();
        Quaternionf camRot = entityRenderDispatcher.cameraOrientation();
        Vec3 here = new Vec3(Mth.lerp(partialTicks, entity.xo, entity.getX()),
                Mth.lerp(partialTicks, entity.yo, entity.getY()), Mth.lerp(partialTicks, entity.zo, entity.getZ()));
        Vec3 toCam = entityRenderDispatcher.camera.getPosition().subtract(here);
        Vec3 first = FIRST_SEEN.computeIfAbsent(entity, e -> here);
        float trail = (float) Math.min(1.6 + 2.2 * size, 0.2 + here.distanceTo(first));
        int seed = entity.getId() * 7919;

        pose.pushPose();
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();

        // 1. the spinning swirl at the head: two counter-turning curls and a vortex arc
        VertexConsumer wisp = buffers.getBuffer(RenderType.entityTranslucent(WISP));
        billboard(wisp, m, n, camRot, Vec3.ZERO, size * 1.0f, time * 0.55f, 1.0f, light);
        billboard(wisp, m, n, camRot, d.scale(0.05 * size), size * 0.6f, time * 1.1f + 3.1f, 1.0f, light);
        billboard(wisp, m, n, camRot, d.scale(-0.12 * size), size * 0.8f, -time * 0.8f + 1.7f, 0.9f, light);
        VertexConsumer swirl = buffers.getBuffer(RenderType.entityTranslucent(SWIRL));
        billboard(swirl, m, n, camRot, Vec3.ZERO, size * 1.3f, time * 0.9f + 0.6f, 0.95f, light);

        // 2. the ring of compressed air square to the heading, spinning about it
        ring(swirl, m, n, d.scale(0.15 * size), u, v, size * 1.2f, time * 0.7f, 0.8f, light);

        // 3. the corkscrew: curl strands winding round the axis as they fall behind
        for (int s = 0; s < STRANDS; s++) {
            for (int c = 1; c <= CURLS; c++) {
                float f = c / (float) CURLS;
                float back = f * trail;
                if (back > trail) break;
                double a = time * 0.75 - back * 3.2 + s * Math.PI;
                double rad = size * (0.30 + 0.55 * f);
                Vec3 at = d.scale(-back).add(u.scale(Math.cos(a) * rad)).add(v.scale(Math.sin(a) * rad));
                float alpha = 0.85f * (1f - f) + 0.12f;
                billboard(c % 2 == 0 ? swirl : wisp, m, n, camRot, at, size * (0.7f - 0.25f * f), (float) a * 1.3f, alpha, light);
            }
        }

        // 4. thin wind lines streaming back along the heading, each sliding back and renewing
        VertexConsumer streak = buffers.getBuffer(RenderType.entityTranslucent(STREAK));
        for (int i = 0; i < LINES; i++) {
            float h1 = hash(seed + i * 31), h2 = hash(seed + i * 57 + 3), h3 = hash(seed + i * 91 + 7);
            double a = h1 * Mth.TWO_PI + time * 0.25;
            double rad = size * (0.15 + 0.65 * h2);
            float slide = ((time * 0.18f + h3) % 1f);
            float start = 0.05f + slide * trail * 0.6f;
            float len = trail * (0.45f + 0.4f * h2) * (1f - 0.5f * slide);
            if (start + len > trail) len = trail - start;
            if (len < 0.15f) continue;
            Vec3 off = u.scale(Math.cos(a) * rad).add(v.scale(Math.sin(a) * rad));
            float alpha = 1.0f - slide * 0.6f;
            line(streak, m, n, off.add(d.scale(-start)), off.add(d.scale(-start - len)), toCam,
                    0.045f + 0.03f * size, alpha, light);
        }
        pose.popPose();
        super.render(entity, entityYaw, partialTicks, pose, buffers, packedLight);
    }

    /** The current's heading from its synced rotation (set by {@code face}: yRot = atan2(x, z), xRot = atan2(y, h)). */
    private static Vec3 heading(AirProjectileConstruct e) {
        Vec3 dm = e.getDeltaMovement();
        if (dm.lengthSqr() > 1e-4) return dm.normalize();
        double yaw = Math.toRadians(e.getYRot()), pitch = Math.toRadians(e.getXRot());
        return new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    /** The half-size of the swirl at the head: a fist-sized packet, a wider ball of air. */
    static float coreSize(AirProjectileConstruct.Shape shape, float power, float halfWidth) {
        float hw = Mth.clamp(halfWidth, 0f, 3f);
        return switch (shape) {
            case BULLET -> 0.16f;
            case BALL -> Math.max(0.42f, hw * 0.9f);
            case WAKE -> Math.max(0.5f, hw * 0.8f);
            case CRESCENT, BLADE -> Math.max(0.3f, hw * 0.5f);
            default -> 0.32f + 0.12f * power;
        };
    }

    private static float hash(int x) {
        x ^= x >>> 16;
        x *= 0x7feb352d;
        x ^= x >>> 15;
        x *= 0x846ca68b;
        x ^= x >>> 16;
        return (x & 0xFFFFFF) / (float) 0x1000000;
    }

    /** A camera-facing quad of half-size {@code s} at {@code c}, rolled by {@code roll}. */
    private static void billboard(VertexConsumer vc, Matrix4f m, Matrix3f n, Quaternionf cam, Vec3 c, float s,
                                  float roll, float alpha, int light) {
        Quaternionf q = new Quaternionf(cam).rotateZ(roll);
        Vector3f[] corners = {new Vector3f(-s, -s, 0), new Vector3f(-s, s, 0), new Vector3f(s, s, 0), new Vector3f(s, -s, 0)};
        float[][] uv = {{1, 1}, {1, 0}, {0, 0}, {0, 1}};
        for (int i = 0; i < 4; i++) {
            corners[i].rotate(q).add((float) c.x, (float) c.y, (float) c.z);
            vertex(vc, m, n, corners[i].x, corners[i].y, corners[i].z, uv[i][0], uv[i][1], alpha, light);
        }
    }

    /** A quad in the plane of {@code u}, {@code v} (square to the heading), turned by {@code angle}. */
    private static void ring(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 c, Vec3 u, Vec3 v, float s, float angle,
                             float alpha, int light) {
        double ca = Math.cos(angle), sa = Math.sin(angle);
        Vec3 a = u.scale(ca).add(v.scale(sa)).scale(s);
        Vec3 b = v.scale(ca).subtract(u.scale(sa)).scale(s);
        Vec3[] p = {c.subtract(a).subtract(b), c.subtract(a).add(b), c.add(a).add(b), c.add(a).subtract(b)};
        float[][] uv = {{1, 1}, {1, 0}, {0, 0}, {0, 1}};
        for (int i = 0; i < 4; i++) vertex(vc, m, n, (float) p[i].x, (float) p[i].y, (float) p[i].z, uv[i][0], uv[i][1], alpha, light);
    }

    /** A thin line from {@code a} to {@code b}, widened across the view; the texture's U runs along it. */
    private static void line(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 a, Vec3 b, Vec3 toCam, float w,
                             float alpha, int light) {
        Vec3 along = b.subtract(a);
        Vec3 side = along.cross(toCam.subtract(a));
        if (side.lengthSqr() < 1e-8) return;
        // The streak frame's line is thin inside its square: widen the quad so the drawn line is about w.
        side = side.normalize().scale(w * 4f);
        Vec3[] p = {a.subtract(side), a.add(side), b.add(side), b.subtract(side)};
        float[][] uv = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};
        for (int i = 0; i < 4; i++) vertex(vc, m, n, (float) p[i].x, (float) p[i].y, (float) p[i].z, uv[i][0], uv[i][1], alpha, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float v,
                               float alpha, int light) {
        vc.vertex(m, x, y, z).color(R, G, B, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(n, 0f, 1f, 0f).endVertex();
    }
}
