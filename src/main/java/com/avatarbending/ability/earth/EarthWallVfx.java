package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.EarthDebrisRules;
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
        // the ground trembles: one flat puff somewhere along the line every sixth tick, a chunk or two jumping once the wall grinds up
        if (ticksHeld % 6 != 0) return;
        BlockPos col = line.get(level.random.nextInt(line.size()));
        Vec3 top = Vec3.atCenterOf(col).add(0, 0.52, 0);
        EarthLook.puffs(level, top.add(0, 0.15, 0), 1, 0.4, 2.0f, 18);
        if (grind > 0.3) throwUp(level, top, state, 2, 0.9 + grind);
    }

    // ------------------------------------------------------------------ release (tap / hold L)

    /** The ground splitting along the wall line: a seam of crumbs and grit thrown to both sides. */
    static void split(ServerLevel level, BlockPos column, Direction across, BlockState state) {
        Vec3 seam = Vec3.atCenterOf(column).add(0, 0.55, 0);
        // the ground splits: a few bold chunks thrown to both sides and two flat puffs
        for (int side = -1; side <= 1; side += 2) {
            Vec3 out = seam.add(across.getStepX() * 0.55 * side, 0, across.getStepZ() * 0.55 * side);
            throwOut(level, out, state, across.getStepX() * side, across.getStepZ() * side, 3);
        }
        EarthLook.puffs(level, seam, 2, 0.6, 2.4f, 24);
    }

    /** The dust curtain hanging on both faces of a freshly risen column, from foot to top. */
    static void curtain(ServerLevel level, BlockPos foot, int height, Direction across, BlockState state, float strength) {
        // dust hanging on the faces of the new column: one big flat puff per face, mid-height (3 to 4 puffs a column), no grit
        Vec3 c = Vec3.atCenterOf(foot.above(Math.max(1, height / 2)));
        for (int side = -1; side <= 1; side += 2) {
            EarthLook.puffs(level, c.add(across.getStepX() * 0.62 * side, 0, across.getStepZ() * 0.62 * side), 1, 0.3,
                    2.4f * Math.max(0.6f, strength), 30);
        }
    }

    /** Debris raining off the top edge: crumbs flung up that arc and fall back down the faces. */
    static void debris(ServerLevel level, BlockPos top, BlockState state) {
        Vec3 edge = Vec3.atCenterOf(top).add(0, 0.55, 0);
        throwUp(level, edge, state, 4, 1.2);
        EarthLook.puffs(level, edge, 1, 0.3, 2.0f, 20);
    }

    /** Earth drawn out of the trench in front of a shallow wall (the extra height comes from here). */
    static void trench(ServerLevel level, BlockPos taken, BlockState state) {
        Vec3 mouth = Vec3.atCenterOf(taken).add(0, 0.5, 0);
        EarthLook.chunks(level, mouth, state, 2, 0.2f, 2.8f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffs(level, mouth, 1, 0.3, 2.0f, 20);
    }

    /** The wall's foot settling: a low dust ring along the whole base, once. */
    static void footRing(ServerLevel level, Vec3 centre, BlockState state, int width) {
        EarthLook.puffRing(level, centre.add(0, 0.2, 0), 0.6 + width * 0.45, 5, 2.4f, 28);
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
        throwUp(level, feet.add(0, 0.1, 0), ground, 4, 0.8);
        EarthLook.billowRing(level, feet.add(0, 0.05, 0), 2.6, ground);
    }

    /** The dome closed: a wide dust ring around its foot and dust settling off the roof. */
    static void shelterClosed(ServerLevel level, Vec3 feet, int radius, BlockState ground, BlockState roof) {
        EarthLook.puffRing(level, feet.add(0, 0.3, 0), radius + 1.6, 6, 2.8f, 32);
    }

    // ------------------------------------------------------------------ primitives

    /**
     * Crumbs thrown upward from {@code at} (count 0 = a directed particle: vanilla turns the vector
     * into the crumb's direction, so they arc up and fall back down - debris, not a fountain).
     */
    private static void throwUp(ServerLevel level, Vec3 at, BlockState state, int n, double up) {
        if (state.isAir()) return;
        EarthLook.chunks(level, at, state, Math.min(n, EarthDebrisRules.CHUNKS_MIN), (float) Math.min(0.35, 0.15 + up * 0.1), 2.8f,
                EarthDebrisRules.CHUNK_LIFE);
    }

    /** Crumbs thrown sideways and up along (sx, sz). */
    private static void throwOut(ServerLevel level, Vec3 at, BlockState state, double sx, double sz, int n) {
        if (state.isAir()) return;
        EarthLook.chunks(level, at, state, Math.min(n, EarthDebrisRules.CHUNKS_MIN), 0.22f, 2.8f, EarthDebrisRules.CHUNK_LIFE,
                new Vec3(sx, 0.8, sz), 45f);
    }
}
