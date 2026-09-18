package com.avatarbending.client.vfx;

import com.avatarbending.primitive.Spline;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One active ribbon on the client: its shape, colour and remaining life. The {@link Spline} is
 * built once here, at spawn time, instead of once per render frame - the dev machine runs at
 * 82-96% memory commit, and rebuilding the control-point list and spline for every active ribbon
 * on every frame is exactly the avoidable per-frame allocation the VFX plan warns against.
 */
public class RibbonTrail {
    public final List<Vec3> points;
    public final int lifeTicks;
    public final float r, g, b;
    public final Spline spline;
    public int age = 0;

    public RibbonTrail(List<Vec3> points, int lifeTicks, float r, float g, float b) {
        this.points = points;
        this.lifeTicks = lifeTicks;
        this.r = r; this.g = g; this.b = b;

        List<double[]> controlPoints = new ArrayList<>(points.size());
        for (Vec3 p : points) controlPoints.add(new double[]{p.x, p.y, p.z});
        this.spline = new Spline(controlPoints);
    }

    public boolean isDead() { return age >= lifeTicks; }

    public float lifeFraction(float partialTick) {
        return Math.max(0f, Math.min(1f, (age + partialTick) / (float) lifeTicks));
    }
}
