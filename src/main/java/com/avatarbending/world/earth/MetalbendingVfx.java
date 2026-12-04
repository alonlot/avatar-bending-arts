package com.avatarbending.world.earth;

import com.avatarbending.network.Net;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Every effect Metalbending (earth spec #13) emits, in ONE class so the VFX toolkit can re-skin it
 * later. P-14/P-15: metal flying is the real metal block; on top of the block's own crumbs this adds
 * metallic glints (white flash-sparks on the lightning ramp), grinding orange sparks, grey flakes,
 * and for creeping metal a ripple of metal lumps racing along the path (phantom constructs of the
 * real metal block that rise and sink again: nothing is warped in the world, ruling P-24).
 *
 * <p>The signature beat is the SQUEEZE: glints draw inward onto the bender's closing hands (or onto
 * the metal that is about to answer) BEFORE anything moves.
 */
public final class MetalbendingVfx {
    private static final ResourceLocation ID = new ResourceLocation("avatarbending:metalbending");
    /** Phantom ripple lumps alive at once is bounded by this stride over the path. */
    static final int LUMP_STRIDE = 1;

    private MetalbendingVfx() {}

    private static void play(ServerPlayer owner, VfxSpec spec) {
        ServerVfxEmitter.forEntity(owner, owner, ID).play(spec);
    }

    /** Vanilla white-blue electric sparks: the glint of metal catching light (reads at any distance). */
    private static void glint(ServerPlayer p, Vec3 at, int count, double spread, double speed) {
        if (p.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, Math.min(count, 40), spread, spread, spread, speed);
        }
    }

    private static VfxSpec.Emitter.Builder glints(Vec3 at, float radius, int count, float speed, int life) {
        return VfxSpec.Emitter.sphere(at, radius).sprite(VfxSprite.SPARK.id()).count(count).speed(speed)
                .scale(1f).lifetime(life).ramp(VfxRamp.LIGHTNING);
    }

    private static VfxSpec.Emitter.Builder flakes(Vec3 at, float radius, int count, float speed) {
        return VfxSpec.Emitter.sphere(at, radius).sprite(VfxSprite.DEBRIS.id()).count(count).speed(speed)
                .scale(0.5f).lifetime(9).ramp(VfxRamp.EARTH_STONE).emissive(0f);
    }

    /**
     * Metal striking a creature or a face: a short, crisp ring of bright sparks and glints, a brief
     * flash, a pinch of grey grit and (on a face) a small dent. Everything is gone in well under a
     * second: no smoke, no dust ring. {@code normal} null means a creature (no mark).
     */
    public static void strike(ServerLevel level, Vec3 at, Vec3 normal, BlockState state, float mass) {
        float p = Math.max(0f, Math.min(mass, 1f));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 14 + Math.round(10 * p), 0.15, 0.15, 0.15, 0.45);
        EarthParticles.chips(level, at, state, 6, 0.3);
        Vec3 n = normal == null || normal.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : normal.normalize();
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.55f + 0.35f * p).lifetime(3).ramp(VfxRamp.LIGHTNING))
                .emitter(glints(at, 0.1f, 8 + Math.round(6 * p), 0.45f, 9))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(VfxSprite.SPARK.id()).count(6).speed(0.3f).lifetime(8)
                        .ramp(VfxRamp.FIRE_GLOW))
                .emitter(flakes(at, 0.15f, 4, 0.18f));
        if (p >= EarthLook.MIN_SHAKE_MASS) b.shake(at, 0.12f + 0.15f * p, 9f);
        if (normal != null) b.decal(at.add(n.scale(0.01)), n, 0.25f + 0.2f * p, DecalKind.CRACK, 160);
        EarthLook.play(level, at, b.build());
    }

    /** Where the bender's two closing hands meet: in front of the chest. */
    public static Vec3 hands(ServerPlayer p) {
        Vec3 look = EarthTargets.horizontalLook(p);
        return p.position().add(look.x * 0.55, 1.05, look.z * 0.55);
    }

    /** The squeeze, one tick of it: glints and a thin grey haze drawn INTO the closing hands. */
    public static void squeeze(ServerPlayer p, int tick, float progress) {
        Vec3 h = hands(p);
        float r = 0.75f - 0.5f * Math.max(0f, Math.min(progress, 1f));
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(glints(h, r, 3 + Math.round(3 * progress), -0.07f, 7))
                .emitter(VfxSpec.Emitter.sphere(h, r).sprite(VfxSprite.DUST.id()).count(2).speed(-0.04f).scale(0.6f)
                        .lifetime(8).ramp(VfxRamp.SMOKE).emissive(0f));
        if (progress > 0.7f) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, h).radius(0.1f).lifetime(3).ramp(VfxRamp.LIGHTNING).intensity(0.9f));
        }
        glint(p, h, 2 + Math.round(4 * progress), 0.35 * (1 - progress) + 0.05, 0.02);
        play(p, b.build());
    }

    /** The metal answers before it moves: a shudder of glints and flakes off the block. */
    public static void shudder(ServerPlayer p, ServerLevel level, BlockPos src, BlockState state, int tick) {
        Vec3 c = Vec3.atCenterOf(src);
        EarthParticles.crumble(level, c.add(0, 0.5, 0), state, 3 + tick);
        glint(p, c.add(0, 0.2, 0), 8, 0.5, 0.05);
        play(p, VfxSpec.builder().emitter(glints(c, 0.55f, 5, 0.03f, 8)).emitter(flakes(c.add(0, 0.5, 0), 0.4f, 3, 0.02f)).build());
    }

    /** The metal tears free of its place: a burst of grit, glints and a ring of dust. */
    public static void liftOff(ServerPlayer p, ServerLevel level, BlockPos src, BlockState state) {
        Vec3 c = Vec3.atCenterOf(src);
        EarthParticles.crumble(level, c, state, 24);
        EarthParticles.chips(level, c.add(0, 0.3, 0), state, 14, 0.3);
        glint(p, c, 24, 0.5, 0.25);
        play(p, VfxSpec.builder().mesh(VfxSpec.Mesh.of(MeshKind.FLASH, c).radius(0.8f).lifetime(4).ramp(VfxRamp.LIGHTNING))
                .emitter(glints(c, 0.4f, 10, 0.25f, 10)).emitter(flakes(c, 0.5f, 6, 0.1f)).build());
    }

    /** The flat two-handed shove sends the metal away. */
    public static void shove(ServerPlayer p, Vec3 at, Vec3 dir) {
        glint(p, at, 20, 0.2, 0.4);
        play(p, VfxSpec.builder().mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.9f).lifetime(4).ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.cone(at, dir, 25f).sprite(VfxSprite.SPARK.id()).count(10).speed(0.4f)
                        .lifetime(8).ramp(VfxRamp.LIGHTNING)).build());
    }

    /** Metal meeting something: a hard ring of glints, grey flakes and (heavy) a jolt. */
    public static void impact(ServerPlayer p, Vec3 at, float power, boolean heavy) {
        glint(p, at, 24 + Math.round(12 * power), 0.15, 0.5);
        VfxSpec.Builder b = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.7f + 0.5f * power).lifetime(4).ramp(VfxRamp.LIGHTNING))
                .emitter(glints(at, 0.15f, 12 + Math.round(10 * power), 0.4f, 12))
                .emitter(VfxSpec.Emitter.sphere(at, 0.15f).sprite(VfxSprite.SPARK.id()).count(6).speed(0.3f).lifetime(10)
                        .ramp(VfxRamp.FIRE_GLOW))
                .emitter(flakes(at, 0.3f, 8, 0.12f));
        if (heavy) b.shake(at, 0.15f + 0.2f * power, 10f);
        play(p, b.build());
    }

    /**
     * Follows a hurled metal construct: a thin glint trail while it flies and the impact burst
     * where it ends (the construct's own landing crumbs are {@code EarthConstructVfx}).
     */
    public static void follow(ServerPlayer p, ServerLevel level, EarthBlockConstruct c, boolean heavy) {
        step(p, level, c, c.position(), 0, heavy);
    }

    private static void step(ServerPlayer p, ServerLevel level, EarthBlockConstruct c, Vec3 last, int age, boolean heavy) {
        if (c.isRemoved() || age > 80) {
            if (age > 0) impact(p, last.add(0, 0.3, 0), 0.8f, heavy);
            return;
        }
        Vec3 now = c.position().add(0, c.getBbHeight() / 2.0, 0);
        if (c.mode() == EarthBlockConstruct.Mode.FLY && age % 2 == 0) {
            play(p, VfxSpec.builder().emitter(glints(now, 0.2f, 2, 0.02f, 6)).build());
        }
        EarthScheduler.schedule(level, 1, () -> step(p, level, c, now, age + 1, heavy));
    }

    /** A shard cloud gathering at {@code at}: glints drawn in around it. */
    public static void cloudGather(ServerPlayer p, Vec3 at, int shards) {
        glint(p, at, 4 + shards, 0.7, 0.02);
        play(p, VfxSpec.builder().emitter(glints(at, 0.9f, 2 + shards, -0.06f, 8)).build());
    }

    /** The cloud leaves the hands in a fan. */
    public static void cloudRelease(ServerPlayer p, Vec3 at, Vec3 dir) {
        glint(p, at, 36, 0.6, 0.45);
        play(p, VfxSpec.builder().mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(1.1f).lifetime(5).ramp(VfxRamp.LIGHTNING))
                .emitter(VfxSpec.Emitter.cone(at, dir, 35f).sprite(VfxSprite.SPARK.id()).count(16).speed(0.5f)
                        .lifetime(9).ramp(VfxRamp.LIGHTNING)).build());
    }

    /** Nothing metal answers: a few dull flakes at the hands. */
    public static void fizzle(ServerPlayer p) {
        play(p, VfxSpec.builder().emitter(flakes(hands(p), 0.3f, 4, 0.03f)).build());
    }

    /** Draws the grapple cable from {@code p}'s hand to {@code anchor} for {@code ticks} (to the bender and everyone tracking). */
    public static void cable(ServerPlayer p, Vec3 anchor, int ticks) {
        if (p.connection == null) return;
        Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new com.avatarbending.network.earth.SMetalCablePacket(p.getId(), anchor.x, anchor.y, anchor.z, ticks));
    }

    /** The anchor of a grapple takes the cable: a burst of glints where it bites. */
    public static void anchor(ServerPlayer p, Vec3 at) {
        glint(p, at, 30, 0.3, 0.35);
        play(p, VfxSpec.builder().emitter(glints(at, 0.15f, 14, 0.3f, 10))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(VfxSprite.SPARK.id()).count(6).speed(0.2f).lifetime(8)
                        .ramp(VfxRamp.FIRE_GLOW)).build());
    }

    /** One cell of the creeping-metal ripple, {@code i} cells along: glints, flakes and a rising lump. */
    public static void rippleCell(ServerPlayer p, ServerLevel level, BlockPos cell, int i) {
        BlockState state = level.getBlockState(cell);
        if (state.isAir()) return;
        Vec3 top = Vec3.atCenterOf(cell).add(0, 0.55, 0);
        EarthParticles.crumble(level, top, state, 5);
        glint(p, top, 6, 0.3, 0.12);
        play(p, VfxSpec.builder().emitter(glints(top, 0.3f, 4, 0.1f, 8)).emitter(flakes(top, 0.25f, 2, 0.04f)).build());
        if (i % LUMP_STRIDE == 0 && level.getBlockState(cell.above()).isAir()) {
            Vec3 bottom = Vec3.atBottomCenterOf(cell.above()).add(0, -0.25, 0);
            EarthBlockConstruct.create(level, EarthEntities.EARTH_SHARD.get(), p, bottom, state,
                            "avatarbending:metalbending_creeping_metal", 16)
                    .phantom().scaled(1.5f).rise(5, 0, net.minecraft.core.Direction.UP, 0.55);
        }
    }

    /** A bright thread along {@code cells} (a few at a time) so the ripple reads as one racing line. */
    public static void rippleThread(ServerPlayer p, List<Vec3> points) {
        if (points.size() < 2) return;
        List<Vec3> pts = new ArrayList<>(points);
        play(p, VfxSpec.builder().ribbon(new VfxSpec.Ribbon(pts, 0.22f, 9, VfxRamp.LIGHTNING, 1.6f)).build());
    }

    /** The ripple arrives: the metal snaps shut around the feet. */
    public static void snap(ServerPlayer p, ServerLevel level, Vec3 feet, BlockState metal) {
        glint(p, feet.add(0, 0.3, 0), 36, 0.4, 0.4);
        EarthParticles.chips(level, feet.add(0, 0.2, 0), metal, 24, 0.3);
        impact(p, feet.add(0, 0.3, 0), 1f, true);
    }

    /** Metal armor closes over the body: eight plates fly in from around it and fuse onto it, glints sweep down it. */
    public static void armorForms(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level)) return;
        Vec3 c = p.position().add(0, 1.0, 0);
        EarthParticles.chips(level, c, Metal.ironShard(), 16, 0.2);
        glint(p, c, 40, 0.5, 0.3);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            double y = (i % 2 == 0 ? 1.55 : 0.55);
            Vec3 from = p.position().add(Math.cos(a) * 1.6, y + 0.3, Math.sin(a) * 1.6);
            EarthBlockConstruct.create(level, EarthEntities.EARTH_SHARD.get(), p, from.subtract(0, 0.2, 0), Metal.ironShard(),
                            "avatarbending:metalbending_metal_armor", 14)
                    .converge(p.position().add(0, y, 0), 7, 0.55f);
        }
        play(p, VfxSpec.builder().mesh(VfxSpec.Mesh.of(MeshKind.RING, c).axis(new Vec3(0, 1, 0)).radius(0.9f).lifetime(8)
                        .ramp(VfxRamp.LIGHTNING).intensity(1f))
                .emitter(VfxSpec.Emitter.ring(c.add(0, 0.5, 0), new Vec3(0, 1, 0), 0.6f).sprite(VfxSprite.SPARK.id())
                        .count(16).speed(-0.02f).lifetime(14).ramp(VfxRamp.LIGHTNING)).build());
    }

    /** Wearing the armor: a glint runs over the shoulders now and then. */
    public static void armorGleam(ServerPlayer p) {
        glint(p, p.position().add(0, 1.1, 0), 12, 0.4, 0.02);
        play(p, VfxSpec.builder().emitter(glints(p.position().add(0, 1.1, 0), 0.45f, 8, 0.01f, 10)).build());
    }

    /** Skating on a line: grinding sparks behind the heels. */
    public static void skate(ServerPlayer p, Vec3 dir) {
        if (p.tickCount % 2 != 0) return;
        Vec3 heel = p.position().subtract(dir.scale(0.8)).add(0, 0.05, 0);
        glint(p, heel, 6, 0.1, 0.25);
        play(p, VfxSpec.builder().emitter(VfxSpec.Emitter.cone(heel, dir.scale(-1), 30f).sprite(VfxSprite.SPARK.id())
                .count(5).speed(0.25f).lifetime(8).ramp(VfxRamp.FIRE_GLOW)).build());
    }
}
