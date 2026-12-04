package com.avatarbending.ability.earth;

import com.avatarbending.world.earth.EarthLook;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Every particle Earth Wall (#3) emits, in ONE class so a later VFX toolkit can re-skin the family
 * here without touching its rules. P-14: only the actual block's vanilla crumbs and falling dust.
 * The shield's own flight and landing are {@code EarthConstructVfx}.
 *
 * <p>Intent (earth spec 2, "the rock really comes out of the ground"): while the key is held the
 * ground along the wall line trembles - grit hops out of the seam, a dust haze creeps along it and,
 * late in the hold, chips start to grind up. On release the ground splits along the line (a seam
 * of crumbs thrown up and out to both sides), a dust curtain hangs on both faces of the wall as it
 * stands, and debris rains off its top edge. The rock shield tears out of the floor with a dust
 * ring and is caught in a puff of grit; the shelter rings close in a spray of grit and the dome
 * sets down with a wide dust ring.
 */
final class EarthWallVfx {
    private EarthWallVfx() {}

    /** Most directional crumbs one call throws (each is one particle packet). */
    static final int MAX_THROWN = 12;

    // ------------------------------------------------------------------ charge (hold L)

    /**
     * One tick of the hold: the ground trembling along the wall line. {@code reach} columns either
     * side of the centre are awake (the tremor spreads outward as the hold grows); {@code grind}
     * (0..1) is how far the wall has started to come up - chips thrown up out of the seam.
     */
    static void tremor(ServerLevel level, List<BlockPos> line, BlockState state, int ticksHeld, double grind) {
        if (line.isEmpty() || state.isAir()) return;
        RandomSource r = level.random;
        for (BlockPos col : line) {
            Vec3 top = Vec3.atCenterOf(col).add(0, 0.52, 0);
            if (((ticksHeld + col.getX() + col.getZ()) & 1) == 0) {
                // grit hopping out of the seam along the whole line
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        top.x, top.y, top.z, 6, 0.45, 0.02, 0.45, 0.08);
            }
            if ((ticksHeld & 1) == 0) EarthParticles.dust(level, top.add(0, 0.15, 0), state, 5, 0.5);
            // the seam itself: a dashed crack of crumbs flush with the ground
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    top.x, top.y + 0.02, top.z, 3, 0.5, 0.0, 0.05, 0.0);
            if (grind > 0.0 && r.nextFloat() < 0.35 + grind) {
                throwUp(level, top, state, 2 + (int) Math.round(3 * grind), 0.9 + grind);
            }
        }
    }

    // ------------------------------------------------------------------ release (tap / hold L)

    /** The ground splitting along the wall line: a seam of crumbs and grit thrown to both sides. */
    static void split(ServerLevel level, BlockPos column, Direction across, BlockState state) {
        Vec3 seam = Vec3.atCenterOf(column).add(0, 0.55, 0);
        EarthParticles.crumble(level, seam, state, 20);
        EarthParticles.dust(level, seam, state, 12, 0.6);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 out = seam.add(across.getStepX() * 0.55 * side, 0, across.getStepZ() * 0.55 * side);
            throwOut(level, out, state, across.getStepX() * side, across.getStepZ() * side, 6);
            EarthParticles.dust(level, out.add(across.getStepX() * 0.4 * side, 0, across.getStepZ() * 0.4 * side),
                    state, 8, 0.35);
        }
    }

    /** The dust curtain hanging on both faces of a freshly risen column, from foot to top. */
    static void curtain(ServerLevel level, BlockPos foot, int height, Direction across, BlockState state, float strength) {
        int dust = Math.max(2, Math.round(12 * strength));
        int grit = Math.max(1, Math.round(5 * strength));
        for (int y = 1; y <= height; y++) {
            Vec3 c = Vec3.atCenterOf(foot.above(y));
            for (int side = -1; side <= 1; side += 2) {
                Vec3 face = c.add(across.getStepX() * 0.62 * side, 0, across.getStepZ() * 0.62 * side);
                EarthParticles.dust(level, face, state, dust, 0.45);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        face.x, face.y, face.z, grit, 0.4, 0.45, 0.4, 0.02);
            }
        }
    }

    /** Debris raining off the top edge: crumbs flung up that arc and fall back down the faces. */
    static void debris(ServerLevel level, BlockPos top, BlockState state) {
        Vec3 edge = Vec3.atCenterOf(top).add(0, 0.55, 0);
        throwUp(level, edge, state, 8, 1.4);
        EarthParticles.chips(level, edge, state, 12, 0.25);
        EarthParticles.dust(level, edge, state, 6, 0.4);
    }

    /** Earth drawn out of the trench in front of a shallow wall (the extra height comes from here). */
    static void trench(ServerLevel level, BlockPos taken, BlockState state) {
        Vec3 mouth = Vec3.atCenterOf(taken).add(0, 0.5, 0);
        EarthParticles.crumble(level, mouth, state, 6);
        EarthParticles.dust(level, mouth, state, 3, 0.3);
    }

    /** The wall's foot settling: a low dust ring along the whole base, once. */
    static void footRing(ServerLevel level, Vec3 centre, BlockState state, int width) {
        EarthParticles.ring(level, centre, state, 0.6 + width * 0.45, 8 + 2 * width);
        EarthParticles.ring(level, centre, state, 1.4 + width * 0.55, 16);
    }

    /** The wall bursting up: one big ground-coloured dust plume along the whole foot, about 1.5 blocks high and 0.5 s long. */
    static void baseBurst(ServerLevel level, BlockPos centreCol, Direction along, Direction toCaster, int width, BlockState state) {
        EarthLook.wallBurst(level, Vec3.atCenterOf(centreCol).add(0, 0.5, 0),
                new Vec3(along.getStepX(), 0, along.getStepZ()), new Vec3(toCaster.getStepX(), 0, toCaster.getStepZ()),
                width, state);
    }

    /** An earthbent gate answering the wall (earth spec 4): a puff of grit at the aimed block. */
    static void gate(ServerLevel level, BlockPos pos, BlockState state) {
        EarthParticles.chips(level, Vec3.atCenterOf(pos), state, 12, 0.2);
        EarthParticles.dust(level, Vec3.atCenterOf(pos), state, 6, 0.5);
    }

    /** Nothing to raise (unbendable floor, out of reach): a little dust kicked at the feet. */
    static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 5, 0.4);
    }

    // ------------------------------------------------------------------ rock shield (R)

    /** The slab tearing out of the floor: grit burst and a dust ring around the hole. */
    static void shieldTearOut(ServerLevel level, BlockPos source, Direction face, BlockState state) {
        Vec3 mouth = Vec3.atCenterOf(source).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        EarthParticles.crumble(level, mouth, state, 14);
        EarthParticles.dust(level, mouth, state, 8, 0.5);
        if (face == Direction.UP) EarthParticles.ring(level, mouth.add(0, 0.05, 0), state, 1.1, 10);
        throwUp(level, mouth, state, 4, 1.0);
    }

    /** The slab caught in front of the bender: grit shaken off it. */
    static void shieldCaught(ServerLevel level, Vec3 centre, BlockState state) {
        EarthParticles.chips(level, centre, state, 8, 0.12);
        EarthParticles.dust(level, centre.subtract(0, 0.6, 0), state, 5, 0.35);
    }

    /** The slab hurled: a crack of chips thrown off its back face. */
    static void hurl(ServerLevel level, Vec3 centre, BlockState state) {
        EarthParticles.chips(level, centre, state, 12, 0.3);
        EarthParticles.dust(level, centre, state, 4, 0.25);
    }

    // ------------------------------------------------------------------ earth shelter (shift)

    /** One ring of the dome setting into place: grit spat out of each new block's seams. */
    static void shelterRing(ServerLevel level, List<BlockPos> placed, BlockState state) {
        for (BlockPos p : placed) {
            Vec3 c = Vec3.atCenterOf(p);
            EarthParticles.crumble(level, c, state, 6);
            EarthParticles.dust(level, c.add(0, 0.5, 0), state, 3, 0.4);
        }
    }

    /** The ground heaving as the dome's earth is drawn up from below the bender's feet. */
    static void shelterHeave(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.6, 12);
        throwUp(level, feet.add(0, 0.1, 0), ground, 4, 0.8);
        EarthLook.billowRing(level, feet.add(0, 0.05, 0), 2.6, ground);
    }

    /** The dome closed: a wide dust ring around its foot and dust settling off the roof. */
    static void shelterClosed(ServerLevel level, Vec3 feet, int radius, BlockState ground, BlockState roof) {
        EarthParticles.ring(level, feet.add(0, 0.1, 0), ground, radius + 1.2, 16);
        EarthParticles.ring(level, feet.add(0, 0.1, 0), ground, radius + 2.0, 16);
        EarthParticles.dust(level, feet.add(0, radius + 1.2, 0), roof, 10, 0.8);
    }

    // ------------------------------------------------------------------ primitives

    /**
     * Crumbs thrown upward from {@code at} (count 0 = a directed particle: vanilla turns the vector
     * into the crumb's direction, so they arc up and fall back down - debris, not a fountain).
     */
    private static void throwUp(ServerLevel level, Vec3 at, BlockState state, int n, double up) {
        if (state.isAir()) return;
        RandomSource r = level.random;
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < Math.min(n, MAX_THROWN); i++) {
            double dx = (r.nextDouble() - 0.5) * 0.6;
            double dz = (r.nextDouble() - 0.5) * 0.6;
            level.sendParticles(crumb, at.x + dx * 0.5, at.y, at.z + dz * 0.5, 0, dx, up, dz, 1.0);
        }
    }

    /** Crumbs thrown sideways and up along (sx, sz). */
    private static void throwOut(ServerLevel level, Vec3 at, BlockState state, double sx, double sz, int n) {
        if (state.isAir()) return;
        RandomSource r = level.random;
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < Math.min(n, MAX_THROWN); i++) {
            double jitter = (r.nextDouble() - 0.5) * 0.5;
            level.sendParticles(crumb, at.x + sz * jitter, at.y, at.z + sx * jitter, 0,
                    sx + (r.nextDouble() - 0.5) * 0.3, 0.7, sz + (r.nextDouble() - 0.5) * 0.3, 1.0);
        }
    }
}
