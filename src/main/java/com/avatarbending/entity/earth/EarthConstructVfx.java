package com.avatarbending.entity.earth;

import com.avatarbending.world.earth.EarthBlockTags;
import com.avatarbending.core.earth.EarthDebrisRules;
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

    /** While a rock is being lifted: one flat puff of dust at its foot on the first tick (a rock leaves the ground in 1-2 ticks). */
    public static void rising(ServerLevel level, Vec3 bottom, BlockState state, int tick) {
        if (metal(level, bottom, state)) {
            if ((tick & 1) == 0) EarthParticles.crumble(level, bottom, state, 4);
            return;
        }
        if (tick == 0) EarthLook.puffs(level, bottom.add(0, 0.2, 0), 1, 0.3, 2.0f, 20);
    }

    /** In flight: metal sheds a crumb, stone leaves one small flat dust puff every fourth tick ({@link EarthLook#trail}). */
    public static void trail(ServerLevel level, Vec3 centre, Vec3 motion, BlockState state, int tick, float mass) {
        if (metal(level, centre, state)) {
            if ((tick & 1) == 0) EarthParticles.crumble(level, centre, state, 4);
            return;
        }
        EarthLook.trail(level, centre, motion, state, Math.min(1f, mass));
    }

    /** A rock striking a creature: it breaks (6-10 chunks, or 3-4 slabs for a boulder) with a few flat dust puffs. */
    public static void hitEntity(ServerLevel level, Vec3 at, BlockState state, float mass) {
        if (metal(level, at, state)) {
            MetalbendingVfx.strike(level, at, null, state, mass);
            return;
        }
        EarthLook.impact(level, at, null, state, mass);
    }

    /** A rock settling into the ground as a real block: it breaks the same way and a flat two-tone ring of puffs. */
    public static void landed(ServerLevel level, Vec3 blockCentre, BlockState state, float mass) {
        if (metal(level, blockCentre, state)) {
            MetalbendingVfx.strike(level, blockCentre.subtract(0, 0.5, 0), new Vec3(0, 1, 0), state, mass);
            return;
        }
        EarthLook.impact(level, blockCentre.subtract(0, 0.5, 0), new Vec3(0, 1, 0), state, mass);
    }

    /** A rock shattering (struck, smashed, phantom landing, expiry): 6-10 chunks or 3-4 slabs and the flat puffs of its size. */
    public static void shattered(ServerLevel level, Vec3 centre, BlockState state, float mass) {
        if (metal(level, centre, state)) {
            MetalbendingVfx.strike(level, centre, null, state, mass * 0.5f);
            return;
        }
        EarthLook.rockBreak(level, centre, state, mass);
        // a rock breaking up in the air: a lighter thump, no mark on any face
        EarthLook.thump(level, centre, mass * 0.5f);
    }

    /**
     * A rock shield slab breaking on a creature: a short flat puff of dust ({@link EarthLookMath#SLAB_DUST_LIFE_TICKS} is its old
     * life; puffs now live 10 ticks at least) and nothing else: the slab itself is replaced by thrown chunks ({@link EarthBlockConstruct}).
     */
    public static void slabBroke(ServerLevel level, Vec3 at, BlockState state, float mass) {
        if (metal(level, at, state)) {
            MetalbendingVfx.strike(level, at, null, state, mass);
            return;
        }
        EarthLook.groundDust(level, at, state, 15, 0.4, EarthDebrisRules.PUFF_LIFE_MIN);
    }

    /** One chunk of a broken slab landing or expiring: two bold chips and one small flat puff, nothing lingering. */
    public static void chunkBroke(ServerLevel level, Vec3 at, BlockState state) {
        EarthLook.chunks(level, at, state, 2, 0.12f, 2.4f, EarthDebrisRules.CHUNK_LIFE);
        EarthLook.puffs(level, at.add(0, 0.1, 0), 1, 0.2, 1.4f, 14);
    }

    /** A projectile stopped by a rock shield: two bold chips. */
    public static void blocked(ServerLevel level, Vec3 at, BlockState state) {
        EarthLook.chunks(level, at, state, 2, 0.15f, 2.4f, EarthDebrisRules.CHUNK_LIFE);
    }

    /** A small chunk arriving in a compression gather: one chip. */
    public static void merged(ServerLevel level, Vec3 at, BlockState state) {
        EarthLook.chunks(level, at, state, 1, 0.1f, 2.0f, EarthDebrisRules.CHUNK_LIFE);
    }

    /** Earth bomb detonation on the ground: the rock breaks (slabs, for a big bomb), a ring of big flat puffs round the crater. */
    public static void blast(ServerLevel level, Vec3 centre, BlockState ground, float radius) {
        if (metal(level, centre, ground)) {
            MetalbendingVfx.strike(level, centre.subtract(0, 0.4, 0), new Vec3(0, 1, 0), ground, Math.max(0.6f, radius / 3f));
            return;
        }
        EarthLook.puffRing(level, centre.subtract(0, 0.4, 0).add(0, 0.2, 0), Math.max(1.0, radius * 0.7), 4, 2.8f, 30);
        EarthLook.impact(level, centre.subtract(0, 0.4, 0), new Vec3(0, 1, 0), ground, Math.max(0.6f, radius / 3f));
    }
}
