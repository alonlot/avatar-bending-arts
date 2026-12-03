package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterSplashRules;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Water's shared visual vocabulary on the VFX engine (the water look pass): the beats every water
 * family is built from, so a stream, a bullet, a whip and a ward read as one element - the single
 * place that decides how water and ice look. Pure data (VfxSpec parts); the family helpers
 * ({@link StreamTheWaterVfx}, {@link WaterProjectileVfx}, {@link WaterWhipVfx},
 * {@link WaterWardVfx}) compose these.
 *
 * <ul>
 *   <li><b>Spray and mist</b> ({@link VfxSprite#SPRAY}, {@link VfxSprite#MIST}) replace the old tiny
 *       droplet sprite wherever the water must read at 6-12 blocks: a spray droplet is about
 *       {@value #SPRAY_SCALE} x 0.14 = a third of a block, a mist puff about a block.</li>
 *   <li><b>Ribbons</b> in the WATER ramp are drawn by the engine as textured, scrolling water with a
 *       foam edge and a bright core ({@code client/vfx/RibbonRenderer}); in the ICE ramp as crisp
 *       ice with a thin glint. {@link #ribbon} sets the water widths that read at distance.</li>
 *   <li><b>Glow is for ice only.</b> Water never glows ({@code emissive 0}, liquid meshes are drawn
 *       un-bloomed); ice glints, frost flashes and shard sparks are emissive and bloom.</li>
 *   <li><b>Splash</b> ({@link #splash}): a crown of spray, a foam ring spreading over the struck
 *       surface, thrown droplets, mist and a wet patch; <b>shatter</b> ({@link #shatter}): tumbling
 *       ice chips, sparks, a frost puff, a glint flash, a frost ring and a frost mark on the face.
 *       Heavy impacts add a light camera shake.</li>
 * </ul>
 * {@code power} is 0..1 everywhere (how big or heavy) and is clamped.
 */
public final class WaterLook {
    /** Spray droplet scale: the sprite is 0.14 x scale blocks. */
    public static final float SPRAY_SCALE = 2.5f;
    /** Mist puff scale: the sprite is 0.5 x scale blocks. */
    public static final float MIST_SCALE = 1.6f;
    /** Ice chip scale: the sprite is 0.1 x scale blocks. */
    public static final float CHIP_SCALE = 2.6f;
    /** How long a wet mark stays on a block (ticks) and its frost counterpart. */
    public static final int WET_TICKS = 140;
    public static final int FROST_TICKS = 360;

    private WaterLook() {}

    // ------------------------------------------------------------------ emitters

    /** Water spray on the given emitter shape: droplet clusters that arc and fall. */
    public static VfxSpec.Emitter.Builder spray(VfxSpec.Emitter.Builder shape, VfxRamp ramp, float scale) {
        return shape.sprite(VfxSprite.SPRAY.id()).ramp(ramp).scale(scale).emissive(0f).turbulence(0.02f);
    }

    /** Liquid spray with the standard size. */
    public static VfxSpec.Emitter.Builder spray(VfxSpec.Emitter.Builder shape) {
        return spray(shape, VfxRamp.WATER, SPRAY_SCALE);
    }

    /** Soft mist or steam puffs. */
    public static VfxSpec.Emitter.Builder mist(VfxSpec.Emitter.Builder shape, float scale) {
        return shape.sprite(VfxSprite.MIST.id()).ramp(VfxRamp.VAPOR).scale(scale).emissive(0f).turbulence(0.03f);
    }

    /** Tumbling ice chips under gravity. */
    public static VfxSpec.Emitter.Builder chips(VfxSpec.Emitter.Builder shape, float scale) {
        return shape.sprite(VfxSprite.DEBRIS.id()).ramp(VfxRamp.ICE).scale(scale).emissive(0f).turbulence(0f);
    }

    /** Cold sparkle streaks: emissive, so they bloom (the one glowing part of water's look). */
    public static VfxSpec.Emitter.Builder glints(VfxSpec.Emitter.Builder shape, float scale) {
        return shape.sprite(VfxSprite.SPARK.id()).ramp(VfxRamp.ICE).scale(scale).emissive(1f).turbulence(0f);
    }

    /** A ribbon of water or ice at a width that reads at fighting distance. */
    public static VfxSpec.Ribbon ribbon(List<Vec3> points, float width, int lifetimeTicks, WaterPhase phase,
                                        float brightness) {
        return new VfxSpec.Ribbon(points, Math.min(16f, width), lifetimeTicks, WaterVfx.ramp(phase),
                Math.max(0f, Math.min(4f, brightness)));
    }

    // ------------------------------------------------------------------ impacts

    /**
     * Liquid hitting a surface at {@code point} whose outward normal is {@code normal}: a crown of
     * spray thrown out of the face, a foam ring spreading across it, a burst of droplets, a puff of
     * mist and a wet mark. {@code heavy} adds a camera jolt for viewers nearby.
     */
    public static VfxSpec.Builder splash(VfxSpec.Builder b, Vec3 point, Vec3 normal, float power, boolean heavy) {
        float p = clamp(power);
        Vec3 n = unit(normal);
        Vec3 face = point.add(n.scale(0.06));
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, face).axis(n).radius(1.0f + 1.1f * p).length(0.5f)
                        .lifetime(9).ramp(VfxRamp.WATER))
                // The crown: spray thrown up and out of the face in a ring.
                .emitter(spray(VfxSpec.Emitter.ring(face, n, 0.3f + 0.3f * p))
                        .count(n(16 + 12 * p)).speed(0.15f + 0.06f * p).lifetime(18))
                .emitter(spray(VfxSpec.Emitter.cone(face, n.add(0, 0.2, 0), 50f))
                        .count(n(18 + 12 * p)).speed(0.3f + 0.1f * p).lifetime(22))
                // The body of the burst.
                .emitter(spray(VfxSpec.Emitter.sphere(point, 0.12f + 0.12f * p), VfxRamp.WATER, SPRAY_SCALE * 1.2f)
                        .count(n(14 + 14 * p)).speed(0.2f + 0.08f * p).lifetime(20))
                .emitter(mist(VfxSpec.Emitter.sphere(point, 0.3f + 0.2f * p), MIST_SCALE)
                        .count(n(2 + 2 * p)).speed(0.03f).lifetime(20))
                .decal(point, n, 0.5f + 0.5f * p, DecalKind.WET, WET_TICKS);
        if (heavy) b.shake(point, 0.16f + 0.2f * p, 12f + 10f * p);
        return b;
    }

    /**
     * The clean splash (fight-feel spec 1.7): {@link WaterSplashRules#blobCount} big solid blobs ({@link VfxSprite#BLOB}: one
     * shape, three flat tones and a bright edge) thrown out of the struck face, and a flat ring that snaps across it. Every part
     * is gone within {@link WaterSplashRules#MAX_LIFE_TICKS} ticks; no spray, no mist, no wet decal: nothing is left on the floor.
     */
    public static VfxSpec.Builder cleanSplash(VfxSpec.Builder b, Vec3 point, Vec3 normal, float power, boolean heavy) {
        float p = clamp(power);
        Vec3 n = unit(normal);
        Vec3 face = point.add(n.scale(0.06));
        int blobs = WaterSplashRules.blobCount(p);
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, face).axis(n).radius(0.9f + 0.9f * p).length(0.35f)
                        .lifetime(WaterSplashRules.RING_LIFE_TICKS).ramp(VfxRamp.WATER))
                // The big blobs: most thrown out of the face in a fan, the rest straight up.
                .emitter(blob(VfxSpec.Emitter.cone(face, n.add(0, 0.25, 0), 60f), 2.6f + 1.0f * p)
                        .count(Math.max(1, blobs - blobs / 3)).speed(0.2f + 0.08f * p))
                .emitter(blob(VfxSpec.Emitter.sphere(point, 0.15f + 0.1f * p), 3.2f + 1.0f * p)
                        .count(Math.max(1, blobs / 3)).speed(0.11f + 0.05f * p));
        if (heavy) b.shake(point, 0.16f + 0.2f * p, 12f + 10f * p);
        return b;
    }

    /** A big solid water blob that arcs and falls ({@link VfxSprite#BLOB}), gone within {@link WaterSplashRules#MAX_LIFE_TICKS}. */
    public static VfxSpec.Emitter.Builder blob(VfxSpec.Emitter.Builder shape, float scale) {
        return shape.sprite(VfxSprite.BLOB.id()).ramp(VfxRamp.WATER).scale(scale).emissive(0f).turbulence(0f)
                .lifetime(WaterSplashRules.BLOB_LIFE_TICKS);
    }

    /**
     * A radial burst of {@code count} short water spikes: thin tapered ribbons from just off {@code point},
     * fanned round {@code normal} (tilted about 55 degrees off it so they flare out of the struck face), each
     * about {@code length} blocks long (every other one shorter).
     */
    public static VfxSpec.Builder spikes(VfxSpec.Builder b, Vec3 point, Vec3 normal, int count, float length) {
        Vec3 n = unit(normal);
        Vec3 u = Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0).cross(n).normalize() : new Vec3(1, 0, 0).cross(n).normalize();
        Vec3 v = n.cross(u);
        double tilt = Math.toRadians(55);
        for (int i = 0; i < count; i++) {
            double a = 2 * Math.PI * i / count + (i % 2) * 0.2;
            Vec3 d = u.scale(Math.cos(a) * Math.sin(tilt)).add(v.scale(Math.sin(a) * Math.sin(tilt)))
                    .add(n.scale(Math.cos(tilt)));
            double len = length * (i % 2 == 0 ? 1.0 : 0.7);
            b.ribbon(new VfxSpec.Ribbon(java.util.List.of(point.add(d.scale(0.1)), point.add(d.scale(len * 0.5)),
                    point.add(d.scale(len))), 0.16f, 7, VfxRamp.WATER, 1.5f));
        }
        return b;
    }

    /**
     * Ice shattering at {@code point} (struck face normal {@code normal}): tumbling chips, bright
     * sparks, a puff of frost, a glint flash, a frost ring spreading over the face and a frost mark.
     * {@code heavy} adds a camera jolt.
     */
    public static VfxSpec.Builder shatter(VfxSpec.Builder b, Vec3 point, Vec3 normal, float power, boolean heavy) {
        float p = clamp(power);
        Vec3 n = unit(normal);
        Vec3 face = point.add(n.scale(0.06));
        b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(0.5f + 0.5f * p).lifetime(5).ramp(VfxRamp.ICE))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, face).axis(n).radius(1.0f + 1.0f * p).length(0.4f)
                        .lifetime(8).ramp(VfxRamp.ICE))
                .emitter(chips(VfxSpec.Emitter.sphere(point, 0.1f + 0.1f * p), CHIP_SCALE)
                        .count(n(22 + 16 * p)).speed(0.24f + 0.08f * p).lifetime(24))
                .emitter(chips(VfxSpec.Emitter.cone(face, n, 55f), CHIP_SCALE * 0.85f)
                        .count(n(12 + 8 * p)).speed(0.32f).lifetime(22))
                .emitter(glints(VfxSpec.Emitter.sphere(point, 0.1f), 1.7f)
                        .count(n(12 + 10 * p)).speed(0.34f + 0.12f * p).lifetime(14))
                .emitter(mist(VfxSpec.Emitter.sphere(point, 0.25f + 0.2f * p), MIST_SCALE * 1.2f)
                        .count(n(3 + 3 * p)).speed(0.04f).lifetime(26))
                .decal(point, n, 0.5f + 0.5f * p, DecalKind.FROST, FROST_TICKS);
        if (heavy) b.shake(point, 0.18f + 0.22f * p, 12f + 10f * p);
        return b;
    }

    /** The impact of a thrown body: a splash for liquid, a shatter for ice, a puff for vapour. */
    public static VfxSpec.Builder impact(VfxSpec.Builder b, Vec3 point, Vec3 normal, WaterPhase phase, float power,
                                         boolean heavy) {
        return switch (phase) {
            case LIQUID -> cleanSplash(b, point, normal, power, heavy);
            case ICE -> shatter(b, point, normal, power, heavy);
            case VAPOR -> b.emitter(mist(VfxSpec.Emitter.sphere(point, 0.3f), MIST_SCALE * 1.4f)
                    .count(n(12 + 8 * clamp(power))).speed(0.05f).lifetime(30));
        };
    }

    /** A crack of water through the air (a whip's end, a clap of the palms): a ring and a spray burst. */
    public static VfxSpec.Builder crack(VfxSpec.Builder b, Vec3 at, Vec3 heading, WaterPhase phase, float power) {
        float p = clamp(power);
        Vec3 h = unit(heading);
        VfxRamp ramp = WaterVfx.ramp(phase);
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at).axis(h).radius(0.9f + 0.7f * p).length(0.35f).lifetime(6)
                .ramp(ramp))
                .emitter(spray(VfxSpec.Emitter.ring(at, h, 0.25f + 0.15f * p), ramp, SPRAY_SCALE)
                        .count(n(16 + 8 * p)).speed(0.2f).lifetime(14))
                .emitter(spray(VfxSpec.Emitter.cone(at, h, 32f), ramp, SPRAY_SCALE)
                        .count(n(12 + 8 * p)).speed(0.36f).lifetime(16));
        if (phase == WaterPhase.ICE) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.3f + 0.3f * p).lifetime(4).ramp(VfxRamp.ICE))
                    .emitter(glints(VfxSpec.Emitter.sphere(at, 0.15f), 1.5f).count(n(10 + 6 * p)).speed(0.3f)
                            .lifetime(12));
        }
        return b;
    }

    // ------------------------------------------------------------------ held masses and trails

    /**
     * The sustained look around a held body of water: droplets beading and shedding off its skin
     * (big enough to see), a few flung round with the swirl, drips off the bottom and nothing
     * more (a haze of mist around a body reads as fog); ice is a sparkle of glints and cold mist instead.
     */
    public static VfxSpec.Builder shed(VfxSpec.Builder b, Vec3 center, float radius, WaterPhase phase, float size,
                                       int tick) {
        float s = Math.max(0.2f, Math.min(4f, size));
        double a = tick * 0.21;
        Vec3 normal = new Vec3(Math.sin(a) * 0.6, 1, Math.cos(a) * 0.6).normalize();
        if (phase == WaterPhase.ICE) {
            b.emitter(glints(VfxSpec.Emitter.sphere(center, radius * 1.05f), 1.3f)
                    .count(n(1 + s)).speed(0.01f).lifetime(8));
            // The cold breath is one puff every third tick: no empty emitter on the others.
            if (tick % 3 == 0) {
                b.emitter(mist(VfxSpec.Emitter.sphere(center, radius * 1.2f), MIST_SCALE * 0.7f)
                        .count(1).speed(0.012f).lifetime(14));
            }
            return b;
        }
        if (phase == WaterPhase.VAPOR) {
            return b.emitter(mist(VfxSpec.Emitter.sphere(center, radius * 1.1f), MIST_SCALE)
                    .count(n(1 + s)).speed(0.015f).lifetime(18));
        }
        return b.emitter(spray(VfxSpec.Emitter.sphere(center, radius * 1.1f), VfxRamp.WATER, SPRAY_SCALE)
                        .count(n(0.5f + 0.6f * s)).speed(0.03f).lifetime(10))
                .emitter(spray(VfxSpec.Emitter.ring(center, normal, radius * 1.15f), VfxRamp.WATER, SPRAY_SCALE * 1.1f)
                        .count(1).speed(0.07f).lifetime(12))
                .emitter(spray(VfxSpec.Emitter.cone(center.add(0, -radius * 0.9, 0), new Vec3(0, -1, 0), 25f),
                        VfxRamp.WATER, SPRAY_SCALE).count(1).speed(0.04f).lifetime(18));
    }

    /**
     * The spray a thrown body leaves: shed off the skin, a trail densest right behind it (smeared
     * along each tick's move) and a wake of mist; ice is a glint trail and a thin cold breath.
     */
    public static VfxSpec.Builder flight(VfxSpec.Builder b, WaterPhase phase, float size) {
        float s = Math.max(0.2f, Math.min(4f, size));
        if (phase == WaterPhase.ICE) {
            return b.emitter(glints(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.3f * s), 1.4f)
                            .count(n(3 + 2 * s)).speed(0.01f).lifetime(8))
                    .emitter(glints(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.12f * s), 1.2f)
                            .count(n(4 + 3 * s)).speed(0.02f).lifetime(12))
                    .emitter(mist(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.2f * s), MIST_SCALE)
                            .count(n(1 + s)).speed(0.012f).lifetime(16));
        }
        if (phase == WaterPhase.VAPOR) {
            return b.emitter(mist(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.2f * s), MIST_SCALE * 1.2f)
                    .count(n(3 + s)).speed(0.02f).lifetime(22));
        }
        return b.emitter(spray(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.3f * s), VfxRamp.WATER, SPRAY_SCALE)
                        .count(n(4 + 2 * s)).speed(0.03f).lifetime(10))
                .emitter(spray(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.14f * s), VfxRamp.WATER, SPRAY_SCALE * 0.9f)
                        .count(n(7 + 3 * s)).speed(0.03f).lifetime(14))
                .emitter(mist(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.22f * s), MIST_SCALE)
                        .count(1).speed(0.012f).lifetime(10))
                .emitter(spray(VfxSpec.Emitter.cone(new Vec3(0, -0.2 * s, 0), new Vec3(0, -1, 0), 35f), VfxRamp.WATER,
                        SPRAY_SCALE).count(n(1 + s)).speed(0.06f).lifetime(18));
    }

    // ------------------------------------------------------------------ marks

    /** A frost mark on a face, and the ring of cold spreading from it. */
    public static VfxSpec.Builder frost(VfxSpec.Builder b, Vec3 point, Vec3 normal, float halfSize) {
        Vec3 n = unit(normal);
        return b.decal(point, n, Math.max(0.1f, Math.min(4f, halfSize)), DecalKind.FROST, FROST_TICKS)
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point.add(n.scale(0.05))).axis(n)
                        .radius(Math.max(0.5f, halfSize * 1.6f)).length(0.35f).lifetime(10).ramp(VfxRamp.ICE));
    }

    // ------------------------------------------------------------------ helpers

    static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }

    static Vec3 unit(Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return new Vec3(0, 1, 0);
        return v.normalize();
    }
}
