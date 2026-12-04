package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.StompPlate;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.vfx.VfxSprite;
import com.avatarbending.core.earth.EarthDebrisRules;
import com.avatarbending.world.earth.EarthLook;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle, construct and VFX-toolkit call Earthquake Stomp (#5) makes, in ONE class so the
 * ability's rules never touch a renderer (P-14: the actual block's vanilla crumbs and dust; the
 * rock itself is block-model constructs and real blocks).
 *
 * <p>Intent (earth spec 5, spec 8): the stomp is felt more than seen - a ground wave of rock
 * hopping out from the heel in rings with a dust ring riding each, a strong camera jolt, a
 * toolkit dust shockwave and a dark stamp on the floor. The fissure is a seam racing out along a
 * line: grit and a puff at each opened cell, cracks of grit racing ahead of it, ground thrown to
 * both sides. The earth bomb is a rock torn out of the floor, a trail of grit, then a blast ring,
 * a crater of thrown earth and a heavy jolt. While the key is held the ground trembles around the
 * planted foot and hairline cracks creep out of it.
 */
final class EarthquakeStompVfx {
    /** Phantom rock hops spawned by one stomp, at the most (each is a small entity for ~10 ticks). */
    static final int MAX_HOPS = 40;
    private static final int[] RING_POINTS = {6, 9, 12, 14};

    private EarthquakeStompVfx() {}

    // ------------------------------------------------------------------ the stomp (tap)

    /** The foot comes down: a stamp of grit at the heel and a bite out of the floor under it. */
    static void heel(ServerLevel level, Vec3 centre, BlockState ground, boolean hammer) {
        // fight feel 1.7: 4 bold chunks (6 for the hammer) and 3 big flat puffs round the heel
        EarthLook.chunks(level, centre.add(0, 0.15, 0), ground, hammer ? 6 : 4, 0.28f, 3.0f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffRing(level, centre.add(0, 0.25, 0), hammer ? 0.9 : 0.8, 3, 2.4f, 28);
    }

    /**
     * The ground wave: rings of rock hop out of the floor from the centre, nearest first, with a
     * dust ring riding each - the ripple moves out at about 1.5 blocks per tick. The hopping rock
     * is phantom (a visual only: no world edit, nothing dropped) and only comes off bendable
     * ground; other ground just throws dust.
     */
    static void ripple(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 centre, double radius,
                       BlockState fallback) {
        ripple(level, owner, abilityId, centre, radius, fallback, MAX_HOPS);
    }

    static void ripple(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 centre, double radius,
                       BlockState fallback, int maxHops) {
        int rings = radius > 6.5 ? 4 : 3;
        int[] budget = {maxHops};
        for (int k = 1; k <= rings; k++) {
            final int ring = k;
            final double r = Math.max(1.2, radius * k / rings * 0.96);
            int delay = (int) Math.round(r / 1.5);
            Runnable task = () -> {
                if (owner.isRemoved()) return;
                int points = RING_POINTS[Math.min(ring - 1, RING_POINTS.length - 1)];
                EarthLook.puffRing(level, centre.add(0, 0.25, 0), r, 2, 2.4f, 24);
                for (int j = 0; j < points; j++) {
                    double a = Math.PI * 2.0 * j / points + ring * 0.55;
                    double x = centre.x + Math.cos(a) * r;
                    double z = centre.z + Math.sin(a) * r;
                    BlockPos g = EarthTargets.groundBelow(level, BlockPos.containing(x, centre.y + 1.5, z), 4);
                    if (g == null) continue;
                    BlockState state = level.getBlockState(g);
                    Vec3 surface = new Vec3(x, g.getY() + 1.0, z);
                    if (budget[0] <= 0 || !EarthTargets.bendableAt(level, g)) continue;
                    budget[0]--;
                    EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                                    surface.subtract(0, 0.2, 0), state, abilityId, 30)
                            .phantom()
                            .scaled(0.5f - 0.04f * ring)
                            .rise(5, 0.0, Direction.UP, 0.95 - 0.12 * ring);
                }
            };
            if (delay <= 0) task.run(); else EarthScheduler.schedule(level, delay, task);
        }
    }

    /** One step of the dust line running along the floor to a target: chips and dust, a low lump every other step. */
    static void lineStep(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 top, BlockState ground,
                         boolean lump) {
        if (lump) {
            EarthLook.puffs(level, top.add(0, 0.2, 0), 1, 0.2, 1.8f, 18);
            EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner, top.add(0, -0.35, 0), ground,
                            abilityId, 4)
                    .phantom().drawScale(0.45f).rise(4, 0, Direction.UP, 0.0);
        }
    }

    /**
     * The floor plate under a target tips up into a ramp: a 3x3 slab of the floor (a visual only) tipped
     * {@link StompPlate#PITCH_DEG} degrees, its high edge away from the caster, held a moment, then settled
     * back and crumbled.
     */
    static void plate(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 floorCentre, Vec3 heading,
                      BlockState ground) {
        float yaw = (float) Math.toDegrees(Math.atan2(heading.x, heading.z));
        int life = StompPlate.TIP_TICKS + StompPlate.HOLD_TICKS + 12;
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                floorCentre, ground, abilityId, life + 10);
        rock.phantom().drawScale((float) StompPlate.SIZE, (float) StompPlate.THICKNESS, (float) StompPlate.SIZE);
        rock.rise(life + 8, 0, Direction.UP, 0.0);
        double half = rock.getBbHeight() / 2.0;
        EarthLook.chunks(level, floorCentre.add(0, 0.2, 0), ground, 3, 0.2f, 3.0f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffs(level, floorCentre.add(0, 0.25, 0), 3, 1.1, 2.4f, 26);
        for (int k = 0; k <= StompPlate.TIP_TICKS; k++) {
            final int tick = k;
            Runnable r = () -> pose(rock, floorCentre, yaw, StompPlate.pitchAt(tick), half);
            if (k == 0) r.run(); else EarthScheduler.schedule(level, k, r);
        }
        int settle = StompPlate.TIP_TICKS + StompPlate.HOLD_TICKS;
        for (int k = 1; k <= 3; k++) {
            final double pitch = StompPlate.PITCH_DEG * (1.0 - k / 3.0);
            EarthScheduler.schedule(level, settle + k, () -> pose(rock, floorCentre, yaw, pitch, half));
        }
        EarthScheduler.schedule(level, StompPlate.TIP_TICKS - 1, () -> {
            Vec3 edge = floorCentre.add(heading.scale(1.4)).add(0, 0.9, 0);
            EarthLook.chunks(level, edge, ground, 4, 0.3f, 3.0f, EarthDebrisRules.CHUNK_LIFE);
        });
        EarthScheduler.schedule(level, settle + 4, rock::crumble);
    }

    private static void pose(EarthBlockConstruct rock, Vec3 floorCentre, float yaw, double pitchDeg, double halfBox) {
        if (rock.isRemoved()) return;
        // Pitch is negative: the far edge (toward the heading) swings up.
        rock.lean(yaw, (float) -pitchDeg);
        rock.setPos(floorCentre.x, floorCentre.y + StompPlate.centreHeight(pitchDeg) - halfBox, floorCentre.z);
    }

    /** Someone thrown off balance by the quake: grit kicked up off their feet. */
    static void thrown(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthLook.chunks(level, feet.add(0, 0.1, 0), ground, 2, 0.2f, 2.8f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffs(level, feet.add(0, 0.2, 0), 1, 0.3, 1.8f, 18);
    }

    /**
     * VFX toolkit, the stomp's impact: a camera jolt for everyone near, a dust shockwave ring
     * racing out along the floor and a dark stamp on the floor under the heel. Sent on a later
     * tick than the cast (the beat of the clip), so it never restarts the release clip.
     */
    static void quake(ServerPlayer owner, String abilityId, Vec3 centre, double radius, float release, boolean hammer) {
        float shake = Math.min(0.7f, (hammer ? 0.46f : 0.36f) * (0.8f + 0.2f * release));
        VfxSpec.Builder b = VfxSpec.builder()
                .shake(centre, shake, (float) Math.min(40.0, 14.0 + radius * 2.0), VfxSpec.ShakeKind.EARTHQUAKE)
                .decal(centre.add(0, 0.02, 0), new Vec3(0, 1, 0), hammer ? 1.5f : 1.2f, DecalKind.CRACK, 120);
        emit(owner, abilityId, b.build());
        EarthLook.puffRing(owner.serverLevel(), centre.add(0, 0.25, 0), 1.6, 3, 2.6f, 26);
    }

    /** A hammer head driven into the dirt: the heavy burst at the strike point. */
    static void hammerStrike(ServerLevel level, Vec3 at, BlockState ground) {
        EarthLook.chunks(level, at.add(0, 0.2, 0), ground, 8, 0.34f, 3.2f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffRing(level, at.add(0, 0.25, 0), 0.8, 4, 2.8f, 30);
    }

    // ------------------------------------------------------------------ the fissure (hold)

    /**
     * One opened cell of the fissure: a plume where the seam opens, grit thrown to both sides, and
     * cracks of grit racing ahead of it along the line.
     */
    static void fissureStep(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 cellTop, Vec3 heading,
                            BlockState state, boolean opened, int index) {
        Vec3 side = new Vec3(-heading.z, 0, heading.x);
        // one step of the seam: 3 chunks and 1 flat puff where it opens (nothing on a cell that stays shut)
        if (opened) {
            EarthLook.chunks(level, cellTop.add(0, 0.2, 0), state, 3, 0.26f, 3.0f, EarthDebrisRules.CHUNK_LIFE);
            EarthLook.puffs(level, cellTop.add(0, 0.2, 0), 1, 0.4, 2.4f, 24);
        } else {
            return;
        }
        VfxSpec.Builder b = VfxSpec.builder();
        double jitter = (index % 3 - 1) * 0.15;
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 beside = cellTop.add(side.scale(sgn * (1.0 + jitter)));
            BlockPos g = EarthTargets.groundBelow(level, BlockPos.containing(beside.x, cellTop.y + 0.5, beside.z), 2);
            if (g == null || g.getY() + 1.0 < cellTop.y - 0.01 || g.getY() + 1.0 > cellTop.y + 0.01) continue;
            b.decal(new Vec3(beside.x, g.getY() + 1.0, beside.z), new Vec3(0, 1, 0), 0.55f, DecalKind.CRACK, 240);
        }
        emit(owner, abilityId, b.build());
    }

    /** The stomp that opens a fissure: the heel strikes and a crack runs out of it before the seam follows. */
    static void fissureStart(ServerLevel level, Vec3 feet, Vec3 heading, BlockState ground, double length) {
        heel(level, feet, ground, false);
    }

    /** The fissure's end: a last heave of grit and a small camera jolt for the line. */
    static void fissureEnd(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 cellTop, BlockState state) {
        EarthLook.chunks(level, cellTop.add(0, 0.3, 0), state, 4, 0.26f, 3.0f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffs(level, cellTop.add(0, 0.25, 0), 3, 0.7, 2.6f, 28);
        emit(owner, abilityId, VfxSpec.builder().shake(cellTop, 0.2f, 14f, VfxSpec.ShakeKind.EARTHQUAKE).build());
    }

    // ------------------------------------------------------------------ hold feedback

    /**
     * Hold feedback: the ground trembles around the planted foot (dust shaken loose, a ring every
     * few ticks), hairline cracks of grit creep out of the heel in four directions and lengthen
     * with the hold, and once it is long enough to be a fissure a crack line points at the aim.
     */
    static void charging(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 feet, Vec3 aim, double reach,
                         BlockState ground, int ticks) {
        // the ground trembles: one small flat puff at the heel every sixth tick; the hairline cracks are the decal and the shake
        if (ticks % 6 == 0) {
            double a = ticks * 2.1;
            EarthLook.puffs(level, feet.add(Mth.cos((float) a) * 0.7, 0.05, Mth.sin((float) a) * 0.7), 1, 0.2, 1.6f, 16);
        }
        if (ticks % 10 == 0) {
            float strength = Math.min(0.1f, 0.03f + ticks * 0.0012f);
            emit(owner, abilityId, VfxSpec.builder().shake(feet, strength, 8f).build());
        }
    }

    // ------------------------------------------------------------------ earth bomb (R)

    /** The rock is torn out of the floor: crumble and a dust ring at the hole. */
    static void bombTearOut(ServerLevel level, Vec3 mouth, BlockState state) {
        EarthLook.chunks(level, mouth.add(0, 0.4, 0), state, 6, 0.26f, 3.0f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffs(level, mouth.add(0, 0.3, 0), 3, 0.6, 2.4f, 26);
    }

    /** The rock hangs levitated over the bender: grit shaken off it. */
    static void bombHover(ServerLevel level, Vec3 at, BlockState state) {
        // the rock hangs levitated: nothing falls off it (the hover is a held beat, not a spray of grit)
    }

    /**
     * The bomb is driven into the ground: the blast ring, a throw of earth from the crater, a
     * heavy camera jolt and a big dark stamp (the toolkit's decal) around the crater.
     */
    static void bombSlam(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 centre, float radius,
                         BlockState ground) {
        // the show's boulder lands and splits into about 4 big slabs, with a low pale carpet and a rising plume
        EarthLook.chunks(level, centre.add(0, 0.5, 0), ground, EarthDebrisRules.SLABS_MAX, 0.3f, 5.5f, EarthDebrisRules.SLAB_LIFE);
        EarthLook.plume(level, centre, 1.5f, 3.0f, 0.75f);
        VfxSpec.Builder b = VfxSpec.builder()
                .shake(centre, Math.min(0.8f, 0.5f + 0.06f * radius), 24f, VfxSpec.ShakeKind.EXPLOSION)
                .decal(centre.add(0, 0.02, 0), new Vec3(0, 1, 0), Math.min(4f, radius + 0.5f), DecalKind.CRACK, 200);
        emit(owner, abilityId, b.build());
    }

    // ------------------------------------------------------------------ shared

    /** A full-Jing release: the ground answers with a wide dust ring around the bender. */
    static void jingRelease(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthLook.puffRing(level, feet.add(0, 0.25, 0), 2.0, 4, 2.6f, 28);
    }

    /** Nothing to dig or lift: a little dust, nothing more. */
    static void fizzle(ServerLevel level, Vec3 at, BlockState ground) {
        EarthLook.puffs(level, at.add(0, 0.1, 0), 1, 0.3, 1.8f, 16);
    }

    /** VFX toolkit: plays {@code spec} to everyone who can see the caster. */
    private static void emit(ServerPlayer owner, String abilityId, VfxSpec spec) {
        new ServerVfxEmitter(owner, new ResourceLocation(abilityId)).play(spec);
    }

    /** Chunks thrown in one direction: {@code count} (old) becomes a few bold chunks. */
    static void thrown(ServerLevel level, Vec3 at, Vec3 dir, BlockState state, int count, double speed) {
        if (state.isAir()) return;
        Vec3 axis = dir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : dir.normalize().add(0, 0.6, 0);
        EarthLook.chunks(level, at, state, EarthDebrisRules.chunksFromLegacy(count), (float) Math.min(0.35, speed), 2.8f,
                EarthDebrisRules.CHUNK_LIFE, axis, 40f);
    }
}
