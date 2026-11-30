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
    static final int TICKS_PER_SEGMENT = 2;

    // texture quadrants (u0, v0) in [0,1]
    private static final float[] SCALES = {0f, 0f}, BELLY = {0.5f, 0f}, FACE = {0f, 0.5f}, MANE = {0.5f, 0.5f};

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
        return 0.45f * (1f - 0.8f * u * u) + 0.03f;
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
        head(pose, vc, light, dragon.tickCount + partialTick);
        pose.popPose();

        // the body along the trail
        Vec3 prev = origin;
        for (int i = 1; i <= SEGMENTS; i++) {
            Vec3 a = dragon.trail(i * TICKS_PER_SEGMENT), b = dragon.trail(i * TICKS_PER_SEGMENT - 1);
            Vec3 p = a.add(b.subtract(a).scale(partialTick));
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
            // body segment reaching forward to the previous one (slight overlap)
            box(pose, vc, light, -w, -w, 0, w, w, (float) len + 0.05f, SCALES, BELLY);
            if (i % 2 == 0 && i < SEGMENTS - 2) {
                // dorsal fin / mane tuft
                box(pose, vc, light, -0.03f, w, 0.05f, 0.03f, w + 0.35f * w / 0.45f, (float) len * 0.7f, MANE, MANE);
            }
            if (i == 4 || i == 13) {
                // a pair of short legs
                legs(pose, vc, light, w, dragon.tickCount + partialTick + i);
            }
            pose.popPose();
            prev = p;
        }
        super.render(dragon, entityYaw, partialTick, pose, buffers, packedLight);
    }

    private static void head(PoseStack pose, VertexConsumer vc, int light, float t) {
        // skull and snout (forward = +Z)
        box(pose, vc, light, -0.42f, -0.30f, -0.35f, 0.42f, 0.32f, 0.35f, FACE, SCALES);
        box(pose, vc, light, -0.28f, -0.18f, 0.35f, 0.28f, 0.22f, 1.05f, FACE, SCALES);
        // jaw, opening and closing slowly
        float open = 8f + 10f * Mth.sin(t * 0.15f);
        pose.pushPose();
        pose.translate(0, -0.2f, 0.25f);
        pose.mulPose(Axis.XP.rotationDegrees(open));
        box(pose, vc, light, -0.25f, -0.12f, 0f, 0.25f, 0.02f, 0.75f, BELLY, BELLY);
        pose.popPose();
        // horns sweeping back
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(s * 0.25f, 0.3f, -0.2f);
            pose.mulPose(Axis.XP.rotationDegrees(-35f));
            pose.mulPose(Axis.ZP.rotationDegrees(s * -12f));
            box(pose, vc, light, -0.05f, 0f, -0.9f, 0.05f, 0.1f, 0f, MANE, MANE);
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
        float u0 = uv[0], v0 = uv[1], u1 = u0 + 0.5f, v1 = v0 + 0.5f;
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
