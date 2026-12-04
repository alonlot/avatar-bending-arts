package com.avatarbending.world.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.earth.DustCloudLookMath;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Every particle Dust Cloud (earth spec #10) emits - the stamps and the cloud, the summoned storm,
 * the dust-stepping pillars - in ONE class so the VFX toolkit can re-skin it here.
 *
 * <p>Look (earth look pass): the body of the cloud and of the storm is the toolkit's soft SMOKE and
 * DUST sprites in the ground block's own colour ({@link EarthLook#cloudBody}, {@link EarthLook#billow},
 * {@link EarthLook#swirl}): big puffs that swell and thin out, so the cloud billows instead of
 * showing as a grainy curtain of points; the storm is a visible turning ring of dust round the bender
 * with a banded RING mesh. The block's own vanilla crumbs and falling dust stay (P-14).
 *
 * <p>Intent: the shimmy shakes a burst of grit out of the ground under each stamp, then the cloud
 * billows out and hangs as a dense, churning mass of the ground's colour; the storm is a tight
 * spinning ring of grit round the bender; dust-stepping is near silent - a puff where each thin
 * pillar leaves the ground and a little grit off its top under the foot.
 */
public final class DustCloudVfx {
    private DustCloudVfx() {}

    /** {@code count} soft smoke puffs of the block's dust colour round {@code at}, within about {@code spread}. */
    static void puffs(ServerLevel level, Vec3 at, BlockState state, int count, double spread, double spreadY) {
        if (state.isAir()) return;
        EarthLook.cloud(level, at, state, (float) Math.max(0.2, Math.max(spread, spreadY)), Math.max(1, count / 2));
    }

    /** A VfxSpec builder that sends itself on whenever it holds {@link VfxSpec#MAX_EMITTERS} emitters (one spec holds no more). */
    private static final class Batch {
        private final ServerLevel level;
        private final Vec3 at;
        private VfxSpec.Builder b = VfxSpec.builder();
        private int n;

        Batch(ServerLevel level, Vec3 at) { this.level = level; this.at = at; }

        Batch emitter(VfxSpec.Emitter.Builder e) {
            if (n == VfxSpec.MAX_EMITTERS) flush();
            b.emitter(e);
            n++;
            return this;
        }

        Batch ribbon(VfxSpec.Ribbon r) { b.ribbon(r); return this; }

        Batch shake(Vec3 p, float strength, float radius) { b.shake(p, strength, radius); return this; }

        void flush() {
            EarthLook.play(level, at, b.build());
            b = VfxSpec.builder();
            n = 0;
        }
    }

    // ---------------------------------------------------------------- dust cloud (L)

    /**
     * One stamp of the shimmy: a heavy low burst at the foot - a flat ring of dust racing out along the
     * floor, grit thrown up off the boot, a few small puffs hugging the ground. Nothing rises above the
     * knee, so the stamping body stays in plain view. {@code n} is the stamp's number (0-3): each lands harder.
     */
    public static void stamp(ServerLevel level, Vec3 foot, BlockState ground, int n) {
        if (ground.isAir()) return;
        float heavy = 1.0f + 0.12f * n;
        net.minecraft.world.phys.Vec3 up = new Vec3(0, 1, 0);
        var ramp = EarthLook.rampFor(level, foot, ground);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.1, 0), up, 0.3f).sprite(VfxSprite.DUST.id()).count(18)
                .speed(0.09f * heavy).scale(2.0f * heavy).lifetime(22).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(foot.add(0, 0.1, 0), up, 50f).radius(0.15f).sprite(VfxSprite.DEBRIS.id())
                .count(12).speed(0.18f).scale(1.3f).lifetime(20).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(foot.add(0, 0.25, 0), 0.35f).sprite(VfxSprite.SMOKE.id()).count(5)
                .speed(0.03f).scale(1.5f * heavy).lifetime(24).ramp(ramp).emissive(0f));
        b.shake(foot, 0.08f + 0.02f * n, 7f);
        EarthLook.play(level, foot, b.build());
        EarthParticles.crumble(level, foot.add(0, 0.12, 0), ground, 10);
    }

    /** How long the first-stamp burst's puffs live: about 4.5 s, so they carry the cloud over to the standing cloud. */
    static final int BURST_LIFETIME = 90;
    /** Puffs of the full-size burst (twice what a standing-cloud tick draws). */
    static final int BURST_PUFFS = 34;

    /**
     * The full-size cloud in one go (the show: full size 0.7 s after the stamp, opaque, 2 to 3 bender heights
     * tall): {@link #BURST_PUFFS} big soft puffs through the whole cylinder at once, thinned only round the
     * bender ({@code caster}) so he stays readable, each living {@link #BURST_LIFETIME} ticks.
     */
    public static void burst(ServerLevel level, Vec3 foot, BlockState dust, double radius, @Nullable Vec3 caster) {
        if (dust.isAir()) return;
        RandomSource r = level.getRandom();
        var ramp = EarthLook.rampFor(level, foot, dust);
        Vec3 from = caster != null ? caster : foot;
        Batch b = new Batch(level, foot);
        for (int i = 0; i < BURST_PUFFS; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(r.nextDouble()) * radius;
            double y = Math.pow(r.nextDouble(), 1.2) * (DustCloudLookMath.VISUAL_HEIGHT - 0.6);
            Vec3 at = foot.add(Math.cos(a) * d, 0.4 + y, Math.sin(a) * d);
            double keep = DustCloudLookMath.density(Math.hypot(at.x - from.x, at.z - from.z), DustCloudLookMath.CASTER_CLEAR, DustCloudLookMath.CASTER_FULL);
            if (r.nextDouble() > keep) continue;
            double[] out = DustCloudLookMath.outward(from.x, from.z, at.x, at.z);
            Vec3 axis = new Vec3(out[0], 0.1, out[1]);
            b.emitter(VfxSpec.Emitter.cone(at, axis, 30f).radius(0.4f).sprite(VfxSprite.SMOKE.id()).count(2)
                    .speed(0.02f).scale(2.8f).lifetime(BURST_LIFETIME).ramp(ramp).emissive(0f));
            if ((i & 1) == 0) {
                b.emitter(VfxSpec.Emitter.cone(at, axis, 40f).radius(0.5f).sprite(VfxSprite.DUST.id()).count(2)
                        .speed(0.025f).scale(2.6f).lifetime(BURST_LIFETIME - 20).ramp(ramp).emissive(0f));
            }
        }
        b.shake(foot, 0.14f, 8f);
        b.flush();
    }

    /** The cloud rolls up out of the shaken ground: a low wide ring of dust racing out, nothing tall. */
    public static void billow(ServerLevel level, Vec3 foot, BlockState dust, double radius) {
        if (dust.isAir()) return;
        var ramp = EarthLook.rampFor(level, foot, dust);
        Vec3 up = new Vec3(0, 1, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.2, 0), up, (float) (radius * 0.25)).sprite(VfxSprite.DUST.id())
                .count(14).speed((float) (0.05 + 0.012 * radius)).scale(1.6f).lifetime(30).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.5, 0), up, (float) (radius * 0.4)).sprite(VfxSprite.SMOKE.id())
                .count(8).speed((float) (0.035 + 0.01 * radius)).scale(1.4f).lifetime(32).ramp(ramp).emissive(0f));
        b.shake(foot, 0.1f, 8f);
        EarthLook.play(level, foot, b.build());
        EarthParticles.ring(level, foot.add(0, 0.05, 0), dust, radius * 0.6, 12);
    }

    /**
     * The standing cloud, every tick: soft translucent puffs of the ground's dust at random points of a
     * low cylinder ({@link DustCloudLookMath#VISUAL_HEIGHT} tall, denser near the floor), each drifting
     * OUTWARD (away from the bender) as it swells. A point is kept with the probability
     * {@link DustCloudLookMath#density}: round the bender ({@code caster}) and any creature inside
     * ({@code others}) only a thin haze is drawn, so they stay readable. {@code fade} (1..0) thins the
     * cloud out over its last seconds.
     */
    public static void cloud(ServerLevel level, Vec3 foot, BlockState dust, double radius, int tick, float fade,
                             @Nullable Vec3 caster, List<Vec3> others) {
        if (dust.isAir() || fade <= 0f) return;
        RandomSource r = level.getRandom();
        if ((tick & 1) == 0) {
            var ramp = EarthLook.rampFor(level, foot, dust);
            Vec3 from = caster != null ? caster : foot;
            VfxSpec.Builder b = VfxSpec.builder();
            int tries = CLOUD_TRIES;
            for (int i = 0; i < tries; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double d = Math.sqrt(r.nextDouble()) * radius;
                double y = Math.pow(r.nextDouble(), 1.5) * (DustCloudLookMath.VISUAL_HEIGHT - 0.4);
                Vec3 at = foot.add(Math.cos(a) * d, 0.3 + y, Math.sin(a) * d);
                double keep = DustCloudLookMath.density(Math.hypot(at.x - from.x, at.z - from.z), nearest(at, others));
                if (r.nextDouble() > keep * fade) continue;
                double[] out = DustCloudLookMath.outward(from.x, from.z, at.x, at.z);
                Vec3 axis = new Vec3(out[0], 0.08, out[1]);
                float scale = (float) (1.0 + 0.4 * fade);
                b.emitter(VfxSpec.Emitter.cone(at, axis, 25f).radius(0.3f).sprite(VfxSprite.SMOKE.id()).count(1)
                        .speed(0.03f).scale(scale).lifetime(34).ramp(ramp).emissive(0f));
                if ((i & 1) == 0) {
                    b.emitter(VfxSpec.Emitter.cone(at, axis, 40f).radius(0.4f).sprite(VfxSprite.DUST.id()).count(1)
                            .speed(0.025f).scale(scale).lifetime(26).ramp(ramp).emissive(0f));
                }
            }
            EarthLook.play(level, foot, b.build());
        }
        if (tick % 3 == 0) {
            double a = r.nextDouble() * Math.PI * 2.0;
            Vec3 rim = foot.add(Math.cos(a) * radius * 0.85, 0.2, Math.sin(a) * radius * 0.85);
            if (caster == null || Math.hypot(rim.x - caster.x, rim.z - caster.z) > DustCloudLookMath.CASTER_FULL) {
                EarthParticles.crumble(level, rim, dust, Math.max(1, Math.round(4 * fade)));
            }
        }
    }

    /** How many random points a cloud tick tries; most near the bender are dropped (about 3 puffs get drawn). */
    static final int CLOUD_TRIES = 12;

    private static double nearest(Vec3 at, List<Vec3> others) {
        double best = Double.MAX_VALUE;
        for (Vec3 o : others) best = Math.min(best, Math.hypot(at.x - o.x, at.z - o.z));
        return best;
    }

    /** The cloud has settled: a last fall of dust. */
    public static void settle(ServerLevel level, Vec3 foot, BlockState dust, double radius) {
        EarthParticles.dust(level, foot.add(0, 1.0, 0), dust, 30, radius * 0.5);
    }

    // ---------------------------------------------------------------- summon the storm (R)

    /** The storm is summoned: grit torn up all round the feet. */
    public static void stormRise(ServerLevel level, Vec3 feet, BlockState grit, double radius) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), grit, radius * 0.6, 14);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), grit, radius, 16);
        EarthParticles.crumble(level, feet.add(0, 0.6, 0), grit, 24);
        puffs(level, feet.add(0, 0.4, 0), grit, 8, radius * 0.5, 0.3);
    }

    /** The storm turns this many radians a tick (about one turn a second and a half: it reads in stills AND in motion). */
    static final double STORM_TURN = 0.21;
    /** Layers of the band: waist, chest, head height above the bender's feet. */
    private static final double[] BAND_Y = {0.9, 1.4, 1.9};
    /** The sand storm's bands climb to 4 blocks (the show's sand storms tower over the bender). */
    private static final double[] BIG_BAND_Y = {0.7, 1.5, 2.3, 3.1, 3.9};
    /** A storm wider than this is the big sand storm. */
    private static final double BIG_STORM = 4.0;

    /**
     * The storm, every tick: a band of grit turning round the bender at {@code radius} (waist to head
     * height). Each arm flings small grit sprites and soft dust along the TANGENT, so a still shows
     * curved streaks; thin ribbons trace the leading arc of every layer; the bender inside (inside
     * about 0.7 of the radius) is left completely clear - the eye of the storm.
     */
    public static void storm(ServerLevel level, Vec3 feet, BlockState grit, double radius, int tick) {
        double spin = tick * STORM_TURN;
        var ramp = EarthLook.rampFor(level, feet, grit);
        Batch b = new Batch(level, feet);
        double speed = DustCloudLookMath.tangentialSpeed(radius, STORM_TURN);
        boolean big = radius > BIG_STORM;
        double[] bandY = big ? BIG_BAND_Y : BAND_Y;
        int arms = big ? 10 : 6;
        for (int layer = 0; layer < bandY.length; layer++) {
            for (int k = 0; k < arms; k++) {
                double a = spin + k * (Math.PI * 2.0 / arms) + layer * 0.55;
                double rr = radius * (0.92 + 0.08 * Math.sin(a * 3 + layer));
                double[] t = DustCloudLookMath.tangent(a);
                Vec3 at = feet.add(Math.cos(a) * rr, bandY[layer] + 0.15 * Math.sin(a * 2), Math.sin(a) * rr);
                Vec3 dir = new Vec3(t[0], 0.0, t[1]);
                b.emitter(VfxSpec.Emitter.cone(at, dir, 4f).radius(0.1f).sprite(VfxSprite.DEBRIS.id()).count(3)
                        .speed((float) speed).scale(1.0f).lifetime(9).ramp(ramp).emissive(0f));
                if (k % 2 == layer % 2) {
                    b.emitter(VfxSpec.Emitter.cone(at, dir, 8f).radius(0.15f).sprite(VfxSprite.DUST.id()).count(1)
                            .speed((float) speed).scale(1.1f).lifetime(12).ramp(ramp).emissive(0f));
                }
            }
            // The leading arc of this layer as a thin ribbon: a tangential streak that reads in a still.
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            double a0 = spin + layer * 0.55;
            for (int j = 0; j <= 7; j++) {
                double a = a0 - j * 0.16;
                pts.add(feet.add(Math.cos(a) * radius, bandY[layer] + 0.04 * j, Math.sin(a) * radius));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.2f, 4, ramp, 0.85f, 0));
        }
        if (big) groundSpiral(b, feet, radius, spin, ramp);
        b.flush();
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, grit);
        for (int i = 0; i < 4; i++) {
            double a = spin * 1.3 + i * (Math.PI / 2.0) + tick * 0.05;
            double[] t = DustCloudLookMath.tangent(a);
            level.sendParticles(crumb, feet.x + Math.cos(a) * radius, feet.y + 0.6 + ((tick * 0.13 + i * 0.5) % 1.5),
                    feet.z + Math.sin(a) * radius, 0, t[0], 0.1, t[1], 0.3);
        }
    }

    /** Two arms of sand spiralling out along the ground from the bender to the storm's edge, turning with the storm. */
    private static void groundSpiral(Batch b, Vec3 feet, double radius, double spin, com.avatarbending.primitive.VfxRamp ramp) {
        int arms = 3, steps = 9;
        for (int arm = 0; arm < arms; arm++) {
            for (int j = 0; j < steps; j++) {
                double rr = 1.0 + (radius - 1.0) * j / (steps - 1.0);
                double a = spin * 0.8 + rr * 0.8 + arm * (Math.PI * 2.0 / arms);
                double[] t = DustCloudLookMath.tangent(a);
                Vec3 at = feet.add(Math.cos(a) * rr, 0.12, Math.sin(a) * rr);
                b.emitter(VfxSpec.Emitter.cone(at, new Vec3(t[0], 0.03, t[1]), 10f).radius(0.12f).sprite(VfxSprite.DUST.id())
                        .count(1).speed(0.14f).scale(1.5f).lifetime(10).ramp(ramp).emissive(0f));
            }
        }
    }

    /** Grit abrading a creature that came into the storm. */
    public static void abrade(ServerLevel level, Vec3 body, BlockState grit) {
        EarthParticles.chips(level, body, grit, 10, 0.25);
        puffs(level, body, grit, 3, 0.3, 0.3);
    }

    // ---------------------------------------------------------------- dust-stepping (shift)

    /** A thin pillar leaves the ground under the next foot: a puff at its base. */
    public static void pillarRise(ServerLevel level, Vec3 base, BlockState state) {
        EarthParticles.dust(level, base.add(0, 0.1, 0), state, 5, 0.15);
        EarthParticles.crumble(level, base.add(0, 0.1, 0), state, 4);
    }

    /** The foot meets the top of the pillar: a little grit off it. */
    public static void footfall(ServerLevel level, Vec3 top, BlockState state) {
        EarthParticles.chips(level, top, state, 6, 0.12);
        if (state.isAir()) return;
        var ramp = EarthLook.rampFor(level, top, state);
        Vec3 up = new Vec3(0, 1, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(top.add(0, 0.12, 0), up, 0.15f).sprite(VfxSprite.DUST.id()).count(12)
                .speed(0.07f).scale(1.7f).lifetime(20).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(top.add(0, 0.2, 0), 0.2f).sprite(VfxSprite.SMOKE.id()).count(4)
                .speed(0.03f).scale(1.4f).lifetime(22).ramp(ramp).emissive(0f));
        EarthLook.play(level, top, b.build());
    }

    /** A pillar sinks back: grit falls off it. */
    public static void pillarSink(ServerLevel level, Vec3 top, BlockState state) {
        EarthParticles.dust(level, top, state, 3, 0.1);
    }
}
