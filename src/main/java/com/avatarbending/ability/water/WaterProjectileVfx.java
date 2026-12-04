package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterCrescentRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.core.water.WaterSplashRules;
import com.avatarbending.core.water.WaterTorrentRules;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

/**
 * The whole look of a thrown body of water or ice ({@code WaterProjectileConstruct}: #2's bullet,
 * blast, ice slug and snowball now; darts, spears and discs later), as data in ONE place so the
 * VFX engine lane can re-skin it. Built on {@link WaterLook}'s spray, mist, glints, splash and shatter.
 * <ul>
 *   <li>{@link #flight}: ANCHORED sustained effect (offsets from the projectile) around the body the
 *       renderer draws ({@code client/water/WaterConstructRenderer}: a teardrop glob, a broad
 *       wavy blast, an ice shard). Liquid: droplets shedding off the skin, a spray trail densest
 *       right behind the body, mist, drips and a thin short streak. Ice: frost glinting on the
 *       skin, a frost-sparkle trail, a thin cold mist and a thin short ice streak. Per-tick counts are
 *       small (sustained bases are particles per client tick).</li>
 *   <li>{@link #impact}: one-shot splash (crown ring on the struck face, spray cone thrown back
 *       off it, a heavy droplet burst) or shatter (shards, frost puff, spray).</li>
 *   <li>{@link #muzzle}: the compress beat at the hands as the shot leaves (water drawn inward,
 *       then out; ice crystallising).</li>
 *   <li>{@link #fizzle}: what is left when it runs out of range.</li>
 * </ul>
 */
public final class WaterProjectileVfx {
    private static final int TRAIL_TICKS = 3;
    /** The tap bullet's stretched water streak: 5 ticks of history, about +50% on the {@link #TRAIL_TICKS} others use. */
    public static final int BULLET_TRAIL_TICKS = 5;

    private WaterProjectileVfx() {}

    /** The snowball's flight: a round white clump with a short soft trail of snow dust (no ice streak, no glow). */
    public static VfxSpec snowFlight(float size) {
        float s = clampSize(size);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.16f + 0.2f * s), 1.1f)
                        .count(2).speed(0.01f).lifetime(10))
                .emitter(WaterLook.spray(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.1f), VfxRamp.VAPOR, 1.6f)
                        .count(n(3)).speed(0.015f).lifetime(12))
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(Vec3.ZERO, new Vec3(0, 1, 0), 60f), 1.0f)
                        .count(1).speed(0.01f).lifetime(14));
        // A short soft trail: pale and thin, fading within three ticks.
        return b.ribbon(VfxSpec.Ribbon.anchorTrail(TRAIL_TICKS, 0.12f + 0.16f * s, 6, VfxRamp.VAPOR, 0.9f)).build();
    }

    /** The snowball bursting on what it hit: a puff of snow, a fan of flakes thrown back and a few packed crumbs. */
    public static VfxSpec snowImpact(Vec3 at, Vec3 away) {
        Vec3 n = unit(away);
        return VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.25f), 2.2f).count(n(10)).speed(0.07f).lifetime(22))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(at, n.add(0, 0.25, 0), 70f), VfxRamp.VAPOR, 2.0f)
                        .count(n(26)).speed(0.22f).lifetime(20))
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.15f), VfxRamp.VAPOR, 2.4f)
                        .count(n(16)).speed(0.12f).lifetime(18))
                .emitter(WaterLook.chips(VfxSpec.Emitter.cone(at, n, 60f), 2.0f).count(n(8)).speed(0.18f).lifetime(18))
                .build();
    }

    /**
     * The crescent water blade in flight (round-1 item 03), anchored to the projectile, which sits at the middle of the
     * blade's leading edge; {@code heading} is the way it flies. The body (a ribbon of {@link WaterCrescentRules#POINTS}
     * points on a 120 degree arc, 0.25 wide, pale cyan) is the mesh the renderer draws
     * ({@code WaterBodyRenderer.crescent}); this adds the bright leading edge as a thin white crescent mesh in the same
     * plane (it feeds the bloom) and the droplets and mist the blade sheds from its wings and trailing.
     */
    public static VfxSpec crescentFlight(Vec3 heading) {
        double[][] fr = WaterCrescentRules.frame(heading == null ? 0 : heading.x, heading == null ? 0 : heading.y,
                heading == null ? 1 : heading.z, WaterCrescentRules.TILT_DEGREES);
        Vec3 f = new Vec3(fr[0][0], fr[0][1], fr[0][2]);
        Vec3 normal = new Vec3(fr[2][0], fr[2][1], fr[2][2]);
        double[][] arc = WaterCrescentRules.arcPoints(f.x, f.y, f.z);
        Vec3 wingA = new Vec3(arc[0][0], arc[0][1], arc[0][2]);
        Vec3 wingB = new Vec3(arc[arc.length - 1][0], arc[arc.length - 1][1], arc[arc.length - 1][2]);
        Vec3 centre = f.scale(-WaterCrescentRules.RADIUS);
        return VfxSpec.builder()
                // The white leading edge: a thin full-brightness crescent riding the bulge of the arc.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, centre).axis(normal).side(f)
                        .radius((float) WaterCrescentRules.RADIUS).length((float) WaterCrescentRules.EDGE_WIDTH)
                        .arc((float) WaterCrescentRules.ARC_DEGREES).lifetime(4).ramp(VfxRamp.VAPOR).intensity(2.2f))
                // Droplets thrown off the two wing tips and the edge, mist hanging behind.
                .emitter(WaterLook.spray(VfxSpec.Emitter.line(wingA, wingB), VfxRamp.WATER, WaterLook.SPRAY_SCALE * 0.8f)
                        .count(n(4)).speed(0.03f).lifetime(8))
                .emitter(WaterLook.spray(VfxSpec.Emitter.point(wingA).radius(0.08f), VfxRamp.VAPOR, WaterLook.SPRAY_SCALE * 0.7f)
                        .count(1).speed(0.02f).lifetime(8))
                .emitter(WaterLook.spray(VfxSpec.Emitter.point(wingB).radius(0.08f), VfxRamp.VAPOR, WaterLook.SPRAY_SCALE * 0.7f)
                        .count(1).speed(0.02f).lifetime(8))
                .emitter(WaterLook.mist(VfxSpec.Emitter.line(wingA, wingB), WaterLook.MIST_SCALE * 0.6f)
                        .count(1).speed(0.01f).lifetime(8))
                .build();
    }

    /** The tap bullet's flight: {@link #flight} with a longer stretched streak of water behind the body. */
    public static VfxSpec bulletFlight(WaterPhase phase, float size) {
        return flight(phase, size, phase == WaterPhase.LIQUID ? BULLET_TRAIL_TICKS : TRAIL_TICKS);
    }

    public static VfxSpec flight(WaterPhase phase, float size) {
        return flight(phase, size, TRAIL_TICKS);
    }

    private static VfxSpec flight(WaterPhase phase, float size, int trailTicks) {
        float s = clampSize(size);
        VfxSpec.Builder b = WaterLook.flight(VfxSpec.builder(), phase, s);
        if (phase == WaterPhase.ICE) {
            // A cold streak behind the shard (the body is the mesh, not this ribbon).
            return b.ribbon(VfxSpec.Ribbon.anchorTrail(trailTicks, Math.min(16f, 0.14f + 0.1f * s), 8,
                    VfxRamp.ICE, 1.1f)).build();
        }
        if (phase == WaterPhase.VAPOR) return b.build();
        // A thick tail of water behind the body, foam-edged and scrolling.
        return b.ribbon(VfxSpec.Ribbon.anchorTrail(trailTicks, Math.min(16f, 0.36f + 0.2f * s), 8,
                VfxRamp.WATER, 1f)).build();
    }

    /**
     * The charged liquid blast in flight: the connected torrent. The twisting column itself is the
     * body the renderer draws from the hands to the head ({@code WaterBodyRenderer.torrent}); this
     * adds the foam round it: spray and mist shed off the column (no flat ribbon: seen side-on it
     * reads as a sheet, not a column).
     */
    public static VfxSpec torrentFlight(float size) {
        float s = clampSize(size);
        float w = WaterTorrentRules.width(s);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.5f * w), VfxRamp.WATER,
                        WaterLook.SPRAY_SCALE).count(n(6 + 2 * s)).speed(0.05f).lifetime(12))
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.4f * w), VfxRamp.VAPOR,
                        WaterLook.SPRAY_SCALE * 0.9f).count(n(4)).speed(0.03f).lifetime(10))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(Vec3.ZERO, 0.5f * w), WaterLook.MIST_SCALE)
                        .count(1).speed(0.012f).lifetime(12));
        return b.build();
    }

    /**
     * The torrent landing: the clean splash at full power ({@link WaterSplashRules}): 10 big blobs and a ring, gone in 14
     * ticks, no spray cloud, mist or puddle left on the floor.
     */
    public static VfxSpec torrentImpact(Vec3 at, Vec3 away, float size) {
        Vec3 n = unit(away);
        // Clean splash at full power (fight-feel 1.7): the big blobs and a ring, nothing left behind.
        return WaterLook.cleanSplash(VfxSpec.builder(), at, n, 1f, true).build();
    }

    /**
     * The big-source ground wave in flight (round-2 item 02), anchored to the wave entity which stands on the floor at its
     * centre ({@code from} is the offset of the effect's origin from that, normally zero): the 2.5 x 1.2 body is the mesh
     * the renderer draws ({@code WaterBodyRenderer.groundWave}: a body tube plus a 0.25 block foam crest tube stacked on it);
     * this adds the foam round it - a line of white spray along the crest, spindrift thrown forward off the front, a lower
     * line of water spray and a mist hanging behind. {@code width} and {@code height} are the wave's blocks.
     */
    public static VfxSpec groundWave(Vec3 from, Vec3 dir, float width, float height) {
        Vec3 d = new Vec3(dir == null ? 0 : dir.x, 0, dir == null ? 1 : dir.z);
        d = d.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : d.normalize();
        Vec3 side = new Vec3(-d.z, 0, d.x).scale(width * 0.5);
        Vec3 base = from == null ? Vec3.ZERO : from;
        Vec3 crest = base.add(0, height * 0.95, 0).add(d.scale(0.35));
        Vec3 foot = base.add(0, 0.25, 0).add(d.scale(0.5));
        float w = width / 2.5f;
        return VfxSpec.builder()
                // The foam crest: white spray streaming off the whole width of the lip.
                .emitter(WaterLook.spray(VfxSpec.Emitter.line(crest.subtract(side), crest.add(side)), VfxRamp.VAPOR,
                        WaterLook.SPRAY_SCALE * 1.2f).count(n(10 * w)).speed(0.04f).lifetime(12))
                // Spindrift thrown forward off the front.
                .emitter(WaterLook.spray(VfxSpec.Emitter.line(foot.subtract(side), foot.add(side)), VfxRamp.WATER,
                        WaterLook.SPRAY_SCALE).count(n(6 * w)).speed(0.1f).lifetime(10))
                .emitter(WaterLook.mist(VfxSpec.Emitter.line(base.subtract(d.scale(0.4)).subtract(side),
                        base.subtract(d.scale(0.4)).add(side)), WaterLook.MIST_SCALE * 1.3f)
                        .count(2).speed(0.02f).lifetime(14))
                .build();
    }

    /** A ground wave running out or breaking on a wall: a clean splash, blobs thrown up along its width (nothing left on the floor). */
    public static VfxSpec groundWaveBreak(Vec3 at, Vec3 dir, float width) {
        Vec3 d = new Vec3(dir == null ? 0 : dir.x, 0, dir == null ? 1 : dir.z);
        d = d.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : d.normalize();
        Vec3 side = new Vec3(-d.z, 0, d.x).scale(width * 0.5);
        Vec3 p = at.add(0, 0.3, 0);
        float w = Math.max(0.4f, Math.min(2f, width / 2.5f));
        int blobs = WaterSplashRules.blobCount(0.5f + 0.5f * (w - 0.4f) / 1.6f);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(WaterLook.blob(VfxSpec.Emitter.line(p.subtract(side), p.add(side)), 3.2f)
                .count(blobs).speed(0.24f));
        return b.build();
    }

    /** An ice dart in flight: the dagger mesh is the body; only a few tiny faint flakes behind it, no streak. */
    public static VfxSpec dartFlight() {
        return VfxSpec.builder()
                .emitter(WaterLook.spray(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.05f), VfxRamp.ICE, 0.35f)
                        .count(1).speed(0.004f).lifetime(6)).build();
    }

    /** An ice disc in flight: a short, soft pale trail (about one disc long, fading fast) and a few frost flakes behind the spinning body (the body is the mesh). */
    public static VfxSpec discFlight() {
        return VfxSpec.builder()
                .emitter(WaterLook.spray(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.12f), VfxRamp.ICE, 0.9f)
                        .count(2).speed(0.008f).lifetime(10))
                .ribbon(VfxSpec.Ribbon.anchorTrail(2, 0.05f, 4, VfxRamp.VAPOR, 0.25f)).build();
    }

    /**
     * One-shot impact at {@code at}. {@code away} points back out of the struck surface (the hit
     * face's normal, or the reverse of the flight for a creature); it shapes the spray, the crown
     * and the ring. Liquid splashes ({@link WaterLook#splash}), ice shatters ({@link WaterLook#shatter}).
     */
    public static VfxSpec impact(Vec3 at, Vec3 away, WaterPhase phase, float size) {
        return impact(at, away, phase, size, false);
    }

    /** {@link #impact(Vec3, Vec3, WaterPhase, float)}; {@code heavy} (a blast, an ice slug) shakes the camera. */
    public static VfxSpec impact(Vec3 at, Vec3 away, WaterPhase phase, float size, boolean heavy) {
        float power = (clampSize(size) - 0.4f) / 2.4f;
        return WaterLook.impact(VfxSpec.builder(), at, away, phase, power, heavy).build();
    }

    /**
     * A tap bullet's impact: the clean liquid splash ({@link WaterLook#cleanSplash}: 5-10 big solid blobs, gone in 14 ticks,
     * nothing on the floor). Ice keeps its shatter.
     */
    public static VfxSpec bulletImpact(Vec3 at, Vec3 away, WaterPhase phase, float size) {
        float power = (clampSize(size) - 0.4f) / 2.4f;
        return WaterLook.impact(VfxSpec.builder(), at, away, phase, power, false).build();
    }

    /** The compress-and-drive beat at the hands, played as the shot leaves. */
    public static VfxSpec muzzle(Vec3 hands, Vec3 direction, WaterPhase phase, float size) {
        float s = clampSize(size);
        Vec3 d = unit(direction);
        WaterPhase p = phase == WaterPhase.ICE ? WaterPhase.ICE : WaterPhase.LIQUID;
        VfxRamp ramp = WaterVfx.ramp(p);
        VfxSpec.Builder b = VfxSpec.builder()
                // Water pulled in tight between the palms (negative speed: inward).
                .emitter(p == WaterPhase.ICE
                        ? WaterLook.glints(VfxSpec.Emitter.sphere(hands, 0.4f + 0.15f * s), 1.5f)
                                .count(n(12 + 6 * s)).speed(-0.05f).lifetime(10)
                        : WaterLook.spray(VfxSpec.Emitter.sphere(hands, 0.4f + 0.15f * s))
                                .count(n(16 + 8 * s)).speed(-0.05f).lifetime(10))
                // Driven out along the push.
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(hands, d, 16f), ramp, WaterLook.SPRAY_SCALE)
                        .count(n(14 + 6 * s)).speed(0.45f).lifetime(12))
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(hands, d, 25f), WaterLook.MIST_SCALE)
                        .count(2).speed(0.14f).lifetime(10))
                .ribbon(WaterLook.ribbon(VfxSpec.Ribbon.arc(hands, hands.add(d.scale(1.8)), 0.08, 5),
                        0.3f + 0.15f * s, 6, p, 1.1f));
        return b.build();
    }

    public static VfxSpec fizzle(Vec3 at, WaterPhase phase, float size) {
        float s = clampSize(size);
        VfxSpec.Builder b = VfxSpec.builder();
        if (phase == WaterPhase.ICE) {
            b.emitter(WaterLook.chips(VfxSpec.Emitter.sphere(at, 0.12f * s), WaterLook.CHIP_SCALE)
                    .count(n(10 + 4 * s)).speed(0.07f).lifetime(18))
                    .emitter(WaterLook.glints(VfxSpec.Emitter.sphere(at, 0.12f * s), 1.4f).count(n(6)).speed(0.1f)
                            .lifetime(12));
        } else if (phase != WaterPhase.VAPOR) {
            b.emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.12f * s)).count(n(10 + 4 * s)).speed(0.08f)
                    .lifetime(18));
        }
        return b.emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.2f * s), WaterLook.MIST_SCALE)
                .count(n(4 + 2 * s)).speed(0.025f).lifetime(22)).build();
    }

    private static int n(float count) {
        return Math.max(1, Math.min(WaterVfx.MAX_BASE_COUNT, Math.round(count)));
    }

    private static float clampSize(float size) {
        return Float.isFinite(size) ? Math.max(0.2f, Math.min(4f, size)) : 1f;
    }

    private static Vec3 unit(Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return new Vec3(0, 1, 0);
        return v.normalize();
    }
}
