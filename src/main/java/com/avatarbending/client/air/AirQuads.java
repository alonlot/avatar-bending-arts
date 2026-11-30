package com.avatarbending.client.air;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Textured axis-aligned box in the entity vertex format (position, colour, uv, overlay, light, normal). */
public final class AirQuads {
    private AirQuads() {}

    public static void box(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0,
                           float x1, float y1, float z1, int r, int g, int b, int a, int light, int overlay) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        quad(vc, m, n, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b, a, light, overlay);   // south
        quad(vc, m, n, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b, a, light, overlay);  // north
        quad(vc, m, n, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r, g, b, a, light, overlay);   // east
        quad(vc, m, n, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b, a, light, overlay);  // west
        quad(vc, m, n, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r, g, b, a, light, overlay);   // up
        quad(vc, m, n, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b, a, light, overlay);  // down
    }

    public static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                            float ax, float ay, float az, float bx, float by, float bz,
                            float cx, float cy, float cz, float dx, float dy, float dz,
                            float nx, float ny, float nz, int r, int g, int b, int a, int light, int overlay) {
        vc.vertex(m, ax, ay, az).color(r, g, b, a).uv(0f, 1f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, bx, by, bz).color(r, g, b, a).uv(1f, 1f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, cx, cy, cz).color(r, g, b, a).uv(1f, 0f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, dx, dy, dz).color(r, g, b, a).uv(0f, 0f).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
