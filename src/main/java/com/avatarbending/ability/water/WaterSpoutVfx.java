package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole particle side of #11 Water Spout as data in ONE place (the column itself is a mesh,
 * {@code client/water/WaterBodyRenderer.column}): spray thrown off the flared foot, a crown of
 * droplets at the top, a coiling ribbon wound round the pillar, the maelstrom's turning rim and
 * eye, the drill's spinning bore, and the splash when a spout lets go.
 *
 * <p>The sustained shapes ({@link #spout}, {@link #maelstrom}) are re-sent every 2 ticks in world
 * space and their counts are PER CLIENT TICK, so they stay small; {@code age} turns the coil.
 */
public final class WaterSpoutVfx {
    private static final float DROP_SCALE = 2.6f;

    private WaterSpoutVfx() {}

    /** The standing pillar from {@code base} up {@code height} blocks: foot spray, crown, coil ribbon. */
    public static VfxSpec spout(Vec3 base, double height, WaterPhase phase, int age) {
        double h = clampHeight(height);
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 top = base.add(0, h, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        // The foot: spray thrown outward along the surface, and a ring of churn.
        b.emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.15, 0), up, 0.95f), ramp)
                .count(n(9)).speed(0.07f).scale(px(0.7f)).lifetime(10).turbulence(0.05f));
        b.emitter(drop(VfxSpec.Emitter.cone(base.add(0, 0.1, 0), up, 75f), ramp)
                .count(n(8)).speed(0.16f).scale(px(0.55f)).lifetime(14));
        b.emitter(drop(VfxSpec.Emitter.sphere(base.add(0, 0.3, 0), 0.9f), VfxRamp.VAPOR)
                .count(n(4)).speed(0.02f).scale(px(1.2f)).lifetime(18).turbulence(0.06f));
        // The crown: a fountain of drops thrown up and out of the top, falling back round the bender.
        b.emitter(drop(VfxSpec.Emitter.cone(top, up, 55f), ramp)
                .count(n(10)).speed(0.2f).scale(px(0.5f)).lifetime(16));
        b.emitter(drop(VfxSpec.Emitter.ring(top.add(0, 0.1, 0), up, 0.7f), ramp)
                .count(n(6)).speed(0.1f).scale(px(0.6f)).lifetime(12));
        // The coil: a ribbon winding round the pillar like a snake, turning with age.
        b.ribbon(new VfxSpec.Ribbon(helix(base, h, age * 0.28, 1.15), 0.2f, 4, ramp, 0.9f));
        b.ribbon(new VfxSpec.Ribbon(helix(base, h, age * 0.28 + Math.PI, 1.15), 0.16f, 4, ramp, 0.8f));
        return b.build();
    }

    /** A whirlpool of {@code radius} on the water at {@code centre}: a turning rim, a churning eye. */
    public static VfxSpec maelstrom(Vec3 centre, double radius, WaterPhase phase, int age) {
        float r = (float) Math.max(0.5, Math.min(8.0, radius));
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 surface = centre.add(0, 0.35, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < 3; i++) {
            float rr = r * (1f - 0.3f * i);
            b.emitter(drop(VfxSpec.Emitter.ring(surface, up, rr), ramp)
                    .count(n(12 - 2 * i)).speed(0.03f).scale(px(0.65f)).lifetime(8));
            b.ribbon(new VfxSpec.Ribbon(spiral(surface, rr, age * (0.22 + 0.08 * i), i * 2.1), 0.28f - 0.05f * i, 4,
                    ramp, 0.85f));
        }
        b.emitter(drop(VfxSpec.Emitter.sphere(surface, 0.7f), VfxRamp.VAPOR)
                .count(n(5)).speed(0.04f).scale(px(1.3f)).lifetime(16).turbulence(0.08f));
        b.emitter(drop(VfxSpec.Emitter.cone(surface, up, 35f), ramp)
                .count(n(6)).speed(0.18f).scale(px(0.55f)).lifetime(14));
        return b.build();
    }

    /** The bore: the spinning column projected from the hands to where the water stops. */
    public static VfxSpec drill(Vec3 from, Vec3 to, WaterPhase phase, int age) {
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 axis = to.subtract(from);
        double len = axis.length();
        if (!(len > 1e-3) || !Double.isFinite(len)) axis = new Vec3(0, 0, 1);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(drop(VfxSpec.Emitter.line(from, to).radius(0.2f), ramp)
                .count(n(20)).speed(0.05f).scale(px(0.7f)).lifetime(10));
        for (int k = 0; k < 3; k++) {
            b.ribbon(new VfxSpec.Ribbon(coil(from, to, age * 0.5 + k * 2.0944, 0.45), 0.22f, 6, ramp, 0.9f));
        }
        b.emitter(drop(VfxSpec.Emitter.cone(to, axis.scale(-1), 60f), VfxRamp.VAPOR)
                .count(n(16)).speed(0.22f).scale(px(0.8f)).lifetime(16).turbulence(0.05f));
        b.emitter(drop(VfxSpec.Emitter.sphere(to, 0.5f), ramp).count(n(14)).speed(0.14f).scale(px(0.55f)).lifetime(14));
        return b.build();
    }

    /** A block bored out: grit and spray where it stood. */
    public static VfxSpec bore(Vec3 at) {
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.5f), VfxRamp.WATER)
                        .count(n(10)).speed(0.18f).scale(px(0.5f)).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(at, 0.4f), VfxRamp.VAPOR)
                        .count(n(5)).speed(0.05f).scale(px(1.1f)).lifetime(18).turbulence(0.06f))
                .build();
    }

    /** The first rise: water gathering into the foot and shooting up the column. */
    public static VfxSpec rise(Vec3 base, double height, WaterPhase phase) {
        double h = clampHeight(height);
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(base.add(0, 0.3, 0), 1.6f), ramp)
                        .count(n(30)).speed(-0.08f).scale(px(0.6f)).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.line(base, base.add(0, h, 0)).radius(0.45f), ramp)
                        .count(n(30)).speed(0.1f).scale(px(0.6f)).lifetime(12))
                .build();
    }

    /** The spout lets go: its water falls out of the air. */
    public static VfxSpec collapse(Vec3 base, double height, WaterPhase phase) {
        double h = clampHeight(height);
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.line(base, base.add(0, h, 0)).radius(0.6f), ramp)
                        .count(n(40)).speed(0.03f).scale(px(0.6f)).lifetime(18))
                .emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.2, 0), new Vec3(0, 1, 0), 1.1f), ramp)
                        .count(n(24)).speed(0.18f).scale(px(0.6f)).lifetime(14))
                .build();
    }

    // ---- geometry ------------------------------------------------------------------------------

    /** Two turns of a helix of height {@code h} round the axis through {@code base}, radius tapering up. */
    static List<Vec3> helix(Vec3 base, double h, double phase, double turns) {
        int points = 16;
        List<Vec3> pts = new ArrayList<>(points + 1);
        for (int i = 0; i <= points; i++) {
            double f = (double) i / points;
            double a = phase + f * turns * 2 * Math.PI * 2;
            double r = SpoutMath.pillarRadius(f) + 0.12;
            pts.add(base.add(Math.cos(a) * r, f * h, Math.sin(a) * r));
        }
        return pts;
    }

    /** An inward spiral on the surface from radius {@code r} to the eye. */
    static List<Vec3> spiral(Vec3 centre, double r, double phase, double offset) {
        int points = 20;
        List<Vec3> pts = new ArrayList<>(points + 1);
        for (int i = 0; i <= points; i++) {
            double f = (double) i / points;
            double a = phase + offset + f * 2.2 * Math.PI;
            double rr = r * (1 - 0.85 * f);
            pts.add(centre.add(Math.cos(a) * rr, -0.15 * f, Math.sin(a) * rr));
        }
        return pts;
    }

    /** A strand wound round the line from {@code from} to {@code to}. */
    static List<Vec3> coil(Vec3 from, Vec3 to, double phase, double radius) {
        Vec3 axis = to.subtract(from);
        double len = axis.length();
        Vec3 d = len > 1e-6 && Double.isFinite(len) ? axis.scale(1.0 / len) : new Vec3(0, 0, 1);
        Vec3 h = Math.abs(d.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = d.cross(h).normalize();
        Vec3 v = d.cross(u).normalize();
        int points = 14;
        List<Vec3> pts = new ArrayList<>(points + 1);
        for (int i = 0; i <= points; i++) {
            double f = (double) i / points;
            double a = phase + f * 3.0 * 2 * Math.PI;
            double rr = radius * (0.5 + 0.5 * f);
            pts.add(from.add(axis.scale(f)).add(u.scale(Math.cos(a) * rr)).add(v.scale(Math.sin(a) * rr)));
        }
        return pts;
    }

    private static double clampHeight(double h) {
        return Double.isFinite(h) ? Math.max(0.5, Math.min(SpoutMath.MAX_HEIGHT + 1.0, h)) : 1.0;
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static float px(float scale) { return Math.max(0f, Math.min(64f, scale * DROP_SCALE)); }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }
}
