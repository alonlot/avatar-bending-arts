package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.IronGolem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Ruling P-8 (revised): Huu's vine construct keeps the iron-golem entity (AI, attack timer, hurt
 * hooks) but the golem model is never drawn. The body is a procedural heap of about 40 thick matte
 * moss strands forming a hunched, lumpy dome about 5 blocks tall and 3-4 wide, with a dark hollow
 * "face" near the top front, two tentacle arms (bundles of 4 strands) that hang forward, sway and
 * lash on the attack timer, and dangling strands. It heaves up out of the ground over about 1 s.
 */
public class HuuVineRenderer extends IronGolemRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water/huu_vine.png");
    /** Ticks the heap takes to rise out of the ground. */
    static final float RISE_TICKS = 20f;
    private static final int BODY_STRANDS = 40;
    private static final int SEGS = 9;

    public HuuVineRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public ResourceLocation getTextureLocation(IronGolem entity) { return TEXTURE; }

    private static float hash(int i, int salt) {
        float x = Mth.sin(i * 12.9898f + salt * 78.233f) * 43758.547f;
        return x - Mth.floor(x);
    }

    @Override
    public void render(IronGolem entity, float yawIgnored, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float t = entity.tickCount + partialTick;
        float rise = Mth.clamp(t / RISE_TICKS, 0f, 1f);
        float g = 1f - (1f - rise) * (1f - rise) * (1f - rise);    // heaves up fast, settles slowly
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float attack = entity.getAttackAnimationTick() > 0
                ? Mth.sin(Mth.PI * Math.max(0f, entity.getAttackAnimationTick() - partialTick) / 10f) : 0f;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.scale(0.55f + 0.45f * g, 0.08f + 0.92f * g, 0.55f + 0.45f * g);

        // ---- the heap: strands spiral up from a ring at the ground to a lumpy, hunched crown.
        for (int i = 0; i < BODY_STRANDS; i++) {
            float a0 = i * 2.39996f;
            float twist = 1.1f + 1.2f * hash(i, 1);
            float baseR = 1.15f + 0.3f * hash(i, 2);
            float topR = 0.15f + 0.45f * hash(i, 3);
            float topY = 4.2f + 0.7f * hash(i, 4);
            float rad = 0.10f + 0.10f * hash(i, 5);                // 0.2-0.4 block thick
            Vector3f[] p = new Vector3f[SEGS + 1];
            float[] r = new float[SEGS + 1];
            for (int s = 0; s <= SEGS; s++) {
                float f = s / (float) SEGS;
                float ang = a0 + twist * f;
                float rr = Mth.lerp((float) Math.pow(f, 1.4), baseR, topR)
                        + 0.55f * Mth.sin(f * Mth.PI) * (0.6f + 0.4f * hash(i, 6))
                        + 0.08f * Mth.sin(t * 0.07f + i + f * 4f);
                float y = topY * f + 0.15f * Mth.sin(f * 9f + i);
                // Hunch: the crown leans forward (+z).
                float lean = 0.7f * f * f + 0.1f * Mth.sin(t * 0.05f + i) * f;
                p[s] = new Vector3f(Mth.cos(ang) * rr * 1.1f, y, Mth.sin(ang) * rr + lean);
                r[s] = rad * (1f - 0.35f * f);
            }
            tube(vc, pose, p, r, light, 215 + (int) (40 * hash(i, 7)));
        }

        // ---- the hollow face: a dark opening near the top front.
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float fy = 3.75f, fz = 1.38f, hw = 0.5f, hh = 0.6f;
        float u0 = 18 / 128f, u1 = 22 / 128f, v0 = 56 / 128f, v1 = 59 / 128f;
        vert(vc, m, n, -hw, fy - hh, fz, u0, v0, light, 25, 0f, 0f, 1f);
        vert(vc, m, n, hw, fy - hh, fz, u1, v0, light, 25, 0f, 0f, 1f);
        vert(vc, m, n, hw * 0.8f, fy + hh, fz, u1, v1, light, 25, 0f, 0f, 1f);
        vert(vc, m, n, -hw * 0.8f, fy + hh, fz, u0, v1, light, 25, 0f, 0f, 1f);

        // ---- two tentacle arms (bundles of 4) hanging forward; they lash up on the attack.
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 4; k++) {
                float off = (k - 1.5f) * 0.16f;
                float sway = Mth.sin(t * 0.09f + side * 1.3f + k * 0.8f) * 0.25f;
                Vector3f[] p = new Vector3f[7];
                float[] r = new float[7];
                for (int s = 0; s < 7; s++) {
                    float f = s / 6f;
                    float x = side * (1.05f + 0.55f * Mth.sin(f * 2.2f)) + off * (1f - f * 0.5f) + sway * f * 0.8f;
                    float y = 3.3f - 2.7f * f * (1f - 0.8f * attack) + 2.4f * attack * Mth.sin(f * Mth.PI * 0.9f);
                    float z = 0.4f + 2.3f * f + 0.6f * attack * f + sway * f;
                    p[s] = new Vector3f(x, y, z + off * 0.5f);
                    r[s] = 0.15f * (1f - 0.6f * f);
                }
                tube(vc, pose, p, r, light, 230);
            }
        }

        // ---- dangling strands round the body.
        for (int i = 0; i < 12; i++) {
            float a = i * 2.39996f + 0.5f;
            float rr = 0.9f + 0.4f * hash(i, 8);
            float startY = 2.3f + 2.0f * hash(i, 9);
            float len = 1.6f + 1.6f * hash(i, 10);
            float sway = Mth.sin(t * 0.08f + i * 1.7f) * 0.3f;
            Vector3f[] p = new Vector3f[6];
            float[] r = new float[6];
            for (int s = 0; s < 6; s++) {
                float f = s / 5f;
                float bow = 0.5f * Mth.sin(f * Mth.PI * 0.8f);
                p[s] = new Vector3f(Mth.cos(a) * (rr + bow) - Mth.sin(a) * sway * f,
                        startY - len * f, Mth.sin(a) * (rr + bow) + Mth.cos(a) * sway * f + 0.3f);
                r[s] = 0.09f * (1f - 0.5f * f);
            }
            tube(vc, pose, p, r, light, 210);
        }
        pose.popPose();
    }

    /** A square-section tube through {@code p} (matte, per-face shaded). */
    private static void tube(VertexConsumer vc, PoseStack pose, Vector3f[] p, float[] r, int light, int tint) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int cnt = p.length;
        Vector3f[][] ring = new Vector3f[cnt][4];
        Vector3f[][] dir = new Vector3f[cnt][4];
        for (int i = 0; i < cnt; i++) {
            Vector3f tan = new Vector3f(p[Math.min(cnt - 1, i + 1)]).sub(p[Math.max(0, i - 1)]);
            if (tan.lengthSquared() < 1e-6f) tan.set(0, 1, 0);
            tan.normalize();
            Vector3f ref = Math.abs(tan.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f u = new Vector3f(tan).cross(ref).normalize();
            Vector3f v = new Vector3f(tan).cross(u).normalize();
            for (int k = 0; k < 4; k++) {
                float a = Mth.HALF_PI * k + Mth.PI / 4f;
                Vector3f d = new Vector3f(u).mul(Mth.cos(a)).fma(Mth.sin(a), v);
                dir[i][k] = d;
                ring[i][k] = new Vector3f(p[i]).fma(r[i] * 1.4f, d);
            }
        }
        float u0 = 18 / 128f, u1 = 22 / 128f, v0 = 56 / 128f, v1 = 59 / 128f;
        for (int i = 0; i < cnt - 1; i++) {
            for (int k = 0; k < 4; k++) {
                int k2 = (k + 1) % 4;
                Vector3f nd = new Vector3f(dir[i][k]).add(dir[i][k2]).normalize();
                float shade = 0.75f + 0.25f * nd.y;
                int c = Math.min(255, (int) (tint * shade));
                Vector3f a = ring[i][k], b = ring[i][k2], cc = ring[i + 1][k2], d = ring[i + 1][k];
                vert(vc, m, n, a.x, a.y, a.z, u0, v0, light, c, nd.x, nd.y, nd.z);
                vert(vc, m, n, b.x, b.y, b.z, u1, v0, light, c, nd.x, nd.y, nd.z);
                vert(vc, m, n, cc.x, cc.y, cc.z, u1, v1, light, c, nd.x, nd.y, nd.z);
                vert(vc, m, n, d.x, d.y, d.z, u0, v1, light, c, nd.x, nd.y, nd.z);
            }
        }
    }

    private static void vert(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                             float u, float vv, int light, int c, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(c, c, c, 255).uv(u, vv)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
