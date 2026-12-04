package com.avatarbending.ability.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.core.earth.EarthLookMath;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Every particle Rock Column (#2) emits, in ONE class so a later VFX toolkit can re-skin it here
 * without touching the ability's rules (P-14: the actual block's vanilla crumbs and dust only).
 *
 * <p>Intent (earth spec 2: "the rock really comes out of the ground"): before the column the
 * ground under the target trembles and cracks; when it pushes up, the floor tears - a burst of
 * grit and a dust ring around the base, debris flaking off its sides as it rises; when it stands,
 * a heavier ring and a plume. The rut stream throws a furrow of grit along its line, a puff at
 * every protrusion. Ground shift is a shove of dust and grit thrown sideways with the ground.
 * While the key is held, dust trembles at the feet and a crack line creeps toward the aim.
 */
final class RockColumnVfx {
    private RockColumnVfx() {}

    /** The ground (or wall) about to give: crumbs shaken loose and a faint crack ring. */
    static void tremor(ServerLevel level, Vec3 mouth, BlockState state, Direction face) {
        EarthParticles.crumble(level, mouth, state, 6);
        if (face == Direction.UP) {
            EarthParticles.ring(level, mouth.add(0, 0.02, 0), state, 0.7, 6);
        } else {
            EarthParticles.chips(level, mouth, state, 6, 0.12);
        }
    }

    /** The rock starts to push out: the tear-out crumble and a dust ring at the base. */
    static void tearOut(ServerLevel level, Vec3 mouth, BlockState state, Direction face) {
        EarthParticles.crumble(level, mouth, state, 18);
        EarthParticles.dust(level, mouth, state, 10, 0.6);
        if (face == Direction.UP) {
            EarthParticles.ring(level, mouth.add(0, 0.05, 0), state, 1.0, 12);
        } else {
            EarthParticles.chips(level, mouth, state, 12, 0.25);
        }
    }

    /** Each tick of the rise: debris flaking off the column's sides, dust rolling at its foot. */
    static void rising(ServerLevel level, Vec3 mouth, BlockState state, Direction face, double raised) {
        Vec3 n = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 flank = mouth.add(n.scale(Math.max(0.3, raised * 0.6)));
        EarthParticles.chips(level, flank, state, 6, 0.22);
        EarthParticles.dust(level, mouth, state, 4, 0.55);
    }

    /** The column stands: a wide dust ring at its base and a plume of grit off the top. */
    static void erupted(ServerLevel level, Vec3 base, BlockState state, Direction face, int height) {
        if (height <= 0) {
            EarthParticles.crumble(level, base, state, 10);
            return;
        }
        Vec3 n = Vec3.atLowerCornerOf(face.getNormal());
        if (face == Direction.UP) {
            EarthParticles.ring(level, base.add(0, 0.05, 0), state, 1.3, 16);
            EarthParticles.ring(level, base.add(0, 0.1, 0), state, 2.1, 16);
            EarthParticles.dust(level, base.add(0, 0.2, 0), state, 16, 1.0);
        } else {
            EarthParticles.dust(level, base, state, 12, 0.7);
        }
        Vec3 top = base.add(n.scale(height));
        EarthParticles.chips(level, top, state, 16, 0.3);
        EarthParticles.dust(level, top, state, 10, 0.5);
        for (int k = 1; k < height; k++) {
            EarthParticles.crumble(level, base.add(n.scale(k)), state, 4);
        }
    }

    /** Someone the rock met: chips off the blow and a puff of dust. */
    static void struck(ServerLevel level, Vec3 at, BlockState state) {
        EarthParticles.chips(level, at, state, 12, 0.25);
        EarthParticles.dust(level, at, state, 5, 0.3);
    }

    /** A chute loading pad (or another pulse receiver) took the column as a pulse. */
    static void pulse(ServerLevel level, BlockPos pos, BlockState state, Direction face) {
        Vec3 mouth = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.55));
        EarthParticles.chips(level, mouth, state, 10, 0.2);
        EarthParticles.dust(level, mouth, state, 6, 0.4);
    }

    /**
     * One step of the rut stream: a puff where the protrusion pushes up and a furrow of grit
     * torn along the line back to the previous step.
     */
    static void rut(ServerLevel level, Vec3 mouth, BlockState state, @Nullable Vec3 previous, boolean raised) {
        EarthParticles.crumble(level, mouth.add(0, raised ? 0.6 : 0.1, 0), state, raised ? 10 : 5);
        EarthParticles.dust(level, mouth.add(0, 0.2, 0), state, 6, 0.45);
        if (previous != null) {
            for (int i = 1; i <= 3; i++) {
                Vec3 p = previous.lerp(mouth, i / 4.0);
                EarthParticles.chips(level, p.add(0, 0.05, 0), state, 3, 0.12);
            }
        }
    }

    /** Height the rut stream's raised rocks stand above the floor (blocks). */
    static final double RUT_ROCK_HEIGHT = 0.7;
    /** Ticks a raised rut rock stands before it sinks back (about a second). */
    static final int RUT_STAND_TICKS = 18;

    /**
     * The head of the rut stream at one cell: a knee-high spray of chips thrown up and along the line, a
     * low dust bank, a scar on the ground that stays, and (on a raised cell) a rock that pushes up out of
     * the floor, stands about a second and sinks back. The rocks are visuals only; no block is left standing.
     */
    static void rutHead(ServerLevel level, ServerPlayer owner, String abilityId, Vec3 mouth, Vec3 heading,
                        @Nullable Vec3 previous, BlockState state, boolean raised, boolean bendable) {
        EarthParticles.chips(level, mouth.add(0, 0.35, 0), state, raised ? 14 : 9, 0.3);
        EarthParticles.crumble(level, mouth.add(0, 0.5, 0), state, raised ? 10 : 5);
        EarthParticles.dust(level, mouth.add(0, 0.2, 0), state, 4, 0.4);
        if (previous != null) {
            for (int i = 1; i <= 3; i++) {
                Vec3 p = previous.lerp(mouth, i / 4.0);
                EarthParticles.chips(level, p.add(0, 0.15, 0), state, 3, 0.15);
            }
        }
        VfxSpec.Builder b = VfxSpec.builder()
                .decal(mouth.add(0, 0.02, 0), new Vec3(0, 1, 0), 1.5f, DecalKind.CRACK, 400)
                .decal(mouth.add(heading.scale(0.5)).add(0, 0.02, 0), new Vec3(0, 1, 0), 1.2f, DecalKind.CRACK, 400);
        emit(owner, abilityId, b.build());
        if (!bendable) return;
        if (!raised) {
            EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner, mouth.add(0, -0.45, 0), state,
                            abilityId, 5)
                    .phantom().drawScale(0.4f).rise(5, 0, Direction.UP, 0.0);
            return;
        }
        EarthBlockConstruct rock = EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                mouth.add(0, -0.95, 0), state, abilityId, RUT_STAND_TICKS + 12);
        rock.phantom().drawScale(0.8f).rise(RUT_STAND_TICKS + 10, 0, Direction.UP, 0.0);
        double hidden = rock.getY();
        double out = mouth.y + RUT_ROCK_HEIGHT - 0.8;
        for (int t = 1; t <= 2; t++) {
            final double f = t / 2.0;
            EarthScheduler.schedule(level, t, () -> {
                if (!rock.isRemoved()) rock.setPos(mouth.x, hidden + (out - hidden) * f, mouth.z);
            });
        }
        for (int t = 1; t <= 3; t++) {
            final double f = 1.0 - t / 3.0;
            EarthScheduler.schedule(level, RUT_STAND_TICKS + t, () -> {
                if (!rock.isRemoved()) rock.setPos(mouth.x, hidden + (out - hidden) * f, mouth.z);
            });
        }
        EarthScheduler.schedule(level, RUT_STAND_TICKS + 4, () -> {
            if (rock.isRemoved()) return;
            EarthParticles.dust(level, mouth.add(0, 0.1, 0), state, 3, 0.35);
            rock.discard();
        });
    }

    private static void emit(ServerPlayer owner, String abilityId, VfxSpec spec) {
        new ServerVfxEmitter(owner, new ResourceLocation(abilityId)).play(spec);
    }

    /** Hold feedback: dust trembling at the feet, a crack line creeping out toward the aim. */
    static void charging(ServerLevel level, Vec3 feet, Vec3 dir, double reach, BlockState ground, int ticks) {
        if ((ticks & 1) == 0) {
            double a = ticks * 2.4;
            Vec3 jitter = new Vec3(Mth.cos((float) a) * 0.6, 0.05, Mth.sin((float) a) * 0.6);
            EarthParticles.dust(level, feet.add(jitter), ground, 3, 0.3);
        }
        if (ticks % 3 == 0) {
            // the crack line: grit jumping out of the ground all along it, a spray at its creeping tip
            for (double d = 1.5; d <= reach; d += 1.0) {
                Vec3 p = feet.add(dir.scale(d)).add(0, 0.08, 0);
                EarthParticles.chips(level, p, ground, 2, 0.08);
                EarthParticles.dust(level, p, ground, 1, 0.15);
            }
            Vec3 tip = feet.add(dir.scale(reach)).add(0, 0.15, 0);
            EarthParticles.crumble(level, tip, ground, 6);
            EarthParticles.dust(level, tip, ground, 3, 0.25);
        }
        if (ticks % 8 == 0) {
            EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.0, 10);
        }
    }

    /** Ground shift's palm sweep: grit kicked out from the feet toward the side. */
    static void sweep(ServerLevel level, Vec3 feet, Vec3 side, BlockState ground) {
        thrown(level, feet.add(0, 0.15, 0), side, ground, 10, 0.35);
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 6, 0.6);
    }

    /** One cell of ground sliding sideways: a shove of dust and grit in the slide's direction. */
    static void shift(ServerLevel level, Vec3 top, Vec3 side, BlockState state, boolean moved) {
        thrown(level, top.add(0, 0.1, 0), side, state, moved ? 8 : 4, 0.3);
        EarthParticles.dust(level, top.add(side.scale(0.6)), state, moved ? 6 : 3, 0.5);
        if (moved) EarthParticles.crumble(level, top.add(side.scale(1.0)).add(0, 0.5, 0), state, 6);
    }

    /**
     * The skid line of a loose block gliding sideways: low dust laid along its trailing edge
     * ({@link EarthLookMath#skidLine}), kept at ankle height so it reads as ground dragging, not a wall.
     */
    static void skidLine(ServerLevel level, Vec3 base, Vec3 side, BlockState state) {
        double ex = base.x - side.x * 0.5, ez = base.z - side.z * 0.5;
        double fx = side.z, fz = -side.x; // along the edge
        for (double[] p : EarthLookMath.skidLine(ex - fx * 0.5, ez - fz * 0.5, ex + fx * 0.5, ez + fz * 0.5, 1)) {
            EarthParticles.dust(level, new Vec3(p[0], EarthLookMath.dustHeight(base.y + 1.1, base.y + 1.0), p[1]), state, 1, 0.08);
        }
    }

    /**
     * The dark seam on the trailing edge of a sliding plate: the shadowed gap where the plate has left its
     * cell, a line of near-black specks laid at the surface along the cell's trailing edge.
     */
    static void seam(ServerLevel level, Vec3 base, Vec3 side) {
        double ex = base.x - side.x * 0.5, ez = base.z - side.z * 0.5;
        double fx = side.z, fz = -side.x;
        net.minecraft.core.particles.DustParticleOptions dark =
                new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.05f, 0.04f, 0.04f), 1.3f);
        for (int i = 0; i <= 4; i++) {
            double t = i / 4.0 - 0.5;
            level.sendParticles(dark, ex + fx * t, base.y + 1.02, ez + fz * t, 1, 0.02, 0.0, 0.02, 0.0);
        }
    }

    /** A creature thrown by the sliding ground: dust trailing off its feet. */
    static void shoved(ServerLevel level, Vec3 feet, Vec3 side, BlockState ground) {
        thrown(level, feet.add(0, 0.2, 0), side, ground, 8, 0.4);
    }

    /** Nothing to raise: a little dust at the spot, nothing more. */
    static void fizzle(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.dust(level, at.add(0, 0.1, 0), ground, 4, 0.3);
    }

    /** A release at full Jing: the ground answers - a wide dust ring around the bender. */
    static void jingRelease(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 2.0, 16);
    }

    /**
     * VFX toolkit: a camera jolt for viewers near the column as it stands (heavier for a taller
     * column). Sent on a later tick than the cast, so it is never a cast-start spec and never
     * restarts the caster's release clip. The rock itself stays real blocks and block dust.
     */
    static void eruptShake(ServerPlayer owner, String abilityId, Vec3 base, int height) {
        if (height <= 0) return;
        float strength = Math.min(0.6f, 0.18f + 0.06f * height);
        new ServerVfxEmitter(owner, new ResourceLocation(abilityId))
                .play(VfxSpec.builder().shake(base, strength, 10f + 2f * height).build());
    }

    /** VFX toolkit: the ground shift's shove, a short sideways jolt where the ground slid under someone. */
    static void shoveShake(ServerPlayer owner, String abilityId, Vec3 at) {
        new ServerVfxEmitter(owner, new ResourceLocation(abilityId))
                .play(VfxSpec.builder().shake(at, 0.16f, 8f).build());
    }

    /**
     * Grit thrown in one direction: vanilla sends a particle with velocity {@code (dx, dy, dz) * speed}
     * when the count is 0, so each crumb is sent on its own with a jittered heading.
     */
    private static void thrown(ServerLevel level, Vec3 at, Vec3 dir, BlockState state, int count, double speed) {
        if (state.isAir()) return;
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        int n = Math.max(1, Math.min(count, EarthParticles.MAX_PER_CALL));
        for (int i = 0; i < n; i++) {
            double jx = (level.random.nextDouble() - 0.5) * 0.5;
            double jz = (level.random.nextDouble() - 0.5) * 0.5;
            double up = 0.2 + level.random.nextDouble() * 0.3;
            level.sendParticles(crumb, at.x + jx, at.y, at.z + jz, 0,
                    dir.x + jz * 0.4, up, dir.z + jx * 0.4, speed * (0.7 + level.random.nextDouble() * 0.6));
        }
    }
}
