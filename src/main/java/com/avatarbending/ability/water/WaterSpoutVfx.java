package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.SpoutColumnLook;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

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

    /** The standing pillar from {@code base} up {@code height} blocks: spray at the foot and the crown (the coil is the mesh). */
    public static VfxSpec spout(Vec3 base, double height, WaterPhase phase, int age) {
        double h = clampHeight(height);
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 top = base.add(0, h, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        // The foot: spray thrown outward along the surface and a ring of churn.
        // The splash ring: a flat ring of churn at the show's 1.2-block radius, drops skating outward along the surface.
        b.emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.1, 0), up, (float) SpoutColumnLook.SPLASH_RING_RADIUS), VfxRamp.VAPOR)
                .count(n(8)).speed(0.03f).scale(px(0.6f)).lifetime(10).turbulence(0.02f));
        b.emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.15, 0), up, (float) SpoutColumnLook.SPLASH_RING_RADIUS), ramp)
                .count(n(7)).speed(0.07f).scale(px(0.5f)).lifetime(10).turbulence(0.05f));
        b.emitter(drop(VfxSpec.Emitter.cone(base.add(0, 0.1, 0), up, 75f), ramp)
                .count(n(6)).speed(0.16f).scale(px(0.4f)).lifetime(14));
        b.emitter(drop(VfxSpec.Emitter.sphere(base.add(0, 0.3, 0), 0.9f), VfxRamp.VAPOR)
                .count(n(3)).speed(0.02f).scale(px(0.9f)).lifetime(16).turbulence(0.06f));
        // The crown: a fountain of drops thrown up and out of the top, falling back round the bender.
        b.emitter(drop(VfxSpec.Emitter.cone(top.add(0, 0.2, 0), up, 55f), ramp)
                .count(n(7)).speed(0.2f).scale(px(0.38f)).lifetime(16));
        b.emitter(drop(VfxSpec.Emitter.ring(top.add(0, 0.1, 0), up, 0.8f), ramp)
                .count(n(5)).speed(0.1f).scale(px(0.45f)).lifetime(12));
        return b.build();
    }

    /** A whirlpool of {@code radius} on the water at {@code centre}: spray off the turning rim, a churning eye. */
    public static VfxSpec maelstrom(Vec3 centre, double radius, WaterPhase phase, int age) {
        float r = (float) Math.max(0.5, Math.min(8.0, radius));
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 surface = centre.add(0, 0.55, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(drop(VfxSpec.Emitter.ring(surface, up, r), ramp)
                .count(n(10)).speed(0.05f).scale(px(0.45f)).lifetime(9));
        b.emitter(drop(VfxSpec.Emitter.ring(surface, up, r * 0.6f), ramp)
                .count(n(7)).speed(0.03f).scale(px(0.4f)).lifetime(8));
        b.emitter(drop(VfxSpec.Emitter.sphere(surface, 0.6f), VfxRamp.VAPOR)
                .count(n(4)).speed(0.04f).scale(px(1.0f)).lifetime(16).turbulence(0.08f));
        b.emitter(drop(VfxSpec.Emitter.cone(surface, up, 35f), ramp)
                .count(n(5)).speed(0.18f).scale(px(0.4f)).lifetime(14));
        return b.build();
    }

    /**
     * The Avatar State's travelling funnel at {@code base}: spray thrown off the widening rim at three heights, a
     * mist at the crown and a churn at the foot. The body is the renderer's mesh.
     */
    public static VfxSpec tornado(Vec3 base, WaterPhase phase, int age) {
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 up = new Vec3(0, 1, 0);
        double h = SpoutMath.TORNADO_HEIGHT;
        VfxSpec.Builder b = VfxSpec.builder();
        for (double f : new double[] {0.25, 0.6, 0.95}) {
            b.emitter(drop(VfxSpec.Emitter.ring(base.add(0, f * h, 0), up, (float) SpoutMath.tornadoRadius(f)), ramp)
                    .count(n(6)).speed(0.07f).scale(px(0.5f)).lifetime(9));
        }
        b.emitter(drop(VfxSpec.Emitter.ring(base.add(0, 0.2, 0), up, 1.2f), VfxRamp.VAPOR)
                .count(n(5)).speed(0.05f).scale(px(1.0f)).lifetime(14).turbulence(0.06f));
        b.emitter(drop(VfxSpec.Emitter.cone(base.add(0, h, 0), up, 50f), ramp)
                .count(n(5)).speed(0.18f).scale(px(0.42f)).lifetime(14));
        return b.build();
    }

    /** The bore's spray: grit and water flung back off the tip of the drill, a mist along its length. */
    public static VfxSpec drill(Vec3 from, Vec3 to, WaterPhase phase, int age) {
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 axis = to.subtract(from);
        double len = axis.length();
        if (!(len > 1e-3) || !Double.isFinite(len)) axis = new Vec3(0, 0, 1);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(drop(VfxSpec.Emitter.line(from, to).radius(0.35f), ramp)
                .count(n(8)).speed(0.06f).scale(px(0.4f)).lifetime(9));
        b.emitter(drop(VfxSpec.Emitter.cone(to, axis.scale(-1), 60f), VfxRamp.VAPOR)
                .count(n(10)).speed(0.22f).scale(px(0.6f)).lifetime(14).turbulence(0.05f));
        b.emitter(drop(VfxSpec.Emitter.sphere(to, 0.5f), ramp).count(n(10)).speed(0.14f).scale(px(0.4f)).lifetime(12));
        return b.build();
    }

    /**
     * The drill biting its face: the water jet hammers the stone and throws grit and a dust cloud back out of the
     * hole, away from the face along {@code normal}. Re-sent every couple of ticks while the bore advances.
     */
    public static VfxSpec contact(Vec3 at, Vec3 normal) {
        Vec3 out = normal == null || normal.lengthSqr() < 1e-8 ? new Vec3(0, 0, -1) : normal.normalize();
        Vec3 face = at.add(out.scale(0.1));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.cone(face, out, 55f), VfxRamp.VAPOR)
                        .count(n(14)).speed(0.1f).scale(px(1.5f)).lifetime(18).turbulence(0.05f))
                .emitter(drop(VfxSpec.Emitter.cone(face, out, 70f), VfxRamp.WATER)
                        .count(n(16)).speed(0.24f).scale(px(0.5f)).lifetime(12))
                .emitter(drop(VfxSpec.Emitter.sphere(face, 0.45f), VfxRamp.ICE)
                        .count(n(8)).speed(0.18f).scale(px(0.35f)).lifetime(10).emissive(0.3f))
                .build();
    }

    /** Frozen rain's cold: a few glints in the field, nothing that hazes the view. */
    public static VfxSpec frozenRain(Vec3 centre, double radius) {
        float r = (float) Math.max(1.0, Math.min(10.0, radius));
        return VfxSpec.builder()
                .emitter(drop(VfxSpec.Emitter.sphere(centre, r), VfxRamp.ICE)
                        .count(n(3)).speed(0f).scale(px(0.22f)).lifetime(14).emissive(0.5f))
                .build();
    }

    /**
     * Frozen rain's cold plus the frost flash: for about 0.3 s round the tick the drops stop ({@code settle}), a
     * burst of frost glitter across the field.
     */
    public static VfxSpec frozenRain(Vec3 centre, double radius, int age, int settle) {
        float r = (float) Math.max(1.0, Math.min(10.0, radius));
        VfxSpec.Builder b = VfxSpec.builder();
        for (VfxSpec.Emitter e : frozenRain(centre, radius).emitters()) b.emitter(e);
        if (age >= settle - 2 && age <= settle + 4) {
            b.emitter(drop(VfxSpec.Emitter.sphere(centre, r), VfxRamp.ICE)
                    .count(n(40)).speed(0.01f).scale(px(0.3f)).lifetime(8).emissive(0.9f));
        }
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

    private static double clampHeight(double h) {
        return Double.isFinite(h) ? Math.max(0.5, Math.min(SpoutMath.AVATAR_MAX_HEIGHT + 1.0, h)) : 1.0;
    }

    private static VfxSpec.Emitter.Builder drop(VfxSpec.Emitter.Builder b, VfxRamp ramp) {
        return b.sprite(WaterVfx.SPRITE).ramp(ramp).emissive(0f).turbulence(0.02f);
    }

    private static float px(float scale) { return Math.max(0f, Math.min(64f, scale * DROP_SCALE)); }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }
}
