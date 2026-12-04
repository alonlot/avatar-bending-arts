package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.earth.EarthFistsRules;
import com.avatarbending.core.earth.EarthLookMath;
import com.avatarbending.network.Net;
import com.avatarbending.network.SPlayVfxPacket;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.earth.EarthRamps;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/**
 * Earth's shared visual vocabulary on the VFX toolkit (mirror of {@code FireLook}), so every earth
 * family reads as one element: rock the ACTUAL block (P-14, P-15 stay as they are - the constructs
 * are block models and the vanilla block crumbs stay), with the toolkit adding weight around them:
 * soft dust and smoke tinted like the block, tumbling debris, a camera thump, a crack in the floor.
 *
 * <h2>How to use it (other earth lanes)</h2>
 * Every helper takes the {@link ServerLevel}, a position and the source {@link BlockState}; it sends
 * ONE {@link VfxSpec} to everyone within 64 blocks (no caster or ability needed) and does nothing for
 * air. Call it next to the existing {@link EarthParticles} crumbs, from your ability's own
 * {@code <Ability>Vfx} class, never from gameplay code:
 * <ul>
 *   <li>{@link #tearOut} - rock leaving the ground or a wall: dust ring, debris fountain, ground
 *       crack. {@code power} 0..1 (a pebble 0.3, a wall slab or compression 0.8).</li>
 *   <li>{@link #trail} - every tick or two of a flying rock: a thin dust wake and the odd chip.</li>
 *   <li>{@link #impact} - rock meeting a creature, wall or floor: camera shake scaled by
 *       {@code mass} (blocks-worth: scale cubed, see {@link EarthLookMath#massOfScale}), debris
 *       burst, dust plume, crack decal on the struck face when {@code normal} is given.</li>
 *   <li>{@link #stomp} - a stamp or slam at the feet: shake, flat dust ring, crack.</li>
 *   <li>{@link #cloud} - a soft billowing dust cloud (smoke sprite, tinted): the toolkit's way to get
 *       volume instead of grainy points.</li>
 *   <li>{@link #swirl} - dust circling a centre (storm, whirl): a spinning ring of dust plus a
 *       dust-coloured RING mesh.</li>
 *   <li>{@link #rampFor} - the earth ramp matching a block, if you build your own VfxSpec.</li>
 * </ul>
 * Counts are base counts: each viewer's quality setting scales them. Meshes and the whole class are
 * data only; nothing here touches the client.
 */
public final class EarthLook {
    /** Everyone within this many blocks of the effect receives it. */
    public static final double AUDIENCE = 64.0;
    private static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "earth_look");
    /** How long a crack in the ground stays, ticks (20 s). */
    public static final int CRACK_TICKS = 400;
    /** Rocks lighter than this (a chunk of a compression gather) do not move the camera at all. */
    public static final float MIN_SHAKE_MASS = 0.05f;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private EarthLook() {}

    /** The earth ramp (dust colour) nearest {@code state}'s own colour. */
    public static VfxRamp rampFor(ServerLevel level, Vec3 at, BlockState state) {
        return EarthRamps.forMapColour(state.getMapColor(level, BlockPos.containing(at)).col);
    }

    /** Sends {@code spec} to everyone near {@code at}. */
    public static void play(ServerLevel level, Vec3 at, VfxSpec spec) {
        Net.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                at.x, at.y, at.z, AUDIENCE, level.dimension())), new SPlayVfxPacket(-1, ID, spec, false));
    }

    // ------------------------------------------------------------------------- ground dust

    /** Y of the top of the floor under {@code at} (looks down at most 4 blocks), else {@code at.y}. */
    public static double floorY(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        for (int i = 0; i < 5; i++) {
            BlockPos q = p.below(i);
            BlockState st = level.getBlockState(q);
            if (!st.getCollisionShape(level, q).isEmpty()) return q.getY() + st.getCollisionShape(level, q).max(
                    net.minecraft.core.Direction.Axis.Y);
        }
        return at.y;
    }

    /**
     * The one dust primitive of the earth abilities: about half the old puffs, each living about 0.55 s,
     * spread {@code spread} blocks around {@code at} and pulled down to the floor (never above the knee), so
     * dust is never born on a caster's body. {@code count} is the OLD count; it is halved here.
     */
    public static void groundDust(ServerLevel level, Vec3 at, BlockState state, int count, double spread) {
        groundDust(level, at, state, count, spread, EarthLookMath.DUST_LIFE_TICKS);
    }

    /** {@link #groundDust(ServerLevel, Vec3, BlockState, int, double)} with puffs that live {@code lifeTicks} (capped). */
    public static void groundDust(ServerLevel level, Vec3 at, BlockState state, int count, double spread, int lifeTicks) {
        if (state.isAir()) return;
        double floor = floorY(level, at);
        Vec3 low = new Vec3(at.x, EarthLookMath.dustHeight(at.y, floor), at.z);
        VfxRamp ramp = rampFor(level, low, state);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.sphere(low, (float) Math.max(0.1, spread)).sprite(VfxSprite.DUST.id())
                .count(EarthLookMath.dustCount(count)).speed(0.03f).scale(EarthLookMath.dustScale(1.3f))
                .lifetime(Math.min(EarthLookMath.dustLife(lifeTicks), EarthLookMath.DUST_LIFE_TICKS)).ramp(ramp).emissive(0f));
        play(level, low, b.build());
    }

    // ------------------------------------------------------------------------- wall burst

    /**
     * The one-shot plume of a wall (or any slab) bursting out of the floor: a fan of big ground-coloured
     * puffs along the whole foot, thrown up about 1.5 blocks and a little toward {@code out}, living about
     * 0.5 s. {@code width} columns wide centred on {@code centre} (the floor level, middle of the foot).
     */
    public static void wallBurst(ServerLevel level, Vec3 centre, Vec3 along, Vec3 out, int width, BlockState state) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, centre, state);
        VfxSpec.Builder b = VfxSpec.builder();
        int half = Math.min(width, 9) / 2;
        for (int k = -half; k <= half; k++) {
            Vec3 at = centre.add(along.scale(k)).add(out.scale(0.55));
            b.emitter(VfxSpec.Emitter.cone(at, UP.add(out.scale(0.25)), 32f).sprite(VfxSprite.DUST.id())
                    .count(14).speed(0.13f).scale(EarthLookMath.MAX_DUST_SCALE).lifetime(EarthLookMath.MAX_DUST_LIFE_TICKS)
                    .ramp(ramp).emissive(0f));
        }
        b.emitter(VfxSpec.Emitter.sphere(centre.add(out.scale(0.9)).add(0, 0.2, 0), (float) (half + 0.8)).sprite(VfxSprite.DUST.id())
                .count(18).speed(0.05f).scale(EarthLookMath.MAX_DUST_SCALE).lifetime(EarthLookMath.MAX_DUST_LIFE_TICKS)
                .ramp(ramp).emissive(0f));
        play(level, centre, b.build());
    }

    /** A low billow ring thrown out of the floor round {@code centre} (the dome's foot): puffs flung up and outward. */
    public static void billowRing(ServerLevel level, Vec3 centre, double radius, BlockState state) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, centre, state);
        VfxSpec.Builder b = VfxSpec.builder();
        int n = 12;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
            b.emitter(VfxSpec.Emitter.cone(centre.add(dir.scale(radius)), UP.scale(0.8).add(dir.scale(0.5)), 35f)
                    .sprite(VfxSprite.DUST.id()).count(10).speed(0.11f).scale(EarthLookMath.MAX_DUST_SCALE)
                    .lifetime(EarthLookMath.MAX_DUST_LIFE_TICKS).ramp(ramp).emissive(0f));
        }
        play(level, centre, b.build());
    }

    // ------------------------------------------------------------------------- tear-out

    /**
     * Rock torn out of the ground (or a wall): an outward dust ring along the floor, a debris
     * fountain thrown up, a dust plume and, when it came out of a floor, a crack in it.
     * {@code mouth} is the middle of the hole's open face; {@code faceUp} says it is a floor.
     */
    public static void tearOut(ServerLevel level, Vec3 mouth, BlockState state, boolean faceUp, float power) {
        if (state.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        VfxRamp ramp = rampFor(level, mouth, state);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(mouth.add(0, 0.1, 0), UP, 0.35f + 0.25f * p).sprite(VfxSprite.DUST.id())
                .count(EarthLookMath.dustCount(EarthLookMath.grains(10, p))).speed(0.1f + 0.06f * p)
                .scale(EarthLookMath.dustScale(2.4f + 1.4f * p)).lifetime(EarthLookMath.dustLife(26))
                .ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(mouth, faceUp ? UP : UP.scale(0.5), 55f).sprite(VfxSprite.DEBRIS.id())
                .count(EarthLookMath.grains(8, p)).speed(0.28f + 0.12f * p).scale(1.6f).lifetime(30)
                .ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(mouth.add(0, 0.3, 0), 0.3f).sprite(VfxSprite.SMOKE.id())
                .count(EarthLookMath.dustCount(EarthLookMath.grains(2, p))).speed(0.03f)
                .scale(EarthLookMath.dustScale(0.9f + 0.7f * p)).lifetime(EarthLookMath.dustLife(30))
                .ramp(ramp).emissive(0f));
        if (faceUp) {
            b.decal(mouth.add(0, 0.01, 0), UP, 0.55f + 0.5f * p, DecalKind.CRACK, CRACK_TICKS);
        }
        play(level, mouth, b.build());
    }

    // ------------------------------------------------------------------------- flight

    /** A flying rock's wake, once a tick or two: dust streaming behind {@code centre}, an odd chip. */
    public static void trail(ServerLevel level, Vec3 centre, Vec3 motion, BlockState state, float power) {
        if (state.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        VfxRamp ramp = rampFor(level, centre, state);
        Vec3 back = motion.lengthSqr() < 1e-6 ? Vec3.ZERO : motion.normalize().scale(-0.05);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.sphere(centre, 0.25f + 0.2f * p).sprite(VfxSprite.DUST.id())
                .count(EarthLookMath.dustCount(EarthLookMath.grains(2, p))).speed(0.01f)
                .scale(EarthLookMath.dustScale(1.3f + 1.0f * p)).lifetime(EarthLookMath.dustLife(18))
                .ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(centre, back.lengthSqr() == 0 ? UP : back, 50f).sprite(VfxSprite.DEBRIS.id())
                .count(2).speed(0.05f).scale(1.2f).lifetime(24).ramp(ramp).emissive(0f));
        play(level, centre, b.build());
    }

    // ------------------------------------------------------------------------- impact

    /**
     * A heavy impact at {@code point}: the camera thumps (strength and reach from {@code mass}), a
     * debris burst flies out, a dust plume rises with a smoke core, a dust ring races along the
     * ground and, with a {@code normal}, a crack is left on the struck face. {@code normal} null: a
     * hit on a creature (no mark).
     */
    public static void impact(ServerLevel level, Vec3 point, Vec3 normal, BlockState state, float mass) {
        if (state.isAir()) return;
        float m = Math.max(0f, mass);
        float p = EarthLookMath.clamp01(m);
        VfxRamp ramp = rampFor(level, point, state);
        Vec3 n = normal == null || normal.lengthSqr() < 1e-9 ? UP : normal.normalize();
        // a hit on a creature (no normal) leaves half the cloud of a hit on the ground
        float cloud = normal == null ? EarthLookMath.TARGET_CLOUD_FACTOR : 1f;
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.sphere(point, 0.12f).sprite(VfxSprite.DEBRIS.id())
                .count(EarthLookMath.grains(12, p)).speed(0.3f + 0.12f * p).scale(1.7f).lifetime(34)
                .ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(point, 0.3f).sprite(VfxSprite.DUST.id())
                .count(EarthLookMath.dustCount(Math.round(EarthLookMath.grains(12, p) * cloud))).speed(0.07f + 0.05f * p)
                .scale(EarthLookMath.dustScale((2.2f + 1.1f * p) * cloud)).lifetime(EarthLookMath.dustLife(28))
                .ramp(ramp).emissive(0f));
        // no smoke core for a hit on a creature or in the air: it would hang at chest height
        if (normal != null) b.emitter(VfxSpec.Emitter.sphere(point.add(n.scale(0.2)), 0.3f).sprite(VfxSprite.SMOKE.id())
                .count(EarthLookMath.dustCount(EarthLookMath.grains(2, p))).speed(0.035f)
                .scale(EarthLookMath.dustScale((1.2f + 0.9f * p) * cloud)).lifetime(EarthLookMath.dustLife(32))
                .ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.ring(point.add(n.scale(0.1)), n, 0.2f).sprite(VfxSprite.DUST.id())
                .count(EarthLookMath.dustCount(Math.round(EarthLookMath.grains(10, p) * cloud))).speed(0.16f + 0.08f * p)
                .scale(EarthLookMath.dustScale(2.6f * cloud)).lifetime(EarthLookMath.dustLife(24))
                .ramp(ramp).emissive(0f));
        if (m >= MIN_SHAKE_MASS) b.shake(point, EarthLookMath.shakeStrength(m), EarthLookMath.shakeRadius(m));
        if (normal != null) {
            b.decal(point.add(n.scale(0.01)), n, 0.4f + 0.5f * p, DecalKind.CRACK, CRACK_TICKS);
        }
        play(level, point, b.build());
    }

    // ------------------------------------------------------------------------- stomp

    /** A stamp or slam at the feet: a thump, a flat dust ring racing out, a crack. {@code power} 0..1. */
    public static void stomp(ServerLevel level, Vec3 feet, BlockState ground, float power) {
        stomp(level, feet, ground, power, 26);
    }

    /** {@link #stomp(ServerLevel, Vec3, BlockState, float)} whose dust and debris live {@code lifeTicks} (capped). */
    public static void stomp(ServerLevel level, Vec3 feet, BlockState ground, float power, int lifeTicks) {
        if (ground.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        VfxRamp ramp = rampFor(level, feet, ground);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 0.3f).sprite(VfxSprite.DUST.id())
                .count(EarthLookMath.dustCount(EarthLookMath.grains(12, p))).speed(0.12f + 0.08f * p)
                .scale(EarthLookMath.dustScale(2.6f + 1.2f * p)).lifetime(EarthLookMath.dustLife(lifeTicks))
                .ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(feet.add(0, 0.1, 0), UP, 70f).sprite(VfxSprite.DEBRIS.id())
                .count(EarthLookMath.grains(6, p)).speed(0.2f + 0.1f * p).scale(1.5f).lifetime(Math.min(26, lifeTicks))
                .ramp(ramp).emissive(0f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.06, 0)).axis(UP).radius(1.3f + 1.2f * p)
                .length(0.4f).lifetime(8).ramp(ramp).intensity(0.7f));
        b.shake(feet, EarthLookMath.stompShake(p), 6f + 8f * p, VfxSpec.ShakeKind.LANDING);
        b.decal(feet.add(0, 0.01, 0), UP, 0.6f + 0.5f * p, DecalKind.CRACK, CRACK_TICKS);
        play(level, feet, b.build());
    }

    /**
     * The meteor landing: a flat shockwave ring, rock chunks flying out and up, and a dust skirt at
     * foot height that is gone within about 8 ticks; a hard camera shake. Nothing stands above the knees.
     */
    public static void meteorLand(ServerLevel level, Vec3 feet, BlockState ground, float power) {
        if (ground.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        VfxRamp ramp = rampFor(level, feet, ground);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), UP, 0.4f).sprite(VfxSprite.DUST.id())
                .count(10).speed(0.22f + 0.08f * p).scale(1.3f).lifetime(7).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(feet.add(0, 0.2, 0), UP, 55f).sprite(VfxSprite.DEBRIS.id())
                .count(14).speed(0.3f + 0.1f * p).scale(1.8f).lifetime(22).ramp(ramp).emissive(0f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.06, 0)).axis(UP).radius(2.6f + 1.4f * p)
                .length(0.3f).lifetime(8).ramp(ramp).intensity(0.9f));
        b.shake(feet, 0.55f + 0.3f * p, 14f, VfxSpec.ShakeKind.LANDING);
        play(level, feet, b.build());
    }

    // ------------------------------------------------------------------------- dust cloud

    /**
     * A soft billowing dust puff: {@code count} smoke-sprite puffs spread through a sphere of
     * {@code radius} at {@code centre} (they swell as they thin out), with dust motes between.
     */
    public static void cloud(ServerLevel level, Vec3 centre, BlockState state, float radius, int count) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, centre, state);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.sphere(centre, radius).sprite(VfxSprite.SMOKE.id()).count(Math.max(1, count))
                .speed(0.02f).scale(1.5f).lifetime(40).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(centre, radius).sprite(VfxSprite.DUST.id()).count(Math.max(1, count))
                .speed(0.03f).scale(2.2f).lifetime(36).ramp(ramp).emissive(0f));
        play(level, centre, b.build());
    }

    /**
     * The standing cloud for ONE tick: {@code points} soft smoke puffs and dust motes dropped at random
     * places through a cylinder of {@code radius} and {@code height} standing on {@code foot} (denser
     * low down). Call it every second tick while the cloud stands: each puff lives about 2 s and swells
     * to several blocks, so the overlap is a billowing mass rather than a spray of points.
     */
    public static void cloudBody(ServerLevel level, Vec3 foot, BlockState state, double radius, double height,
                                 int points, java.util.Random rnd) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, foot, state);
        VfxSpec.Builder b = VfxSpec.builder();
        int n = Math.max(1, Math.min(points, 14));
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(rnd.nextDouble()) * radius;
            double y = Math.pow(rnd.nextDouble(), 1.3) * height;
            Vec3 at = foot.add(Math.cos(a) * d, 0.4 + y, Math.sin(a) * d);
            b.emitter(VfxSpec.Emitter.point(at).radius(0.4f).sprite(VfxSprite.SMOKE.id()).count(1)
                    .speed(0.012f).scale(2.2f).lifetime(40).ramp(ramp).emissive(0f));
            if ((i & 1) == 0) {
                b.emitter(VfxSpec.Emitter.point(at).radius(0.6f).sprite(VfxSprite.DUST.id()).count(1)
                        .speed(0.02f).scale(2.2f).lifetime(30).ramp(ramp).emissive(0f));
            }
        }
        play(level, foot, b.build());
    }

    /**
     * A cloud billowing up out of shaken ground: dust racing out along the floor in two rings and a
     * heap of smoke puffs rising from the middle. {@code radius} is the cloud's reach.
     */
    public static void billow(ServerLevel level, Vec3 foot, BlockState state, float radius) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, foot, state);
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.2, 0), UP, 0.5f).sprite(VfxSprite.SMOKE.id()).count(14)
                .speed(0.06f + 0.02f * radius).scale(2.0f).lifetime(34).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.15, 0), UP, radius * 0.3f).sprite(VfxSprite.DUST.id()).count(14)
                .speed(0.1f + 0.03f * radius).scale(3.2f).lifetime(34).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(foot.add(0, 1.0, 0), radius * 0.35f).sprite(VfxSprite.SMOKE.id()).count(6)
                .speed(0.04f).scale(2.2f).lifetime(38).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(foot.add(0, 0.2, 0), UP, 60f).sprite(VfxSprite.DEBRIS.id()).count(8)
                .speed(0.25f).scale(1.4f).lifetime(28).ramp(ramp).emissive(0f));
        b.shake(foot, 0.14f, 8f);
        play(level, foot, b.build());
    }

    /**
     * One tick of a low rolling dust wall (show: a waist-high wall of dust rolls over the target): puffs
     * scattered across a band {@link EarthFistsRules#WALL_WIDTH} wide and {@link EarthFistsRules#WALL_HEIGHT}
     * high standing on {@code foot} and facing along the horizontal unit direction {@code (dx, dz)}, denser
     * low down, with a few dust jets at its leading edge. Call it every tick while the wall rolls.
     */
    public static void dustWall(ServerLevel level, Vec3 foot, double dx, double dz, BlockState state,
                                java.util.Random rnd) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, foot, state);
        VfxSpec.Builder b = VfxSpec.builder();
        double sx = -dz, sz = dx;
        for (int i = 0; i < 8; i++) {
            double side = (rnd.nextDouble() - 0.5) * EarthFistsRules.WALL_WIDTH;
            double up = 0.15 + Math.pow(rnd.nextDouble(), 1.4) * (EarthFistsRules.WALL_HEIGHT - 0.3);
            double back = (rnd.nextDouble() - 0.4) * EarthFistsRules.WALL_DEPTH;
            Vec3 at = foot.add(sx * side + dx * back, up, sz * side + dz * back);
            b.emitter(VfxSpec.Emitter.point(at).radius(0.35f).sprite(VfxSprite.SMOKE.id()).count(1)
                    .speed(0.01f).scale(2.4f).lifetime(14).ramp(ramp).emissive(0f));
            if ((i & 1) == 0) {
                b.emitter(VfxSpec.Emitter.point(at).radius(0.5f).sprite(VfxSprite.DUST.id()).count(1)
                        .speed(0.02f).scale(2.0f).lifetime(12).ramp(ramp).emissive(0f));
            }
        }
        Vec3 lead = foot.add(dx * EarthFistsRules.WALL_DEPTH * 0.5, 0.1, dz * EarthFistsRules.WALL_DEPTH * 0.5);
        for (int k = -1; k <= 1; k++) {
            Vec3 at = lead.add(sx * k * 1.0, 0, sz * k * 1.0);
            b.emitter(VfxSpec.Emitter.cone(at, UP.add(dx * 0.5, 0, dz * 0.5), 18f).sprite(VfxSprite.DUST.id())
                    .count(2).speed(0.22f).scale(1.6f).lifetime(10).ramp(ramp).emissive(0f));
        }
        play(level, foot, b.build());
    }

    /**
     * Dust jets shot straight up around the foot of a rising rock (show: jets at its base as it leaves the
     * floor): four narrow cones of dust at the corners of the base, thrown upward fast.
     */
    public static void dustJets(ServerLevel level, Vec3 base, BlockState state, float half) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, base, state);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 0.5 * i + Math.PI * 0.25;
            Vec3 at = base.add(Math.cos(a) * half, 0.1, Math.sin(a) * half);
            b.emitter(VfxSpec.Emitter.cone(at, UP.add(Math.cos(a) * 0.25, 0, Math.sin(a) * 0.25), 14f)
                    .sprite(VfxSprite.DUST.id()).count(2).speed(0.3f).scale(1.6f).lifetime(12).ramp(ramp).emissive(0f));
        }
        play(level, base, b.build());
    }

    /**
     * A tall pale plume billowing up out of a landing (the show's boulder drop: about 3 blocks tall, keeps
     * rising): {@code radius} wide at the foot, {@code height} tall, in the pale sand-grey ramp, not the
     * floor's own brown.
     */
    public static void plume(ServerLevel level, Vec3 foot, float radius, float height) {
        plume(level, foot, radius, height, 1f);
    }

    /** {@link #plume(ServerLevel, Vec3, float, float)} with {@code amount} times the puffs (a smaller burst: under 1). */
    public static void plume(ServerLevel level, Vec3 foot, float radius, float height, float amount) {
        VfxRamp ramp = VfxRamp.EARTH_SAND;
        int n1 = Math.max(2, Math.round(14 * amount)), n2 = Math.max(2, Math.round(16 * amount));
        int n3 = Math.max(1, Math.round(8 * amount)), n4 = Math.max(2, Math.round(14 * amount));
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.2, 0), UP, 0.5f).sprite(VfxSprite.SMOKE.id()).count(n1)
                .speed(0.06f + 0.02f * radius).scale(2.4f).lifetime(40).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.cone(foot.add(0, 0.3, 0), UP, 22f).radius(radius * 0.5f).sprite(VfxSprite.SMOKE.id())
                .count(n2).speed(0.045f * height).scale(2.8f).lifetime(46).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.sphere(foot.add(0, height * 0.55, 0), radius * 0.5f).sprite(VfxSprite.SMOKE.id()).count(n3)
                .speed(0.03f).scale(3.0f).lifetime(48).ramp(ramp).emissive(0f));
        b.emitter(VfxSpec.Emitter.ring(foot.add(0, 0.15, 0), UP, radius * 0.4f).sprite(VfxSprite.DUST.id()).count(n4)
                .speed(0.12f + 0.03f * radius).scale(3.2f).lifetime(34).ramp(ramp).emissive(0f));
        play(level, foot, b.build());
    }

    // ------------------------------------------------------------------------- swirl

    /**
     * Dust circling {@code centre} at {@code radius} (a storm, a whirl): a ring of dust sprites
     * flung along the tangent for {@code phase} radians (turn it a little every tick), and a
     * dust-coloured RING mesh round it. {@code height} is how tall the band stands.
     */
    public static void swirl(ServerLevel level, Vec3 centre, BlockState state, float radius, float height,
                             double phase, boolean withMesh) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, centre, state);
        VfxSpec.Builder b = VfxSpec.builder();
        int arms = 8;
        for (int i = 0; i < arms; i++) {
            double a = phase + i * (Math.PI * 2.0 / arms);
            double c = Math.cos(a), s = Math.sin(a);
            Vec3 at = centre.add(c * radius, height * ((i * 0.37) % 1.0), s * radius);
            Vec3 tangent = new Vec3(-s, 0.04, c);
            b.emitter(VfxSpec.Emitter.cone(at, tangent, 12f).radius(0.15f).sprite(VfxSprite.SMOKE.id()).count(2)
                    .speed(0.16f).scale(1.7f).lifetime(14).ramp(ramp).emissive(0f));
        }
        if (withMesh) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, centre).axis(UP).radius(radius).length(height).spin(0.6f)
                    .lifetime(12).ramp(ramp).intensity(0.9f));
        }
        play(level, centre, b.build());
    }
}
