package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.EarthLookMath;
import com.avatarbending.world.earth.EarthLook;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Earth Fists (#1) emits from the bender's side, in ONE class so a later VFX
 * toolkit can re-skin the ability here without touching its rules. The rock's own flight, impact
 * and landing are {@code EarthConstructVfx}. P-14: the actual block's vanilla crumbs and dust only.
 *
 * <p>Intent (earth spec 2: "the rock really comes out of the ground"): the ground tears - a burst
 * of the block's grit and a dust ring around the hole; the punch cracks the rock loose with a
 * spray of chips; compression rips several smaller chunks out at once and grinds them together;
 * earth smash is a stomp - a dust ring at the feet and grit thrown forward.
 */
final class EarthFistsVfx {
    /** The sound family of every Earth Fists cue. */
    static final String FAMILY = "earth_fists";
    /** Life (ticks) of the earth smash's dust and debris: 0.5 s, so the take shows the rock meeting the fist. */
    static final int SMASH_DUST_TICKS = 10;

    private EarthFistsVfx() {}

    /**
     * The rock tearing out of the ground (or a wall): a fountain of grit thrown up out of the hole,
     * a dust plume, and a dust ring on the ground face. {@code big}: compression's chunks.
     */
    static void tearOut(ServerLevel level, BlockPos source, BlockState state, Direction face, boolean big) {
        Vec3 c = Vec3.atCenterOf(source);
        Vec3 mouth = c.add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        EarthParticles.crumble(level, mouth, state, big ? 36 : 30);
        EarthParticles.chips(level, mouth.add(0, 0.2, 0), state, big ? 24 : 20, 0.32);
        EarthParticles.dust(level, mouth.add(0, 0.3, 0), state, big ? 20 : 16, 0.55);
        if (face == Direction.UP) {
            EarthParticles.ring(level, mouth.add(0, 0.05, 0), state, big ? 1.2 : 1.0, 16);
        } else {
            EarthParticles.chips(level, mouth, state, 16, 0.25);
        }
        EarthLook.tearOut(level, mouth, state, face == Direction.UP, big ? 0.85f : 0.5f);
    }

    /** The rising rock's foot: dust jets thrown straight up around its base each tick of the rise. */
    static void riseJets(ServerLevel level, Vec3 base, BlockState state) {
        EarthLook.dustJets(level, base, state, 0.45f);
    }

    /** The stamp: the foot comes down and a ring of dust is thrown out from under it. */
    static void stamp(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.2, 14);
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 8, 0.4);
    }

    /** The kick connects: a ring of dust and a spray of grit thrown out from the rock's launch spot. */
    static void kickRing(ServerLevel level, Vec3 base, BlockState state) {
        EarthParticles.ring(level, base.add(0, 0.05, 0), state, 1.5, 20);
        EarthLook.groundDust(level, base.add(0, 0.2, 0), state, 16, 0.9);
        EarthParticles.chips(level, base.add(0, 0.3, 0), state, 14, 0.3);
    }

    /** The straight punch connecting with the levitated rock: chips sprayed off its face. */
    static void punch(ServerLevel level, Vec3 rockCentre, BlockState state) {
        EarthParticles.chips(level, rockCentre, state, 24, 0.35);
        EarthParticles.dust(level, rockCentre, state, 12, 0.3);
        EarthLook.impact(level, rockCentre, null, state, 0.2f);
    }

    /** Compression begins: the first chunk meets the palms - a grinding dust swirl at the chest. */
    static void gather(ServerLevel level, Vec3 centre, BlockState state) {
        EarthParticles.dust(level, centre, state, 16, 0.6);
        EarthParticles.chips(level, centre, state, 12, 0.15);
    }

    /** While the palms squeeze: grit is pressed out of the rock's seams and falls away. */
    static void squeezing(ServerLevel level, Vec3 centre, BlockState state, float scale) {
        double r = 0.5 * scale;
        EarthParticles.crumble(level, centre.add(0, -r, 0), state, 6);
        EarthParticles.chips(level, centre, state, 5, 0.12);
        EarthParticles.dust(level, centre.add(0, -r, 0), state, 4, r);
    }

    /** The chunks have fused into one dense rock: a burst of grit squeezed out of it. */
    static void fused(ServerLevel level, Vec3 centre, BlockState dense) {
        EarthParticles.chips(level, centre, dense, 30, 0.22);
        EarthParticles.dust(level, centre, dense, 16, 0.45);
        EarthLook.impact(level, centre, null, dense, 0.4f);
    }

    /** The dense rock held between the palms: a few grains still trickling off it. */
    static void breathing(ServerLevel level, Vec3 centre, BlockState dense) {
        EarthParticles.crumble(level, centre.add(0, -0.3, 0), dense, 4);
        EarthParticles.dust(level, centre.add(0, -0.3, 0), dense, 3, 0.25);
    }

    /** Nothing bendable in reach: a little dust kicked up at the feet, nothing more. */
    static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 8, 0.3);
    }

    /** Earth smash: the stomp (dust ring at the feet) and the chop's grit thrown forward. */
    static void smash(ServerLevel level, Vec3 feet, Vec3 fist, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.4, 16);
        EarthParticles.chips(level, fist, ground, 24, 0.35);
        EarthLook.stomp(level, feet, ground, 0.7f, SMASH_DUST_TICKS); // short dust: it clears in under 0.7 s
    }

    /** The chop lands on the ground ahead: the surface bursts - a fountain of grit and a dust ring. */
    static void groundStrike(ServerLevel level, Vec3 surface, BlockState ground) {
        EarthParticles.crumble(level, surface.add(0, 0.2, 0), ground, 30);
        EarthParticles.chips(level, surface.add(0, 0.1, 0), ground, 24, 0.4);
        EarthLook.groundDust(level, surface.add(0, 0.4, 0), ground, EarthLookMath.slabDust(16), 0.5, EarthLookMath.SLAB_DUST_LIFE_TICKS);
        EarthParticles.ring(level, surface.add(0, 0.05, 0), ground, 0.9, 12);
        EarthLook.impact(level, surface, new Vec3(0, 1, 0), ground, 0.3f);
    }

    /** A binding broken by earth smash: the cuffs burst off the freed body. */
    static void freed(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.chips(level, at, ground, 24, 0.3);
        EarthParticles.dust(level, at, ground, 10, 0.4);
    }

    /** A release at full Jing: the ground answers - a wider dust ring around the bender. */
    static void jingRelease(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 2.0, 16);
        EarthLook.stomp(level, feet, ground, 1f);
    }
}
