package com.avatarbending.ability;

import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What an ability wants drawn - never how. Master spec 5.2: "declarative effect description -
 * emitter shape, sprite, lifetime, turbulence, color ramp, light. Abilities never touch GL."
 * A {@link ServerAbility} builds one of these and hands it to {@link AbilityContext#vfx()}; it is
 * encoded by ONE codec ({@code network.VfxSpecCodec}) and interpreted by ONE generic client
 * routine ({@code client.vfx.ClientVfxHandler}). A new ability's look is therefore pure data: no
 * new record, no packet edit, no new client branch (Plan 1D task F3, controller ruling R-VFX;
 * this replaced Plan 1B's one-record-per-effect {@code FlameTrail}, which needed four edits per
 * new effect).
 *
 * <p>A spec is a composite of three kinds of part, each in its own list:
 * <ul>
 *   <li>{@link Emitter} - a burst of particles distributed over an {@link EmitterShape};</li>
 *   <li>{@link Ribbon} - a tapered, camera-facing spline mesh through its own control points
 *       (fire whip, blade arc, jab streak);</li>
 *   <li>{@link HeatSource} - a contribution to the bloom/heat-haze post chain.</li>
 * </ul>
 *
 * <p><b>One-shot vs sustained (Plan 1D task F4, amendment F):</b> the same spec is either
 * played once ({@link VfxEmitter#play}) or run as a sustained effect
 * ({@link VfxEmitter#start}/{@link VfxEmitter#startAnchored}, then {@link VfxHandle#update}/
 * {@link VfxHandle#stop}), re-emitted every client tick until stopped. Each part documents what
 * its fields mean in the sustained case.
 *
 * <p><b>Extending it (for later tasks, e.g. F4's sustained handles / entity-anchored trails /
 * heat-haze gating):</b> add a field to a part record (plus one write and one read in the codec,
 * plus its use in the interpreter) or add a fourth part list. Keep every type here pure: only
 * {@link Vec3} / {@link ResourceLocation} (common Minecraft value types) and {@code primitive}
 * enums - {@code ClientBoundaryTest} scans this package for client references.
 *
 * <p>The size caps below bound what the decoder will allocate; the constructors enforce them
 * server-side too, so an ability that overflows one fails loudly at cast time in dev/GameTests
 * instead of disconnecting every viewer.
 */
public record VfxSpec(List<Emitter> emitters, List<Ribbon> ribbons, List<HeatSource> heatSources) {

    public static final int MAX_EMITTERS = 32;
    public static final int MAX_RIBBONS = 16;
    public static final int MAX_HEAT_SOURCES = 16;
    public static final int MAX_RIBBON_POINTS = 64;
    /** Per-emitter base count cap (before the viewer's quality factor, which is at most 1.75x). */
    public static final int MAX_BASE_COUNT = 512;
    /** 20 seconds; nothing in the bending catalogue is a longer one-shot effect. */
    public static final int MAX_LIFETIME_TICKS = 400;
    /** Longest anchor-trail history a ribbon may ask for: 2 seconds of client ticks. */
    public static final int MAX_TRAIL_TICKS = 40;

    /** The mod's own additive flame sprite: the only sprite that honours ramp, turbulence and
     *  emissive light. Any other sprite id must be a vanilla {@code SimpleParticleType}. */
    public static final ResourceLocation FLAME_EMBER = new ResourceLocation("avatarbending", "flame_ember");

    public VfxSpec {
        emitters = List.copyOf(emitters);
        ribbons = List.copyOf(ribbons);
        heatSources = List.copyOf(heatSources);
        requireAtMost(emitters.size(), MAX_EMITTERS, "emitters");
        requireAtMost(ribbons.size(), MAX_RIBBONS, "ribbons");
        requireAtMost(heatSources.size(), MAX_HEAT_SOURCES, "heat sources");
    }

    public static Builder builder() { return new Builder(); }

    /** True if any ribbon is an anchor trail - such a spec is only valid for an ANCHORED
     *  sustained effect (see {@link Ribbon#anchorTrailTicks}). */
    public boolean hasAnchorTrail() {
        for (Ribbon r : ribbons) if (r.isAnchorTrail()) return true;
        return false;
    }

    /**
     * A one-shot particle burst.
     *
     * @param shape            distribution; see {@link EmitterShape} for what origin/axis/radius mean per shape.
     * @param origin           world-space position; in an ANCHORED sustained effect, an offset
     *                         from the anchor entity's position.
     * @param axis             LINE: origin-to-end vector; CONE: jet direction; RING: plane normal;
     *                         POINT/SPHERE: unused (zero).
     * @param radius           POINT/LINE/CONE: +- positional jitter per axis; SPHERE/RING: radius.
     * @param halfAngleDegrees CONE only: spread around {@code axis}, 0-180.
     * @param sprite           particle type id: {@link #FLAME_EMBER} or a vanilla SimpleParticleType
     *                         (e.g. {@code minecraft:large_smoke}); the client skips unknown ids.
     * @param baseCount        particles at 1.0x quality, decided server-side; each viewer scales
     *                         it with {@code VfxQuality.scaleParticles} (Plan 1B amendment B).
     *                         <b>In a sustained effect (F4) this is particles PER CLIENT TICK</b>
     *                         (20/s), spread over time by the viewer's quality factor
     *                         ({@code primitive.EmissionCarry}), so its total over time scales
     *                         exactly like a one-shot's. Keep sustained bases small (1-6).
     * @param lifetimeTicks    FLAME_EMBER: base life (actual = base + up to 50% random); vanilla
     *                         sprites keep their own lifetime.
     * @param scale            FLAME_EMBER size multiplier (1.0 = a 0.5-block quad).
     * @param speed            initial speed in blocks/tick along the shape's direction.
     * @param turbulence       FLAME_EMBER curl-noise strength (0.045 = the Plan 1B default).
     * @param ramp             FLAME_EMBER colour over life.
     * @param emissive         FLAME_EMBER self-light, 0 (lit by the world) - 1 (full bright).
     */
    public record Emitter(EmitterShape shape, Vec3 origin, Vec3 axis, float radius,
                          float halfAngleDegrees, ResourceLocation sprite, int baseCount,
                          int lifetimeTicks, float scale, float speed, float turbulence,
                          VfxRamp ramp, float emissive) {
        public Emitter {
            Objects.requireNonNull(shape, "shape");
            Objects.requireNonNull(sprite, "sprite");
            Objects.requireNonNull(ramp, "ramp");
            requireFinite(origin, "origin");
            requireFinite(axis, "axis");
            requireRange(radius, 0f, 1024f, "radius");
            requireRange(halfAngleDegrees, 0f, 180f, "halfAngleDegrees");
            requireRange(baseCount, 0, MAX_BASE_COUNT, "baseCount");
            requireRange(lifetimeTicks, 1, MAX_LIFETIME_TICKS, "lifetimeTicks");
            requireRange(scale, 0f, 64f, "scale");
            requireRange(speed, -16f, 16f, "speed");
            requireRange(turbulence, 0f, 16f, "turbulence");
            requireRange(emissive, 0f, 1f, "emissive");
        }

        public static Builder of(EmitterShape shape, Vec3 origin) { return new Builder(shape, origin); }
        public static Builder point(Vec3 at) { return of(EmitterShape.POINT, at); }
        public static Builder line(Vec3 from, Vec3 to) { return of(EmitterShape.LINE, from).axis(to.subtract(from)); }
        public static Builder cone(Vec3 origin, Vec3 direction, float halfAngleDegrees) {
            return of(EmitterShape.CONE, origin).axis(direction).halfAngle(halfAngleDegrees);
        }
        public static Builder sphere(Vec3 center, float radius) { return of(EmitterShape.SPHERE, center).radius(radius); }
        public static Builder ring(Vec3 center, Vec3 normal, float radius) {
            return of(EmitterShape.RING, center).axis(normal).radius(radius);
        }

        /** Defaults: flame_ember, FIRE ramp, 8 particles, 20-tick life, scale 1, speed 0,
         *  turbulence 0.045, full-bright, zero axis/radius/angle. */
        public static final class Builder {
            private final EmitterShape shape;
            private final Vec3 origin;
            private Vec3 axis = Vec3.ZERO;
            private float radius, halfAngle;
            private ResourceLocation sprite = FLAME_EMBER;
            private int count = 8, lifetime = 20;
            private float scale = 1f, speed = 0f, turbulence = 0.045f, emissive = 1f;
            private VfxRamp ramp = VfxRamp.FIRE;

            private Builder(EmitterShape shape, Vec3 origin) { this.shape = shape; this.origin = origin; }

            public Builder axis(Vec3 v) { axis = v; return this; }
            public Builder radius(float v) { radius = v; return this; }
            public Builder halfAngle(float degrees) { halfAngle = degrees; return this; }
            public Builder sprite(ResourceLocation v) { sprite = v; return this; }
            public Builder count(int v) { count = v; return this; }
            public Builder lifetime(int ticks) { lifetime = ticks; return this; }
            public Builder scale(float v) { scale = v; return this; }
            public Builder speed(float v) { speed = v; return this; }
            public Builder turbulence(float v) { turbulence = v; return this; }
            public Builder ramp(VfxRamp v) { ramp = v; return this; }
            public Builder emissive(float v) { emissive = v; return this; }

            public Emitter build() {
                return new Emitter(shape, origin, axis, radius, halfAngle, sprite, count, lifetime,
                        scale, speed, turbulence, ramp, emissive);
            }
        }
    }

    /**
     * A tapered ribbon through its own control points (Catmull-Rom; Plan 1B amendment D - arcs are
     * the sender's to shape). Colour and alpha come from {@code ramp}, sampled hottest (t=0.1) at
     * the last point and cooler (t=0.55) at the first, times {@code brightness}
     * ({@code primitive.RibbonShading}).
     *
     * <p><b>Sustained semantics (Plan 1D task F4):</b> in a one-shot {@code play} a ribbon fades in
     * and out over {@code lifetimeTicks}. In a sustained effect it fades IN over the first half of
     * {@code lifetimeTicks}, is HELD at full strength while the effect lives, and fades OUT over
     * the second half once the effect stops/expires. In an ANCHORED sustained effect its
     * {@code points} are offsets from the anchor entity's position, followed every frame.
     *
     * @param points           2..{@link #MAX_RIBBON_POINTS} control points, caster end first -
     *                         world space, or anchor-relative offsets in an anchored effect. Must
     *                         be EMPTY for an anchor trail.
     * @param width            maximum width in blocks (the ribbon tapers to 0 at both ends).
     * @param lifetimeTicks    client ticks of the fade envelope (see above).
     * @param brightness       additive intensity multiplier, 0-4.
     * @param anchorTrailTicks 0 for an ordinary ribbon. 1..{@link #MAX_TRAIL_TICKS} makes this an
     *                         <b>anchor trail</b>: the client builds the control points from the
     *                         anchor entity's positions over the last {@code anchorTrailTicks}
     *                         client ticks (oldest first, the live position last), so the ribbon
     *                         follows the anchor's real path. Only valid in an anchored sustained
     *                         effect; the server rejects it anywhere else.
     */
    public record Ribbon(List<Vec3> points, float width, int lifetimeTicks, VfxRamp ramp, float brightness,
                         int anchorTrailTicks) {
        public Ribbon {
            points = List.copyOf(points);
            requireRange(anchorTrailTicks, 0, MAX_TRAIL_TICKS, "anchorTrailTicks");
            if (anchorTrailTicks == 0 && points.size() < 2) {
                throw new IllegalArgumentException("a ribbon needs at least 2 points");
            }
            if (anchorTrailTicks > 0 && !points.isEmpty()) {
                throw new IllegalArgumentException("an anchor trail takes its points from the anchor; pass none");
            }
            requireAtMost(points.size(), MAX_RIBBON_POINTS, "ribbon points");
            for (Vec3 p : points) requireFinite(p, "ribbon point");
            Objects.requireNonNull(ramp, "ramp");
            requireRange(width, 0f, 16f, "width");
            requireRange(lifetimeTicks, 1, MAX_LIFETIME_TICKS, "lifetimeTicks");
            requireRange(brightness, 0f, 4f, "brightness");
        }

        /** An ordinary ribbon through {@code points}. */
        public Ribbon(List<Vec3> points, float width, int lifetimeTicks, VfxRamp ramp, float brightness) {
            this(points, width, lifetimeTicks, ramp, brightness, 0);
        }

        /** A ribbon that follows the anchor entity's last {@code historyTicks} client ticks. */
        public static Ribbon anchorTrail(int historyTicks, float width, int lifetimeTicks, VfxRamp ramp,
                                         float brightness) {
            if (historyTicks < 1) throw new IllegalArgumentException("historyTicks < 1");
            return new Ribbon(List.of(), width, lifetimeTicks, ramp, brightness, historyTicks);
        }

        public boolean isAnchorTrail() {
            return anchorTrailTicks > 0;
        }

        /**
         * {@code pointCount} points from {@code from} to {@code to} (endpoints exact) with a
         * parabolic lift of {@code lift} blocks at the midpoint, perpendicular to the chord and
         * as close to world-up as possible (a natural arc, not a straight rod). A vertical chord
         * arcs sideways instead.
         */
        public static List<Vec3> arc(Vec3 from, Vec3 to, double lift, int pointCount) {
            if (pointCount < 2) throw new IllegalArgumentException("pointCount < 2");
            Vec3 chord = to.subtract(from);
            Vec3 dir = chord.lengthSqr() > 1e-12 ? chord.normalize() : new Vec3(0, 0, 1);
            Vec3 up = new Vec3(0, 1, 0);
            Vec3 perp = up.subtract(dir.scale(up.dot(dir)));
            if (perp.lengthSqr() < 1e-6) perp = dir.cross(new Vec3(1, 0, 0));
            perp = perp.normalize();
            List<Vec3> pts = new ArrayList<>(pointCount);
            for (int i = 0; i < pointCount; i++) {
                if (i == 0) { pts.add(from); continue; }
                if (i == pointCount - 1) { pts.add(to); continue; }
                double f = i / (double) (pointCount - 1);
                pts.add(from.add(chord.scale(f)).add(perp.scale(4 * f * (1 - f) * lift)));
            }
            return pts;
        }
    }

    /** A bloom/heat-haze contribution at {@code position}; {@code intensity} 0-4, summed and
     *  capped by the post chain, gated by distance and view cone per viewer
     *  ({@code primitive.HeatHazeGate}). In a sustained effect it is HELD: the haze settles at
     *  {@code intensity} instead of accumulating; in an anchored one {@code position} is an offset
     *  from the anchor. */
    public record HeatSource(Vec3 position, float intensity) {
        public HeatSource {
            requireFinite(position, "heat position");
            requireRange(intensity, 0f, 4f, "intensity");
        }
    }

    public static final class Builder {
        private final List<Emitter> emitters = new ArrayList<>();
        private final List<Ribbon> ribbons = new ArrayList<>();
        private final List<HeatSource> heat = new ArrayList<>();

        private Builder() {}

        public Builder emitter(Emitter e) { emitters.add(e); return this; }
        public Builder emitter(Emitter.Builder e) { return emitter(e.build()); }
        public Builder ribbon(Ribbon r) { ribbons.add(r); return this; }
        public Builder heat(Vec3 position, float intensity) { heat.add(new HeatSource(position, intensity)); return this; }

        public VfxSpec build() { return new VfxSpec(emitters, ribbons, heat); }
    }

    private static void requireAtMost(int size, int max, String what) {
        if (size > max) throw new IllegalArgumentException(what + " count " + size + " exceeds " + max);
    }

    private static void requireFinite(Vec3 v, String what) {
        Objects.requireNonNull(v, what);
        if (!Double.isFinite(v.x) || !Double.isFinite(v.y) || !Double.isFinite(v.z)) {
            throw new IllegalArgumentException(what + " is not finite: " + v);
        }
    }

    private static void requireRange(float v, float min, float max, String what) {
        // Written so NaN fails too.
        if (!(v >= min && v <= max)) throw new IllegalArgumentException(what + " " + v + " outside [" + min + ", " + max + "]");
    }

    private static void requireRange(int v, int min, int max, String what) {
        if (v < min || v > max) throw new IllegalArgumentException(what + " " + v + " outside [" + min + ", " + max + "]");
    }
}
