package com.avatarbending.world.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.core.earth.TunnelTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every effect Earth Armor (#15) makes - plating, tunneling and meteor fall - in ONE class so the
 * VFX toolkit can re-skin the ability here without touching its rules. Vanilla block particles of
 * the actual block plus the shared {@link EarthLook} (dust rings, debris, shake, crack decals).
 * The plates themselves are drawn on the body by the client (ArmorPlatesLayer).
 *
 * <p>Intent (earth spec #15): the armour is torn out of the ground and CLAPS on - four chunks rip
 * up and spiral into the chest as the arms cross, a dust ring and a thump on the beat; tunneling
 * is a dive into the floor leaving a dust wake - a heap of grit at the hole, and a creeping crack
 * and dust above the bender while they pass under the surface - and a burst where they climb out;
 * the meteor streaks down in a dust wake and lands with a big shock: shake, ring, plume, debris
 * and a crater crack.
 */
public final class EarthArmorVfx {
    /** Sound family of the armour (earth.earth_armor.*). */
    public static final String FAMILY = "earth_armor";

    private EarthArmorVfx() {}

    // ------------------------------------------------------------------------- the armour

    /** A plate torn out of the ground at {@code source} (its block {@code state}): a few crumbs, no cloud. */
    public static void tearPlate(ServerLevel level, BlockPos source, BlockState state) {
        Vec3 mouth = Vec3.atCenterOf(source).add(0, 0.5, 0);
        // Kept very light: four plates tear at once and nothing may hide the body they fly to.
        EarthParticles.crumble(level, mouth, state, 1);
    }

    /** The clap: the plates meet the body - a few chunks off the chest and one low puff at the feet. */
    public static void clap(ServerLevel level, ServerPlayer player, BlockState ground) {
        Vec3 feet = player.position();
        EarthParticles.chips(level, feet.add(0, 1.1, 0), ground, 2, 0.3);
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 1, 0.5);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 0.9, 6);
    }

    /** The armour sheds: grit and chips burst off the body as the plates fall away. */
    public static void shed(ServerLevel level, ServerPlayer player, BlockState state) {
        Vec3 chest = player.position().add(0, 1.0, 0);
        EarthParticles.crumble(level, chest, state, 30);
        EarthParticles.chips(level, chest, state, 20, 0.3);
        EarthLook.cloud(level, chest, state, 0.8f, 4);
    }

    /** Fire strikes the plates: scorched grit flakes off where it hit. */
    public static void fireHit(ServerLevel level, ServerPlayer player, BlockState state) {
        Vec3 at = player.position().add(0, 1.0, 0);
        EarthParticles.chips(level, at, state, 8, 0.15);
        EarthParticles.dust(level, at, state, 5, 0.4);
    }

    // ------------------------------------------------------------------------- tunneling

    /** The dive: a heap of grit and a ring where the bender goes in. */
    public static void diveIn(ServerLevel level, Vec3 entry, BlockState ground) {
        EarthParticles.crumble(level, entry, ground, 36);
        EarthParticles.chips(level, entry.add(0, 0.2, 0), ground, 22, 0.35);
        EarthParticles.ring(level, entry.add(0, 0.05, 0), ground, 1.2, 16);
        EarthLook.tearOut(level, entry, ground, true, 0.8f);
        EarthLook.cloud(level, entry.add(0, 0.5, 0), ground, 0.8f, 5);
    }

    /** A cell dug away ahead of the bender: its crumbs. */
    public static void dug(ServerLevel level, BlockPos cell, BlockState state) {
        EarthParticles.crumble(level, Vec3.atCenterOf(cell), state, 5);
    }

    /**
     * The dust wake: dust drifting out of the hole behind the bender, and - while they pass within
     * a few blocks under the surface - a dust trail and, every few ticks, a creeping crack in the
     * ground right above them.
     */
    public static void wake(ServerLevel level, Vec3 bender, Vec3 mouth, BlockState mouthState, BlockPos surface,
                            BlockState surfaceState, double depth, int tick) {
        if (tick % 2 == 0) {
            EarthLook.trail(level, mouth.add(0, 0.4, 0), new Vec3(0, 1, 0), mouthState, 0.45f);
        }
        if (depth > 0 && depth <= 6 && !surfaceState.isAir()) {
            Vec3 above = new Vec3(bender.x, surface.getY() + 1.0, bender.z);
            if (tick % 2 == 0) {
                EarthParticles.dust(level, above, surfaceState, 3, 0.35);
                EarthLook.trail(level, above.add(0, 0.2, 0), new Vec3(0, 1, 0), surfaceState, 0.5f);
            }
            if (tick % 6 == 0) EarthLook.tearOut(level, above, surfaceState, true, 0.2f);
        }
    }

    /**
     * The ground ripple above a tunnelling bender, seen from the surface: low dust along the track and small
     * chunks popping over the bender (the head of {@code ripple}, newest first), fading out toward the tail.
     */
    public static void surfaceTrace(ServerLevel level, java.util.List<double[]> ripple, BlockState surface) {
        for (int i = 0; i < ripple.size(); i++) {
            double[] p = ripple.get(i);
            Vec3 at = new Vec3(p[0], p[1] + 0.05, p[2]);
            EarthParticles.dust(level, at, surface, TunnelTrace.dustAt(i) + 1, 0.4);
            int chunks = TunnelTrace.chunksAt(i);
            if (chunks > 0) EarthParticles.chips(level, at.add(0, 0.1, 0), surface, chunks + 2, 0.18);
            if (i % 2 == 0) EarthParticles.crumble(level, at.add(0, 0.15, 0), surface, 3);
        }
        if (!ripple.isEmpty()) {
            // A wide dark crack in the ground right over the bender, and a bump of dirt heaving there.
            double[] h = ripple.get(0);
            Vec3 head = new Vec3(h[0], h[1] + 0.02, h[2]);
            EarthLook.play(level, head, VfxSpec.builder()
                    .decal(head, new Vec3(0, 1, 0), 0.95f, DecalKind.CRACK, 60).build());
            EarthLook.tearOut(level, head, surface, true, 0.3f);
        }
    }

    /** The bender climbs out: a burst of earth where they break the surface. */
    public static void emerge(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.crumble(level, at, ground, 70);
        EarthParticles.chips(level, at.add(0, 0.3, 0), ground, 50, 0.6);
        EarthLook.play(level, at, VfxSpec.builder()
                .decal(at.add(0, 0.02, 0), new Vec3(0, 1, 0), 1.6f, DecalKind.CRACK, 80).build());
        EarthParticles.ring(level, at.add(0, 0.05, 0), ground, 1.4, 16);
        EarthLook.tearOut(level, at, ground, true, 0.9f);
        EarthLook.impact(level, at, new Vec3(0, 1, 0), ground, 0.3f);
        EarthLook.stomp(level, at, ground, 0.8f);
        EarthLook.cloud(level, at.add(0, 0.5, 0), ground, 1.0f, 6);
    }

    // ------------------------------------------------------------------------- meteor fall

    /** The takeoff: the bender is hurled down - a burst of dust in the air at the start. */
    public static void meteorLaunch(ServerLevel level, Vec3 at, BlockState ground) {
        EarthLook.cloud(level, at.add(0, 1.0, 0), ground, 0.9f, 6);
        EarthParticles.chips(level, at.add(0, 1.0, 0), ground, 20, 0.4);
    }

    /** Every tick of the plummet: a dust-and-grit wake streaming up behind the falling bender. */
    public static void meteorStreak(ServerLevel level, Vec3 at, Vec3 motion, BlockState ground) {
        EarthLook.trail(level, at.add(0, 1.4, 0), motion, ground, 0.9f);
        EarthLook.trail(level, at.add(0, 0.5, 0), motion, ground, 0.7f);
        EarthParticles.chips(level, at.add(0, 1.0, 0), ground, 4, 0.15);
    }

    /**
     * The landing: short and crisp so the bender stays in view - the camera slams, a flat shockwave
     * ring races over the ground, rock chunks fly, grit sprays from the crater and a low skirt of dust
     * hugs the floor for a few ticks. No standing cloud.
     */
    public static void meteorImpact(ServerLevel level, Vec3 feet, BlockState ground, float power) {
        float p = Math.max(0f, Math.min(power, 1f));
        EarthParticles.chips(level, feet.add(0, 0.3, 0), ground, 26, 0.5);
        EarthParticles.crumble(level, feet.add(0, 0.2, 0), ground, 14);
        EarthLook.meteorLand(level, feet, ground, p);
    }
}
