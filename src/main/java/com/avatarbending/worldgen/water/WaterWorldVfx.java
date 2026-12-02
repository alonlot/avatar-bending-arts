package com.avatarbending.worldgen.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.water.SpiritKoi;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxParticleOptions;
import com.avatarbending.core.water.SpiritOasisRules;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Every visual moment of the water world's trials and rite, in one place: the lit drill target, a
 * strike, the awakening, the healing route and its outcomes, the Spirit Oasis offering, rite and
 * eclipse, the canal lock and Tui and La's trails. Server code calls one method per moment; each
 * builds a generic {@link VfxSpec} (the toolkit's meshes, ribbons, emitters and decals, in the
 * silver-blue, moonlit palette of the show) and plays it through the player's emitter - the same
 * path water abilities use - so every client draws it. Nothing here touches a rendering class.
 *
 * <p>Effects with no player behind them (the lock's rising foam, the koi's trails) use the vanilla
 * particle packet with the toolkit's particle types. Everything is short-lived and bounded: one-shot
 * specs with a lifetime, a few particles per call.
 */
public final class WaterWorldVfx {

    public static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "water_world");

    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** Where the effects go; replaced by tests to count emissions. */
    public interface Sink {
        void play(ServerPlayer player, VfxSpec spec);

        void particles(ServerLevel level, ParticleOptions options, Vec3 at, int count, Vec3 spread, double speed);
    }

    private static final Sink SERVER = new Sink() {
        @Override
        public void play(ServerPlayer player, VfxSpec spec) {
            new ServerVfxEmitter(player, ID).play(spec);
        }

        @Override
        public void particles(ServerLevel level, ParticleOptions options, Vec3 at, int count, Vec3 spread, double speed) {
            level.sendParticles(options, at.x, at.y, at.z, count, spread.x, spread.y, spread.z, speed);
        }
    };

    private static Sink sink = SERVER;

    private WaterWorldVfx() {}

    /** Test seam: route emissions elsewhere; pass null to restore the server path. */
    public static void setSink(@Nullable Sink replacement) {
        sink = replacement == null ? SERVER : replacement;
    }

    private static void play(@Nullable ServerPlayer player, VfxSpec spec) {
        if (player != null) sink.play(player, spec);
    }

    private static Vec3 center(BlockPos pos) { return Vec3.atCenterOf(pos); }

    private static VfxSpec.Mesh.Builder mesh(MeshKind kind, Vec3 at, VfxRamp ramp, int lifetime) {
        return VfxSpec.Mesh.of(kind, at).ramp(ramp).lifetime(lifetime);
    }

    private static VfxSpec.Emitter.Builder motes(VfxSpec.Emitter.Builder b, VfxSprite sprite, VfxRamp ramp, int count,
                                                 int lifetime, float scale, float speed) {
        return b.sprite(sprite.id()).ramp(ramp).count(count).lifetime(lifetime).scale(scale).speed(speed);
    }

    private static Vec3 horizontal(Vec3 from, Vec3 to) {
        Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
        return d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
    }

    // ------------------------------------------------------------------------ Pakku's drill

    /** A training target lit: a bright water orb and rings hovering in front of it, for one beat. */
    public static VfxSpec targetLitSpec(BlockPos target, BlockPos lectern, int beatTicks) {
        Vec3 c = center(target);
        Vec3 dir = horizontal(c, center(lectern));
        Vec3 front = c.add(dir.scale(0.85)).add(0, 0.05, 0);
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.ORB, front, VfxRamp.HEALING, beatTicks).radius(0.7f).intensity(1.6f))
                .mesh(mesh(MeshKind.RING, front.add(dir.scale(0.1)), VfxRamp.WATER, beatTicks)
                        .axis(dir).radius(1.1f).length(0.28f).spin(0.4f).intensity(2f))
                .mesh(mesh(MeshKind.RING, front.add(dir.scale(0.28)), VfxRamp.HEALING, beatTicks)
                        .axis(dir).radius(1.4f).length(0.14f).spin(-0.5f).intensity(1.4f))
                .emitter(motes(VfxSpec.Emitter.ring(front, dir, 0.8f).emissive(1f).turbulence(0.02f),
                        VfxSprite.EMBER, VfxRamp.HEALING, 18, 20, 1.3f, 0.01f))
                .build();
    }

    public static void targetLit(ServerLevel level, @Nullable ServerPlayer student, BlockPos target, BlockPos lectern,
                                 int beatTicks) {
        play(student, targetLitSpec(target, lectern, Math.max(4, beatTicks - 2)));
    }

    /** A hit: a spray of water and a small water shell that bursts on the target's face. */
    public static VfxSpec targetStruckSpec(BlockPos target, BlockPos lectern) {
        Vec3 c = center(target);
        Vec3 dir = horizontal(c, center(lectern));
        Vec3 at = c.add(dir.scale(0.7));
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.SHELL, at, VfxRamp.WATER, 9).axis(dir).radius(0.95f).arc(180f).intensity(1.6f))
                .mesh(mesh(MeshKind.SHOCKWAVE, at, VfxRamp.HEALING, 10).axis(dir).radius(1.7f).length(0.4f).intensity(1.6f))
                .mesh(mesh(MeshKind.FLASH, at, VfxRamp.HEALING, 6).radius(1.1f).intensity(1.2f))
                .emitter(motes(VfxSpec.Emitter.cone(at, dir.add(0, 0.35, 0), 55f).emissive(0f).turbulence(0.05f),
                        VfxSprite.SPRAY, VfxRamp.WATER, 28, 18, 1.2f, 0.28f))
                .emitter(motes(VfxSpec.Emitter.sphere(at, 0.3f).emissive(0.8f),
                        VfxSprite.SPARK, VfxRamp.HEALING, 10, 10, 0.9f, 0.16f))
                .build();
    }

    public static void targetStruck(ServerLevel level, ServerPlayer player, BlockPos target, BlockPos lectern) {
        play(player, targetStruckSpec(target, lectern));
    }

    /** The awakening: a rising water spiral around the student with bloom, a ring at the feet and a flash. */
    public static VfxSpec awakeningSpec(Vec3 feet) {
        VfxSpec.Builder b = VfxSpec.builder();
        int points = 24;
        for (int strand = 0; strand < 3; strand++) {
            List<Vec3> pts = new ArrayList<>(points);
            double phase = strand * Math.PI * 2 / 3;
            for (int i = 0; i < points; i++) {
                double f = i / (double) (points - 1);
                double angle = phase + f * Math.PI * 4.0;
                double r = 0.95 - 0.35 * f;
                pts.add(feet.add(Math.cos(angle) * r, 0.1 + f * 2.9, Math.sin(angle) * r));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, strand == 1 ? 0.3f : 0.38f, 38, strand == 1 ? VfxRamp.HEALING : VfxRamp.WATER,
                    strand == 1 ? 2.2f : 1.8f));
        }
        return b
                .mesh(mesh(MeshKind.SHOCKWAVE, feet.add(0, 0.05, 0), VfxRamp.WATER, 18).axis(UP).radius(2.8f).length(0.7f).intensity(1.8f))
                .mesh(mesh(MeshKind.RING, feet, VfxRamp.WATER, 34).axis(UP).radius(0.9f).length(2.6f).spin(0.8f).intensity(0.8f))
                .mesh(mesh(MeshKind.FLASH, feet.add(0, 1.2, 0), VfxRamp.HEALING, 14).radius(2.4f).intensity(1.4f))
                .emitter(motes(VfxSpec.Emitter.cone(feet.add(0, 0.2, 0), UP, 40f).emissive(0.5f).turbulence(0.04f),
                        VfxSprite.SPRAY, VfxRamp.WATER, 36, 26, 1.1f, 0.2f))
                .emitter(motes(VfxSpec.Emitter.ring(feet.add(0, 0.2, 0), UP, 0.9f).emissive(1f).turbulence(0.02f),
                        VfxSprite.EMBER, VfxRamp.HEALING, 24, 32, 0.9f, 0.04f))
                .build();
    }

    public static void awakening(ServerLevel level, ServerPlayer player) {
        play(player, awakeningSpec(player.position()));
    }

    // ------------------------------------------------------------------------ the healing hut

    private static Vec3 towards(ServerPlayer player, Vec3 from, double distance) {
        return from.add(horizontal(from, player.position()).scale(distance));
    }

    /** One stretch of the traced route: a silver-blue ribbon from the previous node to this one. */
    public static VfxSpec chiTraceSpec(Vec3 from, Vec3 to) {
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.12, 7), 0.34f, 90, VfxRamp.HEALING, 2.4f))
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.12, 7), 0.16f, 90, VfxRamp.ICE, 3f))
                .emitter(motes(VfxSpec.Emitter.line(from, to).radius(0.1f).emissive(1f).turbulence(0.02f),
                        VfxSprite.EMBER, VfxRamp.HEALING, 22, 30, 1.3f, 0.01f))
                .mesh(mesh(MeshKind.FLASH, to, VfxRamp.HEALING, 8).radius(0.8f).intensity(1f))
                .build();
    }

    /** A node lit; {@code previous} is the node before it on the route (null for the first). */
    public static void chiTraced(ServerLevel level, ServerPlayer player, @Nullable BlockPos previous, BlockPos node) {
        Vec3 to = towards(player, center(node), 0.62);
        if (previous == null) {
            play(player, VfxSpec.builder()
                    .mesh(mesh(MeshKind.FLASH, to, VfxRamp.HEALING, 10).radius(1.0f).intensity(1.2f))
                    .mesh(mesh(MeshKind.ORB, to, VfxRamp.HEALING, 40).radius(0.32f).intensity(1.3f))
                    .build());
            return;
        }
        play(player, chiTraceSpec(towards(player, center(previous), 0.62), to));
    }

    /** The route complete: a soft silver-blue bloom wash over the mannequin and healing motes. */
    public static VfxSpec chiSuccessSpec(Vec3 body) {
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.SHELL, body, VfxRamp.HEALING, 44).radius(2.3f).arc(180f).spin(0.12f).intensity(1.1f))
                .mesh(mesh(MeshKind.SHELL, body, VfxRamp.ICE, 36).radius(1.7f).arc(180f).spin(-0.2f).intensity(0.8f))
                .mesh(mesh(MeshKind.FLASH, body, VfxRamp.HEALING, 24).radius(3.2f).intensity(1.6f))
                .emitter(motes(VfxSpec.Emitter.sphere(body, 1.6f).emissive(1f).turbulence(0.03f),
                        VfxSprite.EMBER, VfxRamp.HEALING, 44, 44, 1.0f, 0.02f))
                .emitter(motes(VfxSpec.Emitter.sphere(body, 1.2f).emissive(0.6f).turbulence(0.02f),
                        VfxSprite.MIST, VfxRamp.HEALING, 10, 36, 1.4f, 0.015f))
                .build();
    }

    public static void chiSucceeded(ServerLevel level, ServerPlayer player, BlockPos mannequin) {
        play(player, chiSuccessSpec(towards(player, center(mannequin), 0.4)));
    }

    /** A branch touched, a step out of order or time up: a brief dark splash. */
    public static VfxSpec chiFailSpec(Vec3 at) {
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.SHOCKWAVE, at, VfxRamp.SMOKE, 10).axis(UP).radius(1.3f).length(0.35f).intensity(1.2f))
                .emitter(motes(VfxSpec.Emitter.sphere(at, 0.3f).emissive(0f).turbulence(0.04f),
                        VfxSprite.SPRAY, VfxRamp.SMOKE, 22, 16, 1.2f, 0.2f))
                .emitter(motes(VfxSpec.Emitter.sphere(at, 0.25f).emissive(0f),
                        VfxSprite.SMOKE, VfxRamp.SMOKE, 6, 20, 0.8f, 0.03f))
                .build();
    }

    public static void chiFailed(ServerLevel level, @Nullable ServerPlayer player, BlockPos at) {
        if (player == null) return;
        play(player, chiFailSpec(towards(player, center(at), 0.6)));
    }

    // ------------------------------------------------------------------------ the Spirit Oasis

    /** Which offering effect a rite verdict gets: the full pillar only when the rite arms. */
    public enum OfferingEffect { FULL, SMALL }

    public static OfferingEffect offeringEffectFor(SpiritOasisRules.RiteVerdict verdict) {
        return verdict == SpiritOasisRules.RiteVerdict.ARMED ? OfferingEffect.FULL : OfferingEffect.SMALL;
    }

    /** The full offering: a pillar of moonlight on the threshold and a shimmer ring on the pond. */
    public static VfxSpec offeringSpec(BlockPos threshold, @Nullable Vec3 pond, double pondRadius) {
        return offeringSpec(threshold, pond, pondRadius, OfferingEffect.FULL);
    }

    public static VfxSpec offeringSpec(BlockPos threshold, @Nullable Vec3 pond, double pondRadius, OfferingEffect effect) {
        Vec3 base = center(threshold).add(0, -0.3, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        if (effect == OfferingEffect.FULL) {
            b.mesh(mesh(MeshKind.RING, base, VfxRamp.ICE, 80).axis(UP).radius(0.4f).length(11f).intensity(0.9f))
                    .mesh(mesh(MeshKind.RING, base, VfxRamp.HEALING, 80).axis(UP).radius(0.8f).length(9f).spin(0.1f).intensity(0.5f))
                    .mesh(mesh(MeshKind.RING, base, VfxRamp.HEALING, 70).axis(UP).radius(0.22f).length(12f).intensity(1.0f))
                    .mesh(mesh(MeshKind.FLASH, base.add(0, 0.8, 0), VfxRamp.ICE, 10).radius(1.5f).intensity(0.8f));
        } else {
            b.mesh(mesh(MeshKind.RING, base, VfxRamp.ICE, 40).axis(UP).radius(0.45f).length(3f).intensity(0.9f))
                    .mesh(mesh(MeshKind.FLASH, base.add(0, 0.8, 0), VfxRamp.ICE, 10).radius(1.2f).intensity(0.9f));
        }
        b.emitter(motes(VfxSpec.Emitter.ring(base.add(0, 0.2, 0), UP, 0.8f).emissive(1f).turbulence(0.02f),
                VfxSprite.EMBER, VfxRamp.ICE, effect == OfferingEffect.FULL ? 26 : 10, 50, 0.9f, 0.05f));
        if (pond != null && effect == OfferingEffect.FULL) {
            Vec3 surface = pond.add(0, 0.55, 0);
            float r = (float) Math.max(1.5, pondRadius);
            b.mesh(mesh(MeshKind.SHOCKWAVE, surface, VfxRamp.HEALING, 70).axis(UP).radius(r + 0.4f).length(0.5f).intensity(1.8f))
                    .emitter(motes(VfxSpec.Emitter.ring(surface, UP, r).emissive(1f).turbulence(0.01f),
                            VfxSprite.EMBER, VfxRamp.ICE, 48, 60, 0.9f, 0.0f))
                    .emitter(motes(VfxSpec.Emitter.ring(surface, UP, r * 0.6f).emissive(0.8f).turbulence(0.01f),
                            VfxSprite.MIST, VfxRamp.HEALING, 14, 50, 1.2f, 0.01f));
        }
        return b.build();
    }

    public static void offering(ServerLevel level, ServerPlayer player, BlockPos threshold,
                                SpiritOasisRules.RiteVerdict verdict) {
        SpiritKoi koi = nearestKoi(level, center(threshold));
        Vec3 pond = koi == null ? null : koi.center();
        double radius = koi == null ? 2.5 : koi.radius();
        play(player, offeringSpec(threshold, pond, radius, offeringEffectFor(verdict)));
    }

    /** The rite armed: a brief bloom pulse of moonlight over the threshold. */
    public static VfxSpec riteArmedSpec(Vec3 at) {
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.FLASH, at, VfxRamp.ICE, 12).radius(2.8f).intensity(1.1f))
                .mesh(mesh(MeshKind.SHELL, at, VfxRamp.HEALING, 22).radius(1.8f).arc(180f).intensity(1.1f))
                .mesh(mesh(MeshKind.SHOCKWAVE, at.add(0, -0.9, 0), VfxRamp.ICE, 24).axis(UP).radius(4.5f).length(0.6f).intensity(1.6f))
                .build();
    }

    public static void riteArmed(ServerLevel level, ServerPlayer player, BlockPos threshold) {
        play(player, riteArmedSpec(center(threshold).add(0, 1.4, 0)));
    }

    /** The rite complete: a larger moon pulse. */
    public static VfxSpec riteCompleteSpec(Vec3 at) {
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.FLASH, at, VfxRamp.ICE, 26).radius(8f).intensity(2f))
                .mesh(mesh(MeshKind.SHELL, at, VfxRamp.HEALING, 36).radius(3.4f).arc(180f).spin(0.15f).intensity(1.3f))
                .mesh(mesh(MeshKind.SHELL, at, VfxRamp.ICE, 30).radius(2.4f).arc(180f).spin(-0.2f).intensity(1f))
                .mesh(mesh(MeshKind.SHOCKWAVE, at.add(0, -1.0, 0), VfxRamp.ICE, 34).axis(UP).radius(9f).length(1.0f).intensity(1.8f))
                .mesh(mesh(MeshKind.RING, at.add(0, -1.0, 0), VfxRamp.ICE, 50).axis(UP).radius(0.7f).length(10f).intensity(1.6f))
                .emitter(motes(VfxSpec.Emitter.sphere(at, 2.6f).emissive(1f).turbulence(0.03f),
                        VfxSprite.EMBER, VfxRamp.ICE, 60, 50, 1.1f, 0.03f))
                .build();
    }

    public static void riteCompleted(ServerLevel level, ServerPlayer player) {
        play(player, riteCompleteSpec(player.position().add(0, 1.0, 0)));
    }

    /** Tui or La harmed: a dark red-black eclipse on the offender for a second. */
    public static VfxSpec eclipseSpec(Vec3 feet) {
        return VfxSpec.builder()
                .mesh(mesh(MeshKind.RING, feet, VfxRamp.BLOOD, 22).axis(UP).radius(1.1f).length(2.4f).spin(-0.6f).intensity(2f))
                .mesh(mesh(MeshKind.SHOCKWAVE, feet.add(0, 0.05, 0), VfxRamp.BLOOD, 20).axis(UP).radius(2.8f).length(0.9f).intensity(2f))
                .mesh(mesh(MeshKind.SHELL, feet.add(0, 1.0, 0), VfxRamp.BLOOD, 20).radius(1.5f).arc(180f).intensity(1.6f))
                .decal(feet.add(0, 0.02, 0), UP, 1.9f, DecalKind.SCORCH, 22)
                .emitter(motes(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 1.0f).emissive(0f).turbulence(0.03f),
                        VfxSprite.SMOKE, VfxRamp.BLOOD, 18, 22, 1.2f, 0.06f))
                .build();
    }

    public static void eclipse(ServerLevel level, ServerPlayer player) {
        play(player, eclipseSpec(player.position()));
    }

    // ------------------------------------------------------------------------ Tui and La

    private static final ParticleOptions TUI_MOTE =
            new VfxParticleOptions(VfxSprite.EMBER, VfxRamp.ICE, 1.1f, 30, 0.01f, 1f);
    private static final ParticleOptions TUI_MIST =
            new VfxParticleOptions(VfxSprite.MIST, VfxRamp.HEALING, 1.3f, 30, 0.01f, 0.9f);
    private static final ParticleOptions LA_MOTE =
            new VfxParticleOptions(VfxSprite.EMBER, VfxRamp.SPIRIT_DUSK, 1.1f, 30, 0.01f, 0.9f);
    private static final ParticleOptions LA_MIST =
            new VfxParticleOptions(VfxSprite.MIST, VfxRamp.SPIRIT_DUSK, 1.3f, 30, 0.01f, 0.5f);

    /** How often (ticks) a koi leaves a puff of its glow on the water. */
    public static final int KOI_TRAIL_PERIOD = 3;

    /** A faint trail behind a circling koi: white and glowing for Tui, a soft dark-blue violet glow for La. */
    public static void koiTrail(ServerLevel level, SpiritKoi koi) {
        Vec3 at = koi.position().add(0, 0.25, 0);
        boolean tui = koi.getVariant() == SpiritKoi.TUI;
        sink.particles(level, tui ? TUI_MOTE : LA_MOTE, at, 3, new Vec3(0.12, 0.05, 0.12), 0.002);
        sink.particles(level, tui ? TUI_MIST : LA_MIST, at.add(0, 0.1, 0), 2, new Vec3(0.2, 0.02, 0.2), 0.0);
    }

    @Nullable
    private static SpiritKoi nearestKoi(ServerLevel level, Vec3 near) {
        SpiritKoi best = null;
        double bestD = Double.MAX_VALUE;
        for (SpiritKoi k : level.getEntitiesOfClass(SpiritKoi.class, new AABB(near, near).inflate(24))) {
            double d = k.position().distanceToSqr(near);
            if (d < bestD) {
                best = k;
                bestD = d;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------ the canal lock

    /** The lock stone bent: a glow on the carved face. */
    public static VfxSpec lockBentSpec(Vec3 stone, Direction facing) {
        Vec3 n = new Vec3(facing.getStepX(), 0, facing.getStepZ());
        Direction cw = facing.getClockWise();
        Vec3 along = new Vec3(cw.getStepX(), 0, cw.getStepZ());
        Vec3 front = stone.add(n.scale(0.75));
        // the chamber runs 8 cells along the wall, 2 cells in: surges race from the stone's end to both gates
        Vec3 mid = stone.add(n.scale(-2.0)).add(0, 0.35, 0);
        Vec3 lowGate = mid.add(along.scale(-4.0));
        Vec3 highGate = mid.add(along.scale(4.0));
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(mesh(MeshKind.ORB, front, VfxRamp.HEALING, 70).radius(1.0f).intensity(1.8f))
                .mesh(mesh(MeshKind.RING, front.add(n.scale(0.1)), VfxRamp.WATER, 70).axis(n).radius(1.7f).length(0.35f)
                        .spin(0.5f).intensity(2f))
                .mesh(mesh(MeshKind.RING, front.add(n.scale(0.3)), VfxRamp.HEALING, 50).axis(n).radius(2.3f).length(0.2f)
                        .spin(-0.6f).intensity(1.4f))
                .mesh(mesh(MeshKind.SHOCKWAVE, front, VfxRamp.HEALING, 18).axis(n).radius(2.6f).length(0.5f).intensity(1.6f))
                .mesh(mesh(MeshKind.SHOCKWAVE, mid.add(0, -0.2, 0), VfxRamp.WATER, 26).axis(UP).radius(3.2f).length(0.5f).intensity(1.5f))
                .emitter(motes(VfxSpec.Emitter.ring(front, n, 1.2f).emissive(1f).turbulence(0.02f),
                        VfxSprite.EMBER, VfxRamp.HEALING, 20, 28, 1.3f, 0.01f))
                .emitter(motes(VfxSpec.Emitter.line(lowGate, highGate).radius(0.8f).emissive(0.4f).turbulence(0.04f),
                        VfxSprite.SPRAY, VfxRamp.WATER, 40, 26, 1.8f, 0.2f))
                .emitter(motes(VfxSpec.Emitter.line(lowGate, highGate).radius(0.9f).emissive(0.6f).turbulence(0.03f),
                        VfxSprite.MIST, VfxRamp.VAPOR, 20, 30, 2.2f, 0.06f));
        for (int side = -1; side <= 1; side += 2) {
            Vec3 end = mid.add(along.scale(4.0 * side));
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(mid, end, 0.35, 10), 0.8f, 36, VfxRamp.HEALING, 2.2f));
            b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(mid.add(0, 0.2, 0.0), end.add(0, 0.2, 0), 0.5, 10), 0.4f, 36, VfxRamp.WATER, 2.6f));
            b.mesh(mesh(MeshKind.SHOCKWAVE, end.add(0, 0.5, 0), VfxRamp.HEALING, 24).axis(along).radius(2.2f).length(0.5f).intensity(1.5f));
        }
        return b.build();
    }

    public static void lockBent(ServerLevel level, ServerPlayer player, BlockPos stone, Direction facing) {
        play(player, lockBentSpec(center(stone), facing));
    }

    private static final ParticleOptions FOAM =
            new VfxParticleOptions(VfxSprite.MIST, VfxRamp.VAPOR, 2.2f, 30, 0.03f, 0.4f);
    private static final ParticleOptions SPRAY =
            new VfxParticleOptions(VfxSprite.SPRAY, VfxRamp.WATER, 1.8f, 24, 0.04f, 0.4f);

    /** The most chamber cells that spray in one step (a layer can be dozens of cells). */
    public static final int LOCK_SPRAY_CELLS = 21;

    /** Foam and spray at the chamber surface while a layer fills or drains; {@code cells} are the layer's cells. */
    public static void lockSurface(ServerLevel level, List<BlockPos> cells, boolean rising) {
        if (cells.isEmpty()) return;
        int stride = Math.max(1, (cells.size() + LOCK_SPRAY_CELLS - 1) / LOCK_SPRAY_CELLS);
        for (int i = 0; i < cells.size(); i += stride) {
            BlockPos c = cells.get(i);
            Vec3 at = new Vec3(c.getX() + 0.5, c.getY() + (rising ? 1.0 : 0.3), c.getZ() + 0.5);
            sink.particles(level, FOAM, at, 8, new Vec3(0.45, 0.05, 0.45), 0.02);
            sink.particles(level, SPRAY, at, 12, new Vec3(0.4, 0.1, 0.4), rising ? 0.3 : 0.1);
        }
    }
}
