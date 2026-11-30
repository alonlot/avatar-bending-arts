package com.avatarbending.ability.earth;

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
    private EarthFistsVfx() {}

    /** The rock tearing out of the ground (or a wall): grit burst plus a dust ring on the ground face. */
    static void tearOut(ServerLevel level, BlockPos source, BlockState state, Direction face, boolean big) {
        Vec3 c = Vec3.atCenterOf(source);
        Vec3 mouth = c.add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        EarthParticles.crumble(level, mouth, state, big ? 16 : 10);
        EarthParticles.dust(level, mouth, state, big ? 8 : 5, 0.45);
        if (face == Direction.UP) {
            EarthParticles.ring(level, mouth.add(0, 0.05, 0), state, big ? 1.2 : 0.9, big ? 10 : 8);
        } else {
            EarthParticles.chips(level, mouth, state, 8, 0.2);
        }
    }

    /** The straight punch connecting with the levitated rock: chips sprayed off its face. */
    static void punch(ServerLevel level, Vec3 rockCentre, BlockState state) {
        EarthParticles.chips(level, rockCentre, state, 10, 0.3);
        EarthParticles.dust(level, rockCentre, state, 4, 0.2);
    }

    /** Compression begins: a low grinding dust swirl where the chunks will meet. */
    static void gather(ServerLevel level, Vec3 centre, BlockState state) {
        EarthParticles.dust(level, centre, state, 10, 0.6);
        EarthParticles.ring(level, centre, state, 0.8, 8);
    }

    /** The chunks have fused into one dense rock: a tight puff of grit squeezed out of it. */
    static void fused(ServerLevel level, Vec3 centre, BlockState dense) {
        EarthParticles.chips(level, centre, dense, 12, 0.12);
        EarthParticles.dust(level, centre, dense, 6, 0.3);
    }

    /** Nothing bendable in reach: a little dust kicked up at the feet, nothing more. */
    static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 4, 0.3);
    }

    /** Earth smash: the stomp (dust ring at the feet) and the fist's grit thrown forward. */
    static void smash(ServerLevel level, Vec3 feet, Vec3 fist, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.4, 12);
        EarthParticles.chips(level, fist, ground, 14, 0.35);
    }

    /** A binding broken by earth smash: the cuffs burst off the freed body. */
    static void freed(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.chips(level, at, ground, 12, 0.25);
    }

    /** A release at full Jing: the ground answers - a wider dust ring around the bender. */
    static void jingRelease(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 2.0, 16);
    }
}
