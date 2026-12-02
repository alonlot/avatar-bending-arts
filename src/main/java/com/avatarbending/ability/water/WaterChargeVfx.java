package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterChargeVisual;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The reusable charge-hold look for water abilities, as data: a water orb at the casting hand that
 * grows with the charge, two ribbons spinning round it in crossed planes, drips falling off it and
 * a few droplets thrown outward. Redrawn every tick of the hold with a short life, so it follows
 * the hand. Sizes come from {@link WaterChargeVisual}.
 */
public final class WaterChargeVfx {
    private static final int LIFE = 3;
    private static final int RING_POINTS = 10;

    private WaterChargeVfx() {}

    /** The build-up at {@code hand}, facing along {@code look}, for a hold of {@code held} ticks. */
    public static VfxSpec hold(Vec3 hand, Vec3 look, float charge, int held) {
        Vec3 axis = look.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : look.normalize();
        Vec3 u = axis.cross(new Vec3(0, 1, 0));
        u = u.lengthSqr() < 1e-9 ? new Vec3(1, 0, 0) : u.normalize();
        Vec3 v = u.cross(axis).normalize();
        Vec3 centre = hand.add(axis.scale(0.15));
        double radius = WaterChargeVisual.ringRadius(charge);
        float width = WaterChargeVisual.ribbonWidth(charge);
        double spin = WaterChargeVisual.spin(held, charge);

        VfxSpec.Builder b = VfxSpec.builder();
        b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, centre).radius((float) (WaterChargeVisual.orbSize(charge) * 0.5))
                .lifetime(LIFE).ramp(VfxRamp.WATER).intensity(1.2f));
        double[] tilts = {0.5, -0.9};
        for (int r = 0; r < tilts.length; r++) {
            List<Vec3> pts = new ArrayList<>(RING_POINTS);
            double start = spin * (r == 0 ? 1 : -1.3) + r * 2.1;
            for (int i = 0; i < RING_POINTS; i++) {
                double f = i / (double) (RING_POINTS - 1);
                // An open arc (about three quarters of a turn) that trails behind its leading end.
                double[] p = WaterChargeVisual.ringPoint(radius * (0.85 + 0.15 * f), start + f * 4.6, tilts[r]);
                pts.add(centre.add(u.scale(p[0])).add(v.scale(p[1])).add(axis.scale(p[2])));
            }
            b.ribbon(WaterLook.ribbon(pts, width, LIFE + 1, WaterPhase.LIQUID, 1.3f));
        }
        int drops = WaterChargeVisual.drops(charge);
        // Drips falling off the orb and droplets thrown out with the spin.
        b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(centre.add(0, -radius * 0.6, 0), 0.12f), VfxRamp.WATER,
                WaterLook.SPRAY_SCALE).count(drops).speed(0.01f).lifetime(14));
        b.emitter(WaterLook.spray(VfxSpec.Emitter.ring(centre, axis, (float) radius), VfxRamp.WATER,
                WaterLook.SPRAY_SCALE * 0.9f).count(Math.max(1, drops - 1)).speed(0.08f).lifetime(10));
        if (held % 8 == 0) {
            b.emitter(WaterLook.glints(VfxSpec.Emitter.sphere(centre, (float) radius), 1.2f).count(3 + drops)
                    .speed(0.02f).lifetime(8));
        }
        return b.build();
    }
}
