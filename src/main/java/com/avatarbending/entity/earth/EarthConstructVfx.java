package com.avatarbending.entity.earth;

import com.avatarbending.world.earth.EarthBlockTags;
import com.avatarbending.core.earth.EarthLookMath;
import com.avatarbending.world.earth.EarthLook;
import com.avatarbending.world.earth.MetalbendingVfx;
import com.avatarbending.core.earth.EarthMatter;
import net.minecraft.core.BlockPos;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every server-side particle an {@link EarthBlockConstruct} emits, in one place so a later VFX
 * toolkit can re-skin the construct without touching its behaviour. P-14: only the carried
 * block's own vanilla crumbs and falling dust. The look aimed for is heavy: grit sloughing off a
 * lifted rock, a dust trail behind a thrown one, chips and a dust ring where it strikes.
 */
public final class EarthConstructVfx {
    private EarthConstructVfx() {}

    /** True for a metal-tag block: metal throws sparks and a flash, never a dust cloud. */
    static boolean metal(ServerLevel level, Vec3 at, BlockState state) {
        return !state.isAir() && state.is(EarthBlockTags.METAL)
                && EarthBlockTags.of(level, BlockPos.containing(at), state) == EarthMatter.Bendability.METAL;
    }

    /** While a rock is being lifted: grit falls off its underside every other tick. */
    public static void rising(ServerLevel level, Vec3 bottom, BlockState state, int tick) {
        if (metal(level, bottom, state)) {
            EarthParticles.crumble(level, bottom, state, 3);
            return;
        }
        EarthParticles.dust(level, bottom, state, 4, 0.3);
        EarthParticles.crumble(level, bottom, state, 4);
    }

    /** In flight: the block's own dust and a crumb, and every second tick a toolkit dust wake behind it. */
    public static void trail(ServerLevel level, Vec3 centre, Vec3 motion, BlockState state, int tick, float mass) {
        if (metal(level, centre, state)) {
            EarthParticles.crumble(level, centre, state, 2);
            return;
        }
        EarthParticles.dust(level, centre, state, 5, 0.18);
        EarthParticles.crumble(level, centre, state, 3);
        if ((tick & 1) == 0) EarthLook.trail(level, centre, motion, state, Math.min(1f, mass));
    }

    /** A rock striking a creature: chips thrown off and a puff of dust. */
    public static void hitEntity(ServerLevel level, Vec3 at, BlockState state, float mass) {
        if (metal(level, at, state)) {
            MetalbendingVfx.strike(level, at, null, state, mass);
            return;
        }
        EarthParticles.chips(level, at, state, 32, 0.35);
        EarthParticles.dust(level, at, state, 16, 0.45);
        EarthLook.impact(level, at, null, state, mass);
    }

    /** A rock settling into the ground as a real block: grit and a low dust ring. */
    public static void landed(ServerLevel level, Vec3 blockCentre, BlockState state, float mass) {
        if (metal(level, blockCentre, state)) {
            MetalbendingVfx.strike(level, blockCentre.subtract(0, 0.5, 0), new Vec3(0, 1, 0), state, mass);
            return;
        }
        EarthParticles.chips(level, blockCentre, state, 24, 0.25);
        EarthParticles.dust(level, blockCentre, state, 12, 0.5);
        EarthParticles.ring(level, blockCentre.subtract(0, 0.45, 0), state, 1.0, 14);
        EarthLook.impact(level, blockCentre.subtract(0, 0.5, 0), new Vec3(0, 1, 0), state, mass);
    }

    /** A rock shattering (struck, smashed, phantom landing, expiry): it bursts into its own grit. */
    public static void shattered(ServerLevel level, Vec3 centre, BlockState state, float mass) {
        if (metal(level, centre, state)) {
            MetalbendingVfx.strike(level, centre, null, state, mass * 0.5f);
            return;
        }
        EarthParticles.chips(level, centre, state, 30, 0.3);
        EarthParticles.dust(level, centre, state, 14, 0.4);
        // A rock breaking up in the air: a lighter thump, no mark on any face (its dust is the short puffs above).
        EarthLook.impact(level, centre, null, state, mass * 0.5f);
    }

    /**
     * A rock shield slab breaking on a creature: chips and a thin, short dust (half an ordinary hit's, living
     * {@link EarthLookMath#SLAB_DUST_LIFE_TICKS} ticks) so the target and whoever stands behind it stay in view.
     * The slab itself is replaced by thrown chunks ({@link EarthBlockConstruct}).
     */
    public static void slabBroke(ServerLevel level, Vec3 at, BlockState state, float mass) {
        if (metal(level, at, state)) {
            MetalbendingVfx.strike(level, at, null, state, mass);
            return;
        }
        EarthParticles.chips(level, at, state, 20, 0.3);
        EarthLook.groundDust(level, at, state, EarthLookMath.slabDust(16), 0.4, EarthLookMath.SLAB_DUST_LIFE_TICKS);
        // the show's smash is a pale burst, not the floor's own brown
        EarthLook.plume(level, at.subtract(0, 0.6, 0), 0.7f, 1.6f, 0.35f);
    }

    /** One chunk of a broken slab landing or expiring: a few chips, no cloud. */
    public static void chunkBroke(ServerLevel level, Vec3 at, BlockState state) {
        EarthParticles.chips(level, at, state, 6, 0.15);
    }

    /** A projectile stopped by a rock shield. */
    public static void blocked(ServerLevel level, Vec3 at, BlockState state) {
        EarthParticles.chips(level, at, state, 6, 0.15);
    }

    /** A small chunk arriving in a compression gather. */
    public static void merged(ServerLevel level, Vec3 at, BlockState state) {
        EarthParticles.chips(level, at, state, 6, 0.15);
        if (metal(level, at, state)) return;
        EarthParticles.dust(level, at, state, 3, 0.2);
    }

    /** Earth bomb detonation on the ground. */
    public static void blast(ServerLevel level, Vec3 centre, BlockState ground, float radius) {
        if (metal(level, centre, ground)) {
            MetalbendingVfx.strike(level, centre.subtract(0, 0.4, 0), new Vec3(0, 1, 0), ground, Math.max(0.6f, radius / 3f));
            return;
        }
        EarthParticles.dust(level, centre, ground, 24, radius / 2.0);
        EarthParticles.ring(level, centre.subtract(0, 0.4, 0), ground, Math.max(1.0, radius * 0.7), 12);
        EarthParticles.chips(level, centre, ground, 20, 0.35);
        EarthLook.impact(level, centre.subtract(0, 0.4, 0), new Vec3(0, 1, 0), ground, Math.max(0.6f, radius / 3f));
    }
}
