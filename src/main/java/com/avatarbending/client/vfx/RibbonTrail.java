package com.avatarbending.client.vfx;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.Spline;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One active ribbon on the client: its shape, look and remaining life, built from a
 * {@link VfxSpec.Ribbon} (which carries its own control points - Plan 1B amendment D). The
 * {@link Spline} is built once here, at spawn time, instead of once per render frame - the dev
 * machine runs at 82-96% memory commit, and rebuilding the control-point list and spline for
 * every active ribbon on every frame is exactly the avoidable per-frame allocation the VFX plan
 * warns against.
 */
public class RibbonTrail {
    public final int lifeTicks;
    public final float maxWidth;
    public final float brightness;
    public final ColorRamp ramp;
    public final Spline spline;
    public int age = 0;

    public RibbonTrail(VfxSpec.Ribbon spec) {
        this.lifeTicks = spec.lifetimeTicks();
        this.maxWidth = spec.width();
        this.brightness = spec.brightness();
        this.ramp = spec.ramp().ramp();

        List<double[]> controlPoints = new ArrayList<>(spec.points().size());
        for (Vec3 p : spec.points()) controlPoints.add(new double[]{p.x, p.y, p.z});
        this.spline = new Spline(controlPoints);
    }

    public boolean isDead() { return age >= lifeTicks; }

    public float lifeFraction(float partialTick) {
        return Math.max(0f, Math.min(1f, (age + partialTick) / (float) lifeTicks));
    }

    /**
     * RGB at spline parameter {@code t} (0 = caster end, 1 = far end/tip): the ramp sampled from
     * its orange body (0.55) at the caster end to its hot core (0.10) at the tip, times
     * {@link #brightness}, clamped. Alpha is not taken from the ramp - the ribbon's own taper and
     * life fade shape it.
     */
    public float[] colorAt(float t) {
        float rampT = 0.55f - 0.45f * Math.max(0f, Math.min(1f, t));
        float[] rgba = ramp.sample(rampT);
        return new float[] {
                Math.min(1f, rgba[0] * brightness),
                Math.min(1f, rgba[1] * brightness),
                Math.min(1f, rgba[2] * brightness)};
    }
}
