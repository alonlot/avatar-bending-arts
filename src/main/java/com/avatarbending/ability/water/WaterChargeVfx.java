package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterChargeVisual;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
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
    private static final int LOOP_POINTS = 16;
    private static final int WHIP_POINTS = 14;
    private static final double TILT = 0.55;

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

    /**
     * Water Bullet's build-up: two small spinning water loops at the hands that, as the charge nears
     * full, close in and merge into one spinning ring about a block across in front of the chest
     * ({@link WaterChargeVisual#loopRadius}, {@link WaterChargeVisual#mergeFraction}). Each loop is a
     * bright pale rim with a deeper blue band inside, facing along the aim.
     *
     * @param eye  the bender's eye position
     * @param look the aim
     * @param right the bender's flat right
     */
    public static VfxSpec twinLoops(Vec3 eye, Vec3 look, Vec3 right, float charge, int held) {
        Vec3 axis = look.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : look.normalize();
        Vec3 u = right.lengthSqr() < 1e-9 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 v = u.cross(axis);
        v = v.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : v.normalize();
        float merge = WaterChargeVisual.mergeFraction(charge);
        double side = WaterChargeVisual.loopSideOffset(charge);
        double radius = WaterChargeVisual.loopRadius(charge);
        Vec3 chest = eye.add(axis.scale(0.8)).subtract(0, 0.5, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        // The merged ring is one loop; before that two, one per hand.
        int loops = merge >= 0.999f ? 1 : 2;
        for (int k = 0; k < loops; k++) {
            double sign = k == 0 ? 1 : -1;
            Vec3 hand = loops == 1 ? chest
                    : eye.add(u.scale(sign * side)).add(axis.scale(0.35 + 0.45 * merge + sign * 0.4 * (1 - merge))).subtract(0, 0.45 + 0.05 * merge, 0);
            double spin = WaterChargeVisual.spin(held, charge) * sign;
            // The ring's plane holds the vertical and an axis turned about 30 degrees from the aim, so it reads as a
            // hollow ring both from the side and from in front.
            Vec3 e1 = axis.scale(Math.cos(TILT)).add(u.scale(Math.sin(TILT)));
            // A hollow ring, its plane tilted toward the viewer so it never collapses edge-on to the aim:
            // a bright pale rim all the way round and a short deeper-blue arc chasing round it.
            for (int band = 0; band < 2; band++) {
                List<Vec3> pts = new ArrayList<>(LOOP_POINTS);
                double turn = band == 0 ? 2 * Math.PI * 1.04 : 1.6;
                double a0 = spin * (band == 0 ? 1 : 1.7) + band * 1.3;
                for (int i = 0; i < LOOP_POINTS; i++) {
                    double ang = a0 + i * turn / (LOOP_POINTS - 1);
                    double rr = radius * (band == 0 ? 1.0 : 1.04);
                    pts.add(hand.add(e1.scale(Math.cos(ang) * rr)).add(v.scale(Math.sin(ang) * rr)));
                }
                b.ribbon(band == 0 ? new VfxSpec.Ribbon(pts, 0.09f, LIFE + 1, VfxRamp.VAPOR, 1.7f)
                        : WaterLook.ribbon(pts, 0.12f, LIFE + 1, WaterPhase.LIQUID, 1.4f));
            }
            b.emitter(WaterLook.spray(VfxSpec.Emitter.ring(hand, axis, (float) radius), VfxRamp.WATER,
                    WaterLook.SPRAY_SCALE * 0.7f).count(1).speed(0.03f).lifetime(8));
            if (held % 6 == 0) {
                b.emitter(WaterLook.glints(VfxSpec.Emitter.ring(hand, axis, (float) radius), 1.2f).count(3)
                        .speed(0.02f).lifetime(8));
            }
        }
        return b.build();
    }

    /**
     * Water Whip's build-up: two short whips circling the bender's body, one at shoulder and one at waist
     * height, turning in opposite directions; each is a thick rope with a wavy S-curve that trails behind a
     * bright head and grows (longer, thicker, faster) with the charge. No orb.
     */
    public static VfxSpec twinWhips(Vec3 eye, float charge, int held) {
        double length = WaterChargeVisual.whipLength(charge);
        float width = WaterChargeVisual.whipWidth(charge);
        double r = WaterChargeVisual.WHIP_ORBIT;
        double spin = WaterChargeVisual.spin(held, charge) * 0.8;
        double[] drops = {WaterChargeVisual.WHIP_SHOULDER_DROP, WaterChargeVisual.WHIP_WAIST_DROP};
        VfxSpec.Builder b = VfxSpec.builder();
        for (int k = 0; k < 2; k++) {
            double dir = k == 0 ? 1 : -1;
            double head = spin * dir + k * Math.PI;
            double arc = length / r;
            Vec3 centre = eye.subtract(0, drops[k], 0);
            List<Vec3> pts = new ArrayList<>(WHIP_POINTS);
            for (int i = 0; i < WHIP_POINTS; i++) {
                double f = i / (double) (WHIP_POINTS - 1);
                double a = head - dir * f * arc;
                double rr = r * (1.0 - 0.12 * f) + 0.1 * Math.sin(f * 6.0 + held * 0.3);
                double y = 0.18 * Math.sin(f * 5.0 - held * 0.4 * dir) + 0.12 * f * dir;
                pts.add(centre.add(Math.cos(a) * rr, y, Math.sin(a) * rr));
            }
            Collections.reverse(pts); // tail first, so the rope thins toward the tail
            b.ribbon(WaterLook.ribbon(pts, width, LIFE + 1, WaterPhase.LIQUID, 1.3f));
            b.ribbon(new VfxSpec.Ribbon(pts.subList(WHIP_POINTS / 3, WHIP_POINTS), width * 0.3f, LIFE + 1, VfxRamp.VAPOR, 1.7f));
            Vec3 tip = pts.get(WHIP_POINTS - 1);
            b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(tip, 0.1f), VfxRamp.WATER, WaterLook.SPRAY_SCALE * 0.8f)
                    .count(1 + Math.round(2 * charge)).speed(0.05f).lifetime(8));
            if (held % 6 == k * 3) {
                b.emitter(WaterLook.glints(VfxSpec.Emitter.sphere(tip, 0.25f), 1.2f).count(2).speed(0.02f).lifetime(8));
            }
        }
        return b.build();
    }
}
