package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthDebrisRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * P-14: earth's particles are vanilla block crumbs and falling dust of the ACTUAL block (earth
 * spec 2: "particles are reduced to a supporting role - dust plumes, grit, chips"). These are the
 * primitives; what an ability does with them lives in that ability's own VFX class (e.g.
 * {@code EarthFistsVfx}, {@code EarthConstructVfx}) so a later VFX toolkit can re-skin each one in
 * one place. Counts are capped per call ({@link #MAX_PER_CALL}) and ring points per ring
 * ({@link #MAX_RING_POINTS}), so a busy fight stays light.
 */
public final class EarthParticles {
    public static final int MAX_PER_CALL = 40;
    public static final int MAX_RING_POINTS = 16;

    private EarthParticles() {}

    /**
     * Bold debris of {@code state} around {@code at}: {@code count} is what the call used to send as vanilla crumbs; a quarter of it
     * (1 to 6) flies as big rock chunks of the block's own colour (fight feel 1.7: a few bold chunks, no grit cloud).
     */
    public static void crumble(ServerLevel level, Vec3 at, BlockState state, int count) {
        if (state.isAir()) return;
        EarthLook.chunks(level, at, state, EarthDebrisRules.chunksFromLegacy(count), 0.2f, 2.8f, EarthDebrisRules.CHUNK_LIFE);
    }

    /** Flat two-tone dust of {@code count} (old) puffs, spread {@code spread} blocks round {@code at}: 1 to 4 big beige and brown puffs. */
    public static void dust(ServerLevel level, Vec3 at, BlockState state, int count, double spread) {
        if (state.isAir()) return;
        EarthLook.groundDust(level, at, state, count, spread);
    }

    /**
     * Debris chips: bold chunks thrown out of a tight point at {@code speed}. Used where rock hits rock; {@code count} is the old count,
     * a quarter of it (1 to 6) is sent.
     */
    public static void chips(ServerLevel level, Vec3 at, BlockState state, int count, double speed) {
        if (state.isAir()) return;
        EarthLook.chunks(level, at, state, EarthDebrisRules.chunksFromLegacy(count),
                (float) Math.max(0.1, Math.min(speed, 0.4)), 2.8f, EarthDebrisRules.CHUNK_LIFE);
    }

    /**
     * A flat ring of dust on the ground: up to 4 big flat two-tone puffs evenly spaced on a circle of {@code radius} around
     * {@code centre} (where rock tears out of the ground or slams into it); {@code points} is the old count.
     */
    public static void ring(ServerLevel level, Vec3 centre, BlockState state, double radius, int points) {
        if (state.isAir()) return;
        EarthLook.puffRing(level, centre.add(0, 0.2, 0), radius, EarthDebrisRules.puffsFromLegacy(points * 2), 2.2f,
                EarthDebrisRules.puffLife(0.3f));
    }

    static int clamp(int n) {
        return Math.max(1, Math.min(n, MAX_PER_CALL));
    }
}
