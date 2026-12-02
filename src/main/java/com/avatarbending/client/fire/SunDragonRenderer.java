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
    private static final ResourceLocation RAN_BODY = new ResourceLocation(AvatarBending.MODID, "textures/entity/sun_dragon_ran_body.png");
    private static final ResourceLocation SHAW_BODY = new ResourceLocation(AvatarBending.MODID, "textures/entity/sun_dragon_shaw_body.png");
    private static final ResourceLocation GLOW = new ResourceLocation(AvatarBending.MODID, "textures/entity/sun_dragon_glow.png");
    /** Sides of the body tube: enough to read round at the distances the rite is seen from. */
    static final int SIDES = 10;
    /** Blocks of body per repeat of the body texture along its length. */
    static final double TEXTURE_LENGTH = 1.4;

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
        head(pose, vc, buffers, dragon.variant() == SunDragonEntity.SHAW ? SHAW_BODY : RAN_BODY, light, dragon.tickCount + partialTick);
        pose.popPose();

        // The body: ONE continuous tube mesh through points spaced by DISTANCE along the head's path
        // (boxes per segment read as bricks; spacing by ticks made a fast dragon a 40-block ribbon),
        // wrapped in overlapping scale plates with the belly band underneath, radial normals so it shades
        // round. Then fins along the ridge, two pairs of legs and a soft glow.
        Vec3[] points = bodyPoints(dragon, origin, partialTick);
        Vec3 headBack = origin.subtract(lookDir(yaw, pitch).scale(0.35));
        points[0] = headBack;
        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(
                dragon.variant() == SunDragonEntity.SHAW ? SHAW_BODY : RAN_BODY));
        tube(pose, body, light, points, origin);
        ridgeAndLegs(pose, vc, light, points, origin, dragon.tickCount + partialTick);
        glow(pose, buffers, points, origin, dragon.variant() == SunDragonEntity.SHAW);
        super.render(dragon, entityYaw, partialTick, pose, buffers, packedLight);
    }

    private static Vec3 lookDir(float yawDeg, float pitchDeg) {
        float y = yawDeg * Mth.DEG_TO_RAD, p = pitchDeg * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y) * Mth.cos(p), -Mth.sin(p), Mth.cos(y) * Mth.cos(p));
    }

    /** Ring frames along the body: side and up unit vectors perpendicular to the path at each point. */
    private static Vec3[][] frames(Vec3[] pts) {
        Vec3[][] out = new Vec3[pts.length][];
        Vec3 prevUp = new Vec3(0, 1, 0);
        for (int i = 0; i < pts.length; i++) {
            Vec3 a = pts[Math.max(0, i - 1)], b = pts[Math.min(pts.length - 1, i + 1)];
            Vec3 t = a.subtract(b);
            if (t.lengthSqr() < 1e-8) t = new Vec3(0, 0, 1);
            t = t.normalize();
            // parallel transport of the previous up keeps the scales from twisting round the body
            Vec3 up = prevUp.subtract(t.scale(t.dot(prevUp)));
            if (up.lengthSqr() < 1e-6) up = new Vec3(0, 1, 0).subtract(t.scale(t.y));
            if (up.lengthSqr() < 1e-6) up = new Vec3(1, 0, 0);
            up = up.normalize();
            // keep the back (and so the fins and the belly band) roughly upward
            Vec3 worldUp = new Vec3(0, 1, 0).subtract(t.scale(t.y));
            if (worldUp.lengthSqr() > 1e-4) up = up.add(worldUp.normalize().subtract(up).scale(0.25)).normalize();
            Vec3 side = t.cross(up).normalize();
            out[i] = new Vec3[] {side, up, t};
            prevUp = up;
        }
        return out;
    }

    private void tube(PoseStack pose, VertexConsumer vc, int light, Vec3[] pts, Vec3 origin) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        Vec3[][] f = frames(pts);
        double along = 0;
        double[] v = new double[pts.length];
        for (int i = 1; i < pts.length; i++) {
            along += pts[i].distanceTo(pts[i - 1]);
            v[i] = along / TEXTURE_LENGTH;
        }
        for (int i = 0; i + 1 < pts.length; i++) {
            float r0 = tubeRadius(i), r1 = tubeRadius(i + 1);
            for (int k = 0; k < SIDES; k++) {
                double a0 = 2 * Math.PI * k / SIDES, a1 = 2 * Math.PI * (k + 1) / SIDES;
                // angle 0 = the side, PI/2 = the back, 3PI/2 = the belly (matches the body texture's x)
                Vec3 d00 = ring(f[i], a0), d01 = ring(f[i], a1), d10 = ring(f[i + 1], a0), d11 = ring(f[i + 1], a1);
                float u0 = (float) k / SIDES, u1 = (float) (k + 1) / SIDES;
                tv(vc, m, n, light, pts[i].add(d00.scale(r0)).subtract(origin), u0, (float) v[i], d00);
                tv(vc, m, n, light, pts[i + 1].add(d10.scale(r1)).subtract(origin), u0, (float) v[i + 1], d10);
                tv(vc, m, n, light, pts[i + 1].add(d11.scale(r1)).subtract(origin), u1, (float) v[i + 1], d11);
                tv(vc, m, n, light, pts[i].add(d01.scale(r0)).subtract(origin), u1, (float) v[i], d01);
            }
        }
    }

    /** Tube radius at ring i: the neck matches the head, swells a little, then tapers to a thin tail. */
    static float tubeRadius(int i) {
        float u = i / (float) SEGMENTS;
        float swell = 1f + 0.25f * Mth.sin(Math.min(1f, u * 3f) * Mth.PI);
        return (0.3f * (1f - 0.88f * u * u) + 0.025f) * swell;
    }

    private static Vec3 ring(Vec3[] frame, double a) {
        return frame[0].scale(Math.cos(a)).add(frame[1].scale(Math.sin(a)));
    }

    private static void tv(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, Vec3 p, float u, float v, Vec3 normal) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(n, (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
    }

    /** Fins along the back ridge, a mane fringe behind the head, and two pairs of clawed legs. */
    private static void ridgeAndLegs(PoseStack pose, VertexConsumer vc, int light, Vec3[] pts, Vec3 origin, float t) {
        Vec3[][] f = frames(pts);
        for (int i = 1; i + 1 < pts.length; i++) {
            Vec3 d = pts[i - 1].subtract(pts[i]);
            double len = d.length();
            if (len < 1e-4) continue;
            float segYaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
            float segPitch = (float) -(Math.asin(Mth.clamp(d.y / len, -1, 1)) * Mth.RAD_TO_DEG);
            float r = tubeRadius(i);
            boolean mane = false;
            if (i <= 2 || i % 2 != 0) continue;
            if (!mane && i >= SEGMENTS - 2 && !(i == 4 || i == 13)) continue;
            pose.pushPose();
            Vec3 at = pts[i].subtract(origin);
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(-segYaw));
            pose.mulPose(Axis.XP.rotationDegrees(segPitch));
            if (mane) {
                // a fringe of mane tufts swept back, longest just behind the head
                for (int s = -1; s <= 1; s++) {
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotationDegrees(s * 35f));
                    pose.translate(0, r * 0.8f, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(-60f + 6f * Mth.sin(t * 0.25f + i + s)));
                    float l = 0.55f - 0.08f * i;
                    box(pose, vc, light, -0.05f, 0f, -l, 0.05f, 0.04f, 0f, MANE, MANE);
                    pose.popPose();
                }
            } else if (i < SEGMENTS - 2) {
                float h = 0.2f + r * 0.9f;
                box(pose, vc, light, -0.015f, r * 0.85f, 0f, 0.015f, r * 0.85f + h, (float) len * 0.8f, MANE, MANE);
            }
            if (i == 4 || i == 13) {
                pose.pushPose();
                pose.scale(1.4f, 1.4f, 1.4f);
                legs(pose, vc, light, r / 1.4f, t + i);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /**
     * A soft glow along the body (vanilla has no bloom; camera-facing additive sprites, as the Avatar
     * State glow does): the masters burn with their own fire, Ran warm orange, Shaw cyan.
     */
    private void glow(PoseStack pose, MultiBufferSource buffers, Vec3[] pts, Vec3 origin, boolean shaw) {
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(GLOW));
        org.joml.Quaternionf cam = entityRenderDispatcher.cameraOrientation();
        int r = shaw ? 80 : 255, g = shaw ? 170 : 120, b = shaw ? 255 : 40;
        for (int i = 0; i < pts.length; i += 2) {
            float size = tubeRadius(i) * 4.4f;
            int a = (int) (230 * (1f - 0.5f * i / (float) pts.length));
            Vec3 at = pts[i].subtract(origin);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(cam);
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            // both windings: whichever way the culling faces, one of them is drawn
            glowVert(vc, m, n, -size, -size, 0, 1, r, g, b, a);
            glowVert(vc, m, n, size, -size, 1, 1, r, g, b, a);
            glowVert(vc, m, n, size, size, 1, 0, r, g, b, a);
            glowVert(vc, m, n, -size, size, 0, 0, r, g, b, a);
            glowVert(vc, m, n, -size, size, 0, 0, r, g, b, a);
            glowVert(vc, m, n, size, size, 1, 0, r, g, b, a);
            glowVert(vc, m, n, size, -size, 1, 1, r, g, b, a);
            glowVert(vc, m, n, -size, -size, 0, 1, r, g, b, a);
            pose.popPose();
        }
    }

    private static void glowVert(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v,
                                 int r, int g, int b, int a) {
        // RenderType.eyes is additive: the colour (scaled by alpha) is what is added
        float k = a / 255f;
        vc.vertex(m, x, y, 0).color((int) (r * k), (int) (g * k), (int) (b * k), 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, 1).endVertex();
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

    /** Skull and snout rings {z, half-width, half-height, centre y} in head space (forward = +Z); the first ring is the neck join. */
    private static final float[][] SKULL = {
            {-0.175f, 0.165f, 0.165f, 0f}, {-0.08f, 0.24f, 0.22f, 0.01f}, {0.03f, 0.29f, 0.25f, 0.02f},
            {0.15f, 0.27f, 0.23f, 0f}, {0.28f, 0.20f, 0.17f, -0.02f}, {0.45f, 0.165f, 0.13f, -0.04f},
            {0.65f, 0.15f, 0.115f, -0.05f}, {0.82f, 0.125f, 0.10f, -0.05f}, {0.92f, 0.07f, 0.06f, -0.05f},
            {0.96f, 0.015f, 0.015f, -0.05f}};
    /** Lower jaw rings in jaw space (z from the hinge). */
    private static final float[][] JAW = {
            {0f, 0.17f, 0.08f, -0.04f}, {0.2f, 0.15f, 0.07f, -0.05f}, {0.45f, 0.12f, 0.055f, -0.055f},
            {0.62f, 0.08f, 0.04f, -0.05f}, {0.68f, 0.015f, 0.015f, -0.05f}};
    static final int HEAD_SIDES = 14;

    private static float skullAt(int col, float z) {
        for (int i = 0; i + 1 < SKULL.length; i++) {
            if (z <= SKULL[i + 1][0]) {
                float f = Mth.clamp((z - SKULL[i][0]) / (SKULL[i + 1][0] - SKULL[i][0]), 0f, 1f);
                return Mth.lerp(f, SKULL[i][col], SKULL[i + 1][col]);
            }
        }
        return SKULL[SKULL.length - 1][col];
    }

    /** Surface x of the skull at height y and depth z, for placing eyes and ridges. */
    private static float skullSide(float y, float z) {
        float ry = skullAt(2, z), dy = (y - skullAt(3, z)) / ry;
        return skullAt(1, z) * Mth.sqrt(Math.max(0.02f, 1f - dy * dy));
    }

    /** A lofted elliptical tube through {@code rings} wrapped in the body texture (angle = x, length = y). */
    private static void loft(PoseStack pose, VertexConsumer vc, int light, float[][] rings) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float v = 0f;
        for (int i = 0; i + 1 < rings.length; i++) {
            float[] r0 = rings[i], r1 = rings[i + 1];
            float v1 = v + (r1[0] - r0[0]) * SCALE / (float) TEXTURE_LENGTH;
            for (int k = 0; k < HEAD_SIDES; k++) {
                double a0 = 2 * Math.PI * k / HEAD_SIDES, a1 = 2 * Math.PI * (k + 1) / HEAD_SIDES;
                float u0 = (float) k / HEAD_SIDES, u1 = (float) (k + 1) / HEAD_SIDES;
                loftVert(vc, m, n, light, r0, a0, u0, v);
                loftVert(vc, m, n, light, r1, a0, u0, v1);
                loftVert(vc, m, n, light, r1, a1, u1, v1);
                loftVert(vc, m, n, light, r0, a1, u1, v);
            }
            v = v1;
        }
    }

    private static void loftVert(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float[] r, double a, float u, float v) {
        // angle 0 is the body's "side" (-X in head space), PI/2 the back, 3PI/2 the belly
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        float nx = -c / r[1], ny = s / Math.max(r[2], 0.01f);
        float len = Mth.sqrt(nx * nx + ny * ny);
        vc.vertex(m, -c * r[1], r[3] + s * r[2], r[0]).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx / len, ny / len, 0f).endVertex();
    }

    private static void head(PoseStack pose, VertexConsumer vc, MultiBufferSource buffers, ResourceLocation bodyTex, int light, float t) {
        // All parts in the horn/eye texture are written first; the lofted skull and jaw (body texture) come last,
        // because requesting the second buffer ends the first one.
        // Flat, contrasting, exaggerated shapes so the head reads from 15-25 blocks.
        float sway = 0.05f * Mth.sin(t * 0.2f);
        for (int s = -1; s <= 1; s += 2) {
            // big bright eyes on the skull sides, a dark slit pupil, and a brow ridge shading them
            float ex = skullSide(0.08f, 0.19f);
            box(pose, vc, light, s > 0 ? ex - 0.03f : -ex - 0.09f, -0.03f, 0.08f, s > 0 ? ex + 0.09f : -ex + 0.03f, 0.19f, 0.34f, EYE, EYE);
            box(pose, vc, light, s > 0 ? ex + 0.09f : -ex - 0.1f, 0.02f, 0.18f, s > 0 ? ex + 0.1f : -ex - 0.09f, 0.15f, 0.24f, PUPIL, PUPIL);
            sweep(pose, vc, light, SCALES, new float[][] {
                    {s * (skullSide(0.17f, 0.33f) + 0.01f), 0.17f, 0.33f}, {s * (skullSide(0.17f, 0.2f) + 0.02f), 0.2f, 0.2f},
                    {s * (skullSide(0.17f, 0.05f) + 0.01f), 0.19f, 0.05f}}, new float[] {0.03f, 0.055f, 0.04f});
            // two long horns, swept back and up, well over the head's length
            sweep(pose, vc, light, BELLY, new float[][] {
                    {s * 0.17f, 0.2f, 0.0f}, {s * 0.21f, 0.4f, -0.3f}, {s * 0.26f, 0.62f, -0.78f}, {s * 0.34f, 0.85f, -1.5f + sway}},
                    new float[] {0.12f, 0.1f, 0.065f, 0.01f});
            // long whiskers trailing back from the snout, waving
            sweep(pose, vc, light, MANE, new float[][] {
                    {s * 0.1f, -0.03f, 0.78f}, {s * 0.3f, -0.07f, 0.35f}, {s * 0.55f, -0.1f + sway, -0.2f},
                    {s * 0.85f, -0.16f - sway, -0.95f}, {s * 1.05f, -0.1f + sway, -1.7f}},
                    new float[] {0.03f, 0.025f, 0.02f, 0.014f, 0.006f});
        }
        // mane: a wide fan of flat blades round the back of the head, flaring wider than the neck
        for (int k = 0; k <= 6; k++) {
            float a = (-105f + 35f * k) * Mth.DEG_TO_RAD;
            float len = 0.55f + 0.5f * Math.max(0f, Mth.cos(a)) + 0.12f * Mth.sin(t * 0.25f + k);
            float dx = Mth.sin(a), dy = Mth.cos(a), tx = Mth.cos(a), ty = -Mth.sin(a);
            float bx = dx * 0.2f, by = dy * 0.2f, bz = -0.04f;
            float ox = dx * len * 0.95f, oy = dy * len * 0.95f, oz = -0.05f - len * 0.75f;
            blade(vc, pose, light, bx - tx * 0.17f, by - ty * 0.17f, bz, bx + tx * 0.17f, by + ty * 0.17f, bz,
                    ox + tx * 0.03f, oy + ty * 0.03f, oz, ox - tx * 0.03f, oy - ty * 0.03f, oz, MANE);
        }
        VertexConsumer body = buffers.getBuffer(RenderType.entityCutoutNoCull(bodyTex));
        // rounded skull and snout: one lofted mesh in the body's scales, so head and body read as one surface
        loft(pose, body, light, SKULL);
        // lower jaw, a lofted shape hinged under the skull, opening and closing slowly
        float open = 16f + 9f * Mth.sin(t * 0.15f);
        pose.pushPose();
        pose.translate(0, -0.13f, 0.2f);
        pose.mulPose(Axis.XP.rotationDegrees(open));
        loft(pose, body, light, JAW);
        pose.popPose();
    }

    /** A flat, double-sided quad (the head mane blades). */
    private static void blade(VertexConsumer vc, PoseStack pose, int light, float ax, float ay, float az, float bx, float by, float bz,
                              float cx, float cy, float cz, float dx, float dy, float dz, float[] uv) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        for (int side = 0; side < 2; side++) {
            float nz = side == 0 ? 1f : -1f;
            if (side == 0) {
                vert(vc, m, n, light, ax, ay, az, u0, v1, 0, 0, nz); vert(vc, m, n, light, bx, by, bz, u0, v0, 0, 0, nz);
                vert(vc, m, n, light, cx, cy, cz, u1, v0, 0, 0, nz); vert(vc, m, n, light, dx, dy, dz, u1, v1, 0, 0, nz);
            } else {
                vert(vc, m, n, light, dx, dy, dz, u1, v1, 0, 0, nz); vert(vc, m, n, light, cx, cy, cz, u1, v0, 0, 0, nz);
                vert(vc, m, n, light, bx, by, bz, u0, v0, 0, 0, nz); vert(vc, m, n, light, ax, ay, az, u0, v1, 0, 0, nz);
            }
        }
    }

    /** A smooth tapering 6-sided tube through {@code pts} (x,y,z in head space) with radii {@code rad}: horns, whiskers, brows. */
    private static void sweep(PoseStack pose, VertexConsumer vc, int light, float[] uv, float[][] pts, float[] rad) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int sides = 6;
        Vec3[][] ring = new Vec3[pts.length][sides];
        Vec3[][] nor = new Vec3[pts.length][sides];
        for (int i = 0; i < pts.length; i++) {
            Vec3 a = new Vec3(pts[Math.max(0, i - 1)][0], pts[Math.max(0, i - 1)][1], pts[Math.max(0, i - 1)][2]);
            Vec3 b = new Vec3(pts[Math.min(pts.length - 1, i + 1)][0], pts[Math.min(pts.length - 1, i + 1)][1], pts[Math.min(pts.length - 1, i + 1)][2]);
            Vec3 tan = b.subtract(a).normalize();
            Vec3 ref = Math.abs(tan.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 side = tan.cross(ref).normalize(), up = side.cross(tan).normalize();
            for (int k = 0; k < sides; k++) {
                double ang = 2 * Math.PI * k / sides;
                Vec3 d = side.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
                nor[i][k] = d;
                ring[i][k] = new Vec3(pts[i][0], pts[i][1], pts[i][2]).add(d.scale(rad[i]));
            }
        }
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        for (int i = 0; i + 1 < pts.length; i++) {
            for (int k = 0; k < sides; k++) {
                int k2 = (k + 1) % sides;
                Vec3[] q = {ring[i][k], ring[i + 1][k], ring[i + 1][k2], ring[i][k2]};
                Vec3[] qn = {nor[i][k], nor[i + 1][k], nor[i + 1][k2], nor[i][k2]};
                float[] us = {u0, u0, u1, u1}, vs = {v0, v1, v1, v0};
                for (int c = 0; c < 4; c++) {
                    vc.vertex(m, (float) q[c].x, (float) q[c].y, (float) q[c].z).color(255, 255, 255, 255).uv(us[c], vs[c])
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                            .normal(n, (float) qn[c].x, (float) qn[c].y, (float) qn[c].z).endVertex();
                }
            }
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
