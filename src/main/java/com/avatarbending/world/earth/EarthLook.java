package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.earth.EarthDebrisRules;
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

    // ------------------------------------------------------------------------- clean debris and dust (SPEC 1.7)

    private static final EarthDebrisRules.Budget BUDGET = new EarthDebrisRules.Budget();

    /** How many of {@code want} pieces of {@code kind} the burst at {@code at} may still send (see {@link EarthDebrisRules.Budget}). */
    static int allow(ServerLevel level, Vec3 at, EarthDebrisRules.Kind kind, int want) {
        return BUDGET.take(level.dimension().location().hashCode(), at.x, at.y, at.z, level.getGameTime(), kind, want);
    }

    /** The two ramps of a flat dust puff: light body, darker rim. */
    private static void puffPair(VfxSpec.Builder b, Vec3 at, float size, int life, float speed) {
        int l = EarthDebrisRules.capLife(life);
        b.emitter(VfxSpec.Emitter.point(at).radius(0.08f).sprite(VfxSprite.DUST.id()).ramp(VfxRamp.DUST_DARK)
                .count(1).lifetime(l).scale(size * 1.2f).speed(speed).turbulence(0f).emissive(0f));
        b.emitter(VfxSpec.Emitter.point(at.add(0, 0.1, 0)).radius(0.08f).sprite(VfxSprite.DUST.id()).ramp(VfxRamp.DUST_LIGHT)
                .count(1).lifetime(l).scale(size).speed(speed).turbulence(0f).emissive(0f));
    }

    /**
     * Flat two-tone dust puffs: up to {@code pairs} (a pair is one puff, a light body over a darker rim) of sprite
     * {@code size}, spread over a disc of {@code spread} blocks round {@code centre}, each living {@code life} ticks
     * (kept inside 10-55). Beige and brown, never grey; the burst budget keeps a whole break to 8 puffs.
     */
    public static void puffs(ServerLevel level, Vec3 centre, int pairs, double spread, float size, int life) {
        int n = allow(level, centre, EarthDebrisRules.Kind.PUFF, pairs);
        if (n <= 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        java.util.Random rnd = new java.util.Random(level.getGameTime() * 31L + Double.hashCode(centre.x) + Double.hashCode(centre.z));
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt((i + 0.5) / n) * spread;
            Vec3 at = centre.add(Math.cos(a) * d, rnd.nextDouble() * 0.15, Math.sin(a) * d);
            puffPair(b, at, size * (0.85f + 0.3f * rnd.nextFloat()), life, 0.02f);
        }
        play(level, centre, b.build());
    }

    /** Up to {@code pairs} flat two-tone puffs evenly spaced on a circle of {@code radius} round {@code centre}. */
    public static void puffRing(ServerLevel level, Vec3 centre, double radius, int pairs, float size, int life) {
        int n = allow(level, centre, EarthDebrisRules.Kind.PUFF, pairs);
        if (n <= 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            puffPair(b, centre.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), size, life, 0.03f);
        }
        play(level, centre, b.build());
    }

    /**
     * Bold rock debris: {@code count} chunks (or slabs, at a bigger {@code scale}) of the ACTUAL block's colour thrown out of
     * {@code at} in a cone about {@code axis}, gone in {@code life} ticks. The burst budget keeps a break to 10.
     */
    public static void chunks(ServerLevel level, Vec3 at, BlockState state, int count, float speed, float scale, int life, Vec3 axis,
                              float coneDeg) {
        if (state.isAir()) return;
        int n = allow(level, at, EarthDebrisRules.Kind.CHUNK, count);
        if (n <= 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        b.emitter(VfxSpec.Emitter.cone(at, axis, coneDeg).sprite(VfxSprite.DEBRIS.id()).count(n).speed(speed)
                .scale(Math.min(8f, scale * 1.5f)).lifetime(life).ramp(rampFor(level, at, state)).emissive(0f));
        play(level, at, b.build());
    }

    /** {@link #chunks(ServerLevel, Vec3, BlockState, int, float, float, int, Vec3, float)} thrown up in a wide fan. */
    public static void chunks(ServerLevel level, Vec3 at, BlockState state, int count, float speed, float scale, int life) {
        chunks(level, at, state, count, speed, scale, life, UP, 65f);
    }

    /**
     * A rock of {@code mass} breaking at {@code at}: 6-10 chunks (a head-size rock) or 3-4 slabs (a boulder or bigger) and the
     * puffs of {@link EarthDebrisRules#puffs}: the one break every earth impact, landing and shatter shares.
     */
    public static void rockBreak(ServerLevel level, Vec3 at, BlockState state, float mass) {
        if (state.isAir()) return;
        chunks(level, at, state, EarthDebrisRules.pieces(mass), 0.24f, EarthDebrisRules.pieceScale(mass),
                EarthDebrisRules.pieceLife(mass));
        puffs(level, at.add(0, 0.1, 0), EarthDebrisRules.puffs(mass), 0.5 + 0.5 * Math.min(2f, mass),
                EarthDebrisRules.puffScale(mass), EarthDebrisRules.puffLife(mass));
    }

    /**
     * Flat dust at the floor under {@code at}: {@code count} is what the call used to send (a few puffs are made of it, pulled down
     * to the floor so none is born on a caster's body), each living {@code lifeTicks} (10-41).
     */
    public static void groundDust(ServerLevel level, Vec3 at, BlockState state, int count, double spread) {
        groundDust(level, at, state, count, spread, EarthDebrisRules.puffLife(0.3f));
    }

    /** {@link #groundDust(ServerLevel, Vec3, BlockState, int, double)} whose puffs live {@code lifeTicks} (kept inside 10-41). */
    public static void groundDust(ServerLevel level, Vec3 at, BlockState state, int count, double spread, int lifeTicks) {
        if (state.isAir()) return;
        double floor = floorY(level, at);
        Vec3 low = new Vec3(at.x, EarthLookMath.dustHeight(at.y, floor), at.z);
        puffs(level, low, EarthDebrisRules.puffsFromLegacy(count), Math.max(0.2, spread), 2.2f, lifeTicks);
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

    // ------------------------------------------------------------------------- wall burst

    /**
     * The one-shot burst of a wall (or any slab) coming out of the floor: 3-8 big flat puffs along the foot (one per two
     * columns), no chips. {@code width} columns wide centred on {@code centre} (the floor level, middle of the foot).
     */
    public static void wallBurst(ServerLevel level, Vec3 centre, Vec3 along, Vec3 out, int width, BlockState state) {
        if (state.isAir()) return;
        int n = Math.max(EarthDebrisRules.PUFFS_MIN, Math.min(EarthDebrisRules.PUFFS_MAX, Math.min(width, 9) / 2 + 2));
        n = allow(level, centre, EarthDebrisRules.Kind.PUFF, n);
        if (n <= 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < n; i++) {
            double k = n == 1 ? 0 : (i - (n - 1) / 2.0) * (Math.min(width, 9) / (double) Math.max(1, n - 1));
            puffPair(b, centre.add(along.scale(k)).add(out.scale(0.55)).add(0, 0.25 + 0.15 * (i % 2), 0), 2.6f, 30, 0.03f);
        }
        play(level, centre, b.build());
    }

    /** A low ring of 5 big flat puffs thrown round {@code centre} (the dome's foot). */
    public static void billowRing(ServerLevel level, Vec3 centre, double radius, BlockState state) {
        if (state.isAir()) return;
        int n = allow(level, centre, EarthDebrisRules.Kind.PUFF, 5);
        if (n <= 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            puffPair(b, centre.add(Math.cos(a) * radius, 0.3, Math.sin(a) * radius), 2.6f, 32, 0.03f);
        }
        play(level, centre, b.build());
    }

    // ------------------------------------------------------------------------- tear-out

    /**
     * Rock torn out of the ground (or a wall): 6-8 chunks thrown up, three flat puffs at the mouth and, out of a floor, a
     * crack in it. {@code mouth} is the middle of the hole's open face; {@code faceUp} says it is a floor.
     */
    public static void tearOut(ServerLevel level, Vec3 mouth, BlockState state, boolean faceUp, float power) {
        if (state.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        VfxSpec.Builder b = VfxSpec.builder();
        chunks(level, mouth, state, EarthDebrisRules.tearOutChunks(p), 0.26f + 0.1f * p, 3.0f, EarthDebrisRules.CHUNK_LIFE,
                faceUp ? UP : UP.scale(0.5), 55f);
        puffs(level, mouth.add(0, 0.1, 0), EarthDebrisRules.PUFFS_MIN + Math.round(p * 2f), 0.5 + 0.3 * p, 2.4f + 0.8f * p, 26);
        if (faceUp) {
            b.decal(mouth.add(0, 0.01, 0), UP, 0.55f + 0.5f * p, DecalKind.CRACK, CRACK_TICKS);
            play(level, mouth, b.build());
        }
    }

    // ------------------------------------------------------------------------- flight

    /** A flying rock's wake: one small flat puff every fourth tick (calls on other ticks do nothing). */
    public static void trail(ServerLevel level, Vec3 centre, Vec3 motion, BlockState state, float power) {
        if (state.isAir() || (level.getGameTime() & 3L) != 0L) return;
        float p = EarthLookMath.clamp01(power);
        VfxSpec.Builder b = VfxSpec.builder();
        puffPair(b, centre, 1.2f + 0.8f * p, 12, 0.01f);
        play(level, centre, b.build());
    }

    // ------------------------------------------------------------------------- impact

    /**
     * A heavy impact at {@code point}: the camera thumps (strength and reach from {@code mass}), the rock breaks ({@link #rockBreak}:
     * 6-10 chunks or 3-4 slabs, 3-8 flat puffs) and, with a {@code normal}, a crack is left on the struck face. {@code normal} null:
     * a hit on a creature (no mark, half the puffs).
     */
    public static void impact(ServerLevel level, Vec3 point, Vec3 normal, BlockState state, float mass) {
        if (state.isAir()) return;
        float m = Math.max(0f, mass);
        Vec3 n = normal == null || normal.lengthSqr() < 1e-9 ? UP : normal.normalize();
        // the show's boulder breaks into slabs; a thrown rock of a block or less into chunks
        int pieces = EarthDebrisRules.pieces(m);
        chunks(level, point, state, pieces, 0.24f, EarthDebrisRules.pieceScale(m), EarthDebrisRules.pieceLife(m), n, 70f);
        // A hit on a creature keeps the target readable: 3 small, short puffs instead of a cloud over it.
        boolean creature = normal == null;
        int puffs = creature ? EarthDebrisRules.PUFFS_MIN : EarthDebrisRules.puffs(m);
        float puffSize = creature ? EarthDebrisRules.CREATURE_PUFF_SCALE : EarthDebrisRules.puffScale(m);
        int puffLife = creature ? Math.min(EarthDebrisRules.puffLife(m), EarthDebrisRules.CREATURE_PUFF_LIFE) : EarthDebrisRules.puffLife(m);
        puffs(level, point.add(n.scale(0.2)), puffs, (creature ? 0.35 : 0.5) + 0.5 * Math.min(2f, m), puffSize, puffLife);
        VfxSpec.Builder b = VfxSpec.builder();
        if (m >= MIN_SHAKE_MASS) b.shake(point, EarthLookMath.shakeStrength(m), EarthLookMath.shakeRadius(m));
        if (normal != null) {
            b.decal(point.add(n.scale(0.01)), n, 0.4f + 0.5f * Math.min(1f, m), DecalKind.CRACK, CRACK_TICKS);
        }
        play(level, point, b.build());
    }

    /** Only the camera thump of a rock of {@code mass} breaking at {@code point} (no debris). */
    public static void thump(ServerLevel level, Vec3 point, float mass) {
        if (mass < MIN_SHAKE_MASS) return;
        play(level, point, VfxSpec.builder().shake(point, EarthLookMath.shakeStrength(mass), EarthLookMath.shakeRadius(mass)).build());
    }

    // ------------------------------------------------------------------------- stomp

    /** A stamp or slam at the feet: a thump, a ring of 3-6 big flat puffs, a few chunks, a crack. {@code power} 0..1. */
    public static void stomp(ServerLevel level, Vec3 feet, BlockState ground, float power) {
        stomp(level, feet, ground, power, 26);
    }

    /** {@link #stomp(ServerLevel, Vec3, BlockState, float)} whose puffs live {@code lifeTicks} (kept inside 10-41). */
    public static void stomp(ServerLevel level, Vec3 feet, BlockState ground, float power, int lifeTicks) {
        if (ground.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        int n = allow(level, feet, EarthDebrisRules.Kind.PUFF, EarthDebrisRules.PUFFS_MIN + Math.round(3f * p));
        VfxRamp ramp = rampFor(level, feet, ground);
        VfxSpec.Builder b = VfxSpec.builder();
        double r = 0.7 + 0.5 * p;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / Math.max(1, n) + 0.5;
            puffPair(b, feet.add(Math.cos(a) * r, 0.25, Math.sin(a) * r), 2.4f + 0.8f * p, lifeTicks, 0.03f);
        }
        int c = allow(level, feet, EarthDebrisRules.Kind.CHUNK, EarthDebrisRules.CHUNKS_MIN);
        if (c > 0) b.emitter(VfxSpec.Emitter.cone(feet.add(0, 0.1, 0), UP, 70f).sprite(VfxSprite.DEBRIS.id()).count(c)
                .speed(0.2f + 0.1f * p).scale(3.0f).lifetime(EarthDebrisRules.CHUNK_LIFE).ramp(ramp).emissive(0f));
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.06, 0)).axis(UP).radius(1.3f + 1.2f * p)
                .length(0.4f).lifetime(8).ramp(ramp).intensity(0.7f));
        b.shake(feet, EarthLookMath.stompShake(p), 6f + 8f * p, VfxSpec.ShakeKind.LANDING);
        b.decal(feet.add(0, 0.01, 0), UP, 0.6f + 0.5f * p, DecalKind.CRACK, CRACK_TICKS);
        play(level, feet, b.build());
    }

    /** The meteor landing: a flat shockwave ring, 8 chunks and 5 big flat puffs at foot height; a hard camera shake. */
    public static void meteorLand(ServerLevel level, Vec3 feet, BlockState ground, float power) {
        if (ground.isAir()) return;
        float p = EarthLookMath.clamp01(power);
        VfxRamp ramp = rampFor(level, feet, ground);
        VfxSpec.Builder b = VfxSpec.builder();
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, feet.add(0, 0.06, 0)).axis(UP).radius(2.6f + 1.4f * p)
                .length(0.3f).lifetime(8).ramp(ramp).intensity(0.9f));
        b.shake(feet, 0.55f + 0.3f * p, 14f, VfxSpec.ShakeKind.LANDING);
        play(level, feet, b.build());
        chunks(level, feet.add(0, 0.2, 0), ground, 8, 0.3f + 0.1f * p, 3.2f, EarthDebrisRules.CHUNK_LIFE);
        puffs(level, feet.add(0, 0.1, 0), 5, 1.4, 2.8f, 24);
    }

    // ------------------------------------------------------------------------- dust cloud

    /**
     * A soft billowing dust puff: {@code count} big flat two-tone puffs (beige and brown, up to 8) spread through a sphere of
     * {@code radius} at {@code centre}, each living 40 ticks. Used by the deliberate clouds, so it may be bigger than a break's.
     */
    public static void cloud(ServerLevel level, Vec3 centre, BlockState state, float radius, int count) {
        if (state.isAir()) return;
        java.util.Random rnd = new java.util.Random(level.getGameTime() * 17L + Double.hashCode(centre.y));
        VfxSpec.Builder b = VfxSpec.builder();
        int n = Math.max(EarthDebrisRules.PUFFS_MIN, Math.min(EarthDebrisRules.PUFFS_MAX, count));
        for (int i = 0; i < n; i++) {
            Vec3 at = centre.add((rnd.nextDouble() - 0.5) * 2 * radius, (rnd.nextDouble() - 0.5) * radius,
                    (rnd.nextDouble() - 0.5) * 2 * radius);
            puffPair(b, at, 2.6f, 36, 0.02f);
        }
        play(level, centre, b.build());
    }

    /**
     * The standing cloud for ONE tick: up to {@code points} big flat two-tone puffs dropped at random places through a cylinder of
     * {@code radius} and {@code height} standing on {@code foot} (denser low down). Call it every few ticks while the cloud stands.
     */
    public static void cloudBody(ServerLevel level, Vec3 foot, BlockState state, double radius, double height,
                                 int points, java.util.Random rnd) {
        if (state.isAir()) return;
        VfxSpec.Builder b = VfxSpec.builder();
        int n = Math.max(1, Math.min(points, 5));
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(rnd.nextDouble()) * radius;
            double y = Math.pow(rnd.nextDouble(), 1.3) * height;
            puffPair(b, foot.add(Math.cos(a) * d, 0.4 + y, Math.sin(a) * d), 3.0f, 30, 0.012f);
        }
        play(level, foot, b.build());
    }

    /** A cloud billowing up out of shaken ground: 6 big flat two-tone puffs round {@code foot}, a few chunks. */
    public static void billow(ServerLevel level, Vec3 foot, BlockState state, float radius) {
        if (state.isAir()) return;
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2.0 * i / 6;
            double r = i % 2 == 0 ? radius * 0.55 : radius * 0.2;
            puffPair(b, foot.add(Math.cos(a) * r, 0.35 + 0.35 * (i % 2), Math.sin(a) * r), 3.0f, 38, 0.03f);
        }
        b.shake(foot, 0.14f, 8f);
        play(level, foot, b.build());
        chunks(level, foot.add(0, 0.2, 0), state, 6, 0.25f, 3.0f, EarthDebrisRules.CHUNK_LIFE, UP, 60f);
    }

    /**
     * One tick of a low rolling dust wall (show: a waist-high wall of dust rolls over the target): on every other tick up to
     * 3 big flat two-tone puffs across a band {@link EarthFistsRules#WALL_WIDTH} wide and {@link EarthFistsRules#WALL_HEIGHT}
     * high standing on {@code foot} and facing along the horizontal unit direction {@code (dx, dz)}. Call it every tick while the wall rolls.
     */
    public static void dustWall(ServerLevel level, Vec3 foot, double dx, double dz, BlockState state,
                                java.util.Random rnd) {
        if (state.isAir() || (level.getGameTime() & 1L) != 0L) return;
        VfxSpec.Builder b = VfxSpec.builder();
        double sx = -dz, sz = dx;
        for (int i = 0; i < 2; i++) {
            double side = (i - 0.5) * (EarthFistsRules.WALL_WIDTH / 2.0) + (rnd.nextDouble() - 0.5) * 0.6;
            double up = 0.3 + rnd.nextDouble() * (EarthFistsRules.WALL_HEIGHT - 0.6);
            double back = (rnd.nextDouble() - 0.4) * EarthFistsRules.WALL_DEPTH;
            puffPair(b, foot.add(sx * side + dx * back, up, sz * side + dz * back), 2.2f, 13, 0.01f);
        }
        play(level, foot, b.build());
    }

    /** Dust at the foot of a rising rock: three big flat puffs at its base (calls on odd ticks do nothing). */
    public static void dustJets(ServerLevel level, Vec3 base, BlockState state, float half) {
        if (state.isAir()) return;
        puffs(level, base.add(0, 0.2, 0), 2, half + 0.3, 2.2f, 20);
    }

    /**
     * A tall pale plume billowing up out of a landing (the show's boulder drop): 4-8 big flat two-tone puffs stacked from the foot up to
     * {@code height}, {@code radius} wide, {@code amount} times as many (a smaller burst: under 1).
     */
    public static void plume(ServerLevel level, Vec3 foot, float radius, float height) {
        plume(level, foot, radius, height, 1f);
    }

    /** {@link #plume(ServerLevel, Vec3, float, float)} with {@code amount} times the puffs. */
    public static void plume(ServerLevel level, Vec3 foot, float radius, float height, float amount) {
        int n = allow(level, foot, EarthDebrisRules.Kind.PUFF,
                Math.max(EarthDebrisRules.PUFFS_MIN, Math.min(EarthDebrisRules.PUFFS_MAX, Math.round(8 * amount))));
        if (n <= 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0 : i / (double) (n - 1);
            double a = i * 2.4;
            double r = radius * (0.9 - 0.6 * t);
            puffPair(b, foot.add(Math.cos(a) * r, 0.3 + t * height, Math.sin(a) * r), 2.4f + 1.2f * (float) (1 - t), 38, 0.025f);
        }
        play(level, foot, b.build());
    }

    // ------------------------------------------------------------------------- swirl

    /**
     * Dust circling {@code centre} at {@code radius} (a storm, a whirl): 4 big flat two-tone puffs at {@code phase} radians round the ring
     * (turn it a little every call) and a dust-coloured RING mesh. {@code height} is how tall the band stands.
     */
    public static void swirl(ServerLevel level, Vec3 centre, BlockState state, float radius, float height,
                             double phase, boolean withMesh) {
        if (state.isAir()) return;
        VfxRamp ramp = rampFor(level, centre, state);
        VfxSpec.Builder b = VfxSpec.builder();
        for (int i = 0; i < 4; i++) {
            double a = phase + i * (Math.PI * 2.0 / 4);
            puffPair(b, centre.add(Math.cos(a) * radius, height * ((i * 0.37) % 1.0), Math.sin(a) * radius), 2.6f, 16, 0.02f);
        }
        if (withMesh) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.RING, centre).axis(UP).radius(radius).length(height).spin(0.6f)
                    .lifetime(12).ramp(ramp).intensity(0.9f));
        }
        play(level, centre, b.build());
    }
}
