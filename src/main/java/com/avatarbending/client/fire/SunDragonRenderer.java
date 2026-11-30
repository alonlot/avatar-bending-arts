package com.avatarbending.client.fire;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.fire.SunDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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

/**
 * Ran and Shaw as long serpentine dragons drawn from textured boxes (no model file): a horned, maned head
 * on a tapering body whose segments sit on the head's recent path ({@link SunDragonEntity#trail}), so the
 * body snakes after the head. Full-bright: the masters glow with their own fire. Texture quadrants:
 * scales, belly, face, mane/horn ({@code build_scripts/generate_sun_dragon_textures.py}).
 */
public class SunDragonRenderer extends EntityRenderer<SunDragonEntity> {
    private static final ResourceLocation RAN = new ResourceLocation(AvatarBending.MODID, "textures/entity/sun_dragon_ran.png");
    private static final ResourceLocation SHAW = new ResourceLocation(AvatarBending.MODID, "textures/entity/sun_dragon_shaw.png");

    static final int SEGMENTS = 26;
    /** Body segment spacing along the head's path, in blocks: the body is about 9 blocks long whatever the speed. */
    static final double SEGMENT_LENGTH = 0.45;
    /** The head (and legs) are drawn this much larger than their box sizes (which are in blocks). */
    static final float SCALE = 2.0f;

    // texture rectangles (u0, v0, u1, v1) in [0,1]: the four quadrants, and the eye pixel of the face
    private static final float[] SCALES = {0f, 0f, 0.5f, 0.5f}, BELLY = {0.5f, 0f, 1f, 0.5f},
            MANE = {0.5f, 0.5f, 1f, 1f}, EYE = {3f / 32, 22f / 32, 4f / 32, 23f / 32},
            PUPIL = {2f / 32, 21f / 32, 3f / 32, 22f / 32};

    public SunDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0f;
    }

    @Override
    public ResourceLocation getTextureLocation(SunDragonEntity entity) {
        return entity.variant() == SunDragonEntity.SHAW ? SHAW : RAN;
    }

    /** Body half-width at segment i (0 = neck): thick behind the head, tapering to a thin tail. */
    static float halfWidth(int i) {
        float u = i / (float) (SEGMENTS - 1);
        return 0.3f * (1f - 0.85f * u * u) + 0.03f;
    }

    @Override
    public void render(SunDragonEntity dragon, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(dragon)));
        int light = LightTexture.FULL_BRIGHT;
        Vec3 origin = new Vec3(Mth.lerp(partialTick, dragon.xo, dragon.getX()),
                Mth.lerp(partialTick, dragon.yo, dragon.getY()), Mth.lerp(partialTick, dragon.zo, dragon.getZ()));

        // the head, oriented by the entity's look (it faces the offerer while breathing)
        float yaw = Mth.lerp(partialTick, dragon.yRotO, dragon.getYRot());
        float pitch = Mth.lerp(partialTick, dragon.xRotO, dragon.getXRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(SCALE, SCALE, SCALE);
        head(pose, vc, light, dragon.tickCount + partialTick);
        pose.popPose();

        // the body along the trail, spaced by DISTANCE along the head's path (spacing by ticks made a
        // fast dragon a 40-block ribbon: seen in the first recorder take of the rite)
        Vec3[] points = bodyPoints(dragon, origin, partialTick);
        Vec3 prev = origin;
        for (int i = 1; i < points.length; i++) {
            Vec3 p = points[i];
            Vec3 d = prev.subtract(p);
            double len = d.length();
            if (len < 1e-4) { prev = p; continue; }
            float segYaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
            float segPitch = (float) -(Math.asin(Mth.clamp(d.y / len, -1, 1)) * Mth.RAD_TO_DEG);
            float w = halfWidth(i - 1);
            pose.pushPose();
            pose.translate(p.x - origin.x, p.y - origin.y, p.z - origin.z);
            pose.mulPose(Axis.YP.rotationDegrees(-segYaw));
            pose.mulPose(Axis.XP.rotationDegrees(segPitch));
            box(pose, vc, light, -w, -w, 0, w, w, (float) len + 0.05f, SCALES, BELLY);
            if (i % 2 == 0 && i < SEGMENTS - 2) {
                box(pose, vc, light, -0.03f, w, 0.05f, 0.03f, w + 0.5f * w / 0.33f, (float) len * 0.7f, MANE, MANE);
            }
            if (i == 4 || i == 13) {
                pose.pushPose();
                pose.scale(1.4f, 1.4f, 1.4f);
                legs(pose, vc, light, w / 1.4f, dragon.tickCount + partialTick + i);
                pose.popPose();
            }
            pose.popPose();
            prev = p;
        }
        super.render(dragon, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /**
     * {@code SEGMENTS + 1} points from the head back along its recent path, {@link #SEGMENT_LENGTH} apart
     * (walking the client trail as a polyline); where the trail is too short the rest stack on its end.
     */
    static Vec3[] bodyPoints(SunDragonEntity dragon, Vec3 head, float partialTick) {
        Vec3[] out = new Vec3[SEGMENTS + 1];
        out[0] = head;
        int n = 1;
        Vec3 a = head;
        double need = SEGMENT_LENGTH;
        for (int k = 0; k < SunDragonEntity.TRAIL && n <= SEGMENTS; k++) {
            Vec3 b = dragon.trail(k);
            double seg = b.distanceTo(a);
            while (seg >= need && n <= SEGMENTS) {
                a = a.add(b.subtract(a).scale(need / seg));
                out[n++] = a;
                seg = b.distanceTo(a);
                need = SEGMENT_LENGTH;
            }
            need -= seg;
            a = b;
        }
        while (n <= SEGMENTS) out[n++] = a;
        return out;
    }

    private static void head(PoseStack pose, VertexConsumer vc, int light, float t) {
        // skull and snout (forward = +Z)
        box(pose, vc, light, -0.30f, -0.22f, -0.25f, 0.30f, 0.24f, 0.30f, SCALES, BELLY);
        box(pose, vc, light, -0.20f, -0.14f, 0.30f, 0.20f, 0.16f, 0.85f, SCALES, BELLY);
        // brow ridges and glowing eyes on the sides of the skull
        for (int s = -1; s <= 1; s += 2) {
            box(pose, vc, light, s > 0 ? 0.24f : -0.34f, 0.18f, 0.05f, s > 0 ? 0.34f : -0.24f, 0.26f, 0.32f, MANE, MANE);
            box(pose, vc, light, s > 0 ? 0.29f : -0.32f, 0.04f, 0.10f, s > 0 ? 0.32f : -0.29f, 0.16f, 0.26f, EYE, EYE);
            box(pose, vc, light, s > 0 ? 0.31f : -0.33f, 0.07f, 0.15f, s > 0 ? 0.33f : -0.31f, 0.13f, 0.20f, PUPIL, PUPIL);
        }
        // jaw, opening and closing slowly
        float open = 8f + 10f * Mth.sin(t * 0.15f);
        pose.pushPose();
        pose.translate(0, -0.2f, 0.25f);
        pose.mulPose(Axis.XP.rotationDegrees(open));
        box(pose, vc, light, -0.18f, -0.10f, 0f, 0.18f, 0.02f, 0.62f, BELLY, BELLY);
        pose.popPose();
        // horns sweeping back
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(s * 0.25f, 0.3f, -0.2f);
            pose.mulPose(Axis.XP.rotationDegrees(-35f));
            pose.mulPose(Axis.ZP.rotationDegrees(s * -12f));
            box(pose, vc, light, -0.05f, 0f, -1.1f, 0.05f, 0.1f, 0f, MANE, MANE);
            pose.popPose();
            // whiskers trailing from the snout
            pose.pushPose();
            pose.translate(s * 0.27f, 0.0f, 0.95f);
            pose.mulPose(Axis.YP.rotationDegrees(s * 30f + 8f * Mth.sin(t * 0.2f + s)));
            pose.mulPose(Axis.XP.rotationDegrees(20f));
            box(pose, vc, light, -0.02f, -0.02f, -1.2f, 0.02f, 0.02f, 0f, MANE, MANE);
            pose.popPose();
        }
        // mane round the back of the head
        for (int k = 0; k < 5; k++) {
            float a = -60f + k * 30f;
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(a));
            pose.translate(0, 0.3f, -0.3f);
            pose.mulPose(Axis.XP.rotationDegrees(-50f));
            box(pose, vc, light, -0.06f, 0f, -0.55f, 0.06f, 0.05f, 0f, MANE, MANE);
            pose.popPose();
        }
    }

    private static void legs(PoseStack pose, VertexConsumer vc, int light, float w, float t) {
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(s * w, -w * 0.5f, 0.1f);
            pose.mulPose(Axis.XP.rotationDegrees(40f + 25f * Mth.sin(t * 0.3f + s)));
            pose.mulPose(Axis.ZP.rotationDegrees(s * 25f));
            box(pose, vc, light, -0.05f, -0.45f, -0.05f, 0.05f, 0f, 0.05f, SCALES, SCALES);
            box(pose, vc, light, -0.09f, -0.5f, -0.05f, 0.09f, -0.42f, 0.18f, MANE, MANE); // claws
            pose.popPose();
        }
    }

    /** An axis-aligned textured box; {@code top}/{@code bottom} quadrants: sides+top use {@code top}, underside uses {@code bottom}. */
    private static void box(PoseStack pose, VertexConsumer vc, int light,
                            float x0, float y0, float z0, float x1, float y1, float z1, float[] top, float[] bottom) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        quad(vc, m, n, light, top, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(vc, m, n, light, bottom, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(vc, m, n, light, top, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        quad(vc, m, n, light, top, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, m, n, light, top, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(vc, m, n, light, top, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float[] uv, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        vert(vc, m, n, light, ax, ay, az, u0, v1, nx, ny, nz);
        vert(vc, m, n, light, bx, by, bz, u0, v0, nx, ny, nz);
        vert(vc, m, n, light, cx, cy, cz, u1, v0, nx, ny, nz);
        vert(vc, m, n, light, dx, dy, dz, u1, v1, nx, ny, nz);
    }

    private static void vert(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float x, float y, float z,
                             float u, float v, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
