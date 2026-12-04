package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.SlabShacklesRules;
import com.avatarbending.world.earth.EarthParticles;
import com.avatarbending.world.earth.EarthSoundCues;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Slab Shackles (#6) emits, in ONE class so a later VFX toolkit can re-skin the
 * family here without touching its rules (LB-1). P-14: the actual block's vanilla crumbs and dust
 * only; the rock itself is {@code RockBindingConstruct} (block model, P-15).
 *
 * <p>Intent (earth spec #6, canon: Aang pinning Ozai, Lin and Suyin on Zaheer, General Fong on
 * Katara): the ground under the target <i>grips</i>. Cuffs: a crack ring at the feet, grit thrown
 * up as the plates snap shut, a crunch of chips on the snap. Earth sinking: while the bender holds,
 * a ring of cracking ground closes in round the target's feet and the ground at the bender's own
 * feet puffs dust with the press (the charge is visible, LB-2); on release the ground caves, churns
 * as the body is forced down, and heaves up round it. Slab shackles: two slabs tear out beside the
 * target, then clap together over the arms with a burst of chips.
 */
public final class SlabShacklesVfx {
    /** Concentric ripple rings of the sinking ground (blocks from the neck). */
    static final double[] RIPPLE_RADII = {0.6, 1.0, 1.4};

    private SlabShacklesVfx() {}

    // ------------------------------------------------------------------ the hold (charge feedback)

    /**
     * LB-2 hold feedback, called from {@code SlabShackles.chargingTick} (the shared
     * {@code EarthChargeTicker}) every second tick of the hold: dust at the bender's feet with the
     * downward press and, round the creature they aim at, a ring of cracking ground that tightens as
     * the charge builds; past the hold threshold the ground under the target starts to loosen.
     */
    static void holding(ServerPlayer player, float charge, int held) {
        ServerLevel level = player.serverLevel();
        BlockState ground = SlabShackles.groundState(player);
        Vec3 feet = player.position();
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 3 + Math.round(4 * charge), 0.5 + 0.3 * charge);
        if (held % 6 == 0) EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 0.8 + 0.4 * charge, 8);
        LivingEntity target = SlabShackles.aim(player, SlabShackles.RANGE);
        if (target == null) return;
        BlockPos under = SlabShackles.groundBelowFeet(target);
        BlockState rock = under == null ? ground : level.getBlockState(under);
        if (rock.isAir()) rock = ground;
        Vec3 tf = target.position().add(0, 0.05, 0);
        double r = SlabShacklesRules.gripRadius(charge) + target.getBbWidth() / 2.0;
        EarthParticles.ring(level, tf, rock, r, 10 + Math.round(6 * charge));
        EarthParticles.dust(level, tf.add(0, 0.2, 0), rock, 4 + Math.round(6 * charge), r * 0.6);
        if (EarthRules.held(charge)) {
            EarthParticles.chips(level, tf.add(0, 0.1, 0), rock, 6 + Math.round(8 * charge), 0.18 + 0.1 * charge);
        }
        if (held % 8 == 0) {
            EarthSoundCues.play(level, target.position(), "slab_shackles", "loop", 0.35f + 0.4f * charge, 0.6f + 0.35f * charge);
        }
    }

    // ------------------------------------------------------------------ rock cuffs

    /** The plates start up out of the ground: a crack ring round the feet and grit thrown upward. */
    static void cuffsRise(ServerLevel level, Vec3 feet, BlockState rock, double width) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), rock, width / 2.0 + 0.55, 12);
        EarthParticles.chips(level, feet.add(0, 0.2, 0), rock, 14, 0.3);
        EarthParticles.dust(level, feet.add(0, 0.2, 0), rock, 8, 0.5);
    }

    /** The cuffs snap shut round the ankles: a crunch of chips and a ring of crumbs thrown out from the closing rings. */
    static void cuffsSnap(ServerLevel level, Vec3 feet, BlockState rock) {
        EarthParticles.chips(level, feet.add(0, 0.35, 0), rock, 22, 0.26);
        EarthParticles.crumble(level, feet.add(0, 0.3, 0), rock, 14);
        EarthParticles.ring(level, feet.add(0, 0.2, 0), rock, 0.6, 14);
        EarthParticles.ring(level, feet.add(0, 0.12, 0), rock, 0.95, 12);
    }

    // ------------------------------------------------------------------ earth sinking

    /** The ground under the target caves in: a wide crack ring and a heave of grit out of the hole. */
    static void sinkStart(ServerLevel level, Vec3 feet, BlockState rock, double width) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), rock, width / 2.0 + 1.2, 16);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), rock, width / 2.0 + 0.6, 10);
        EarthParticles.crumble(level, feet.add(0, 0.2, 0), rock, 20);
        EarthParticles.dust(level, feet.add(0, 0.4, 0), rock, 14, 0.8);
    }

    /** While the body is forced down: the earth churns round it at the surface. */
    static void sinkChurn(ServerLevel level, Vec3 surfaceCentre, BlockState rock, double width) {
        // sand-like ripples spreading out of the neck in the ground's own colour (show: 6:50.4, ring about 1.2 m)
        for (int i = 0; i < RIPPLE_RADII.length; i++) {
            EarthParticles.ring(level, surfaceCentre.add(0, 0.03 * i, 0), rock, RIPPLE_RADII[i], 12 + 5 * i);
        }
        EarthParticles.dust(level, surfaceCentre.add(0, 0.1, 0), rock, 4, 0.5);
    }

    /** The earth closes round the sunken body: a heavy dust burst and debris thrown out. */
    static void sinkClosed(ServerLevel level, Vec3 surfaceCentre, BlockState rock, double width) {
        EarthParticles.chips(level, surfaceCentre.add(0, 0.3, 0), rock, 20, 0.35);
        EarthParticles.dust(level, surfaceCentre.add(0, 0.3, 0), rock, 16, 0.9);
        EarthParticles.ring(level, surfaceCentre, rock, width / 2.0 + 1.4, 16);
    }

    // ------------------------------------------------------------------ slab shackles

    /** A slab tears out of the ground beside the target. */
    static void slabTearOut(ServerLevel level, BlockPos source, BlockState rock) {
        Vec3 mouth = Vec3.atCenterOf(source).add(0, 0.5, 0);
        EarthParticles.crumble(level, mouth, rock, 14);
        EarthParticles.dust(level, mouth, rock, 8, 0.45);
        EarthParticles.ring(level, mouth.add(0, 0.05, 0), rock, 0.8, 10);
    }

    /** The slabs clap shut over the arms: a crunch of chips spat out of the seam, a dust puff and a crumb ring. */
    static void slabsClap(ServerLevel level, Vec3 chest, BlockState rock) {
        EarthParticles.chips(level, chest, rock, 36, 0.5);
        EarthParticles.dust(level, chest, rock, 18, 0.7);
        EarthParticles.crumble(level, chest.add(0, 0.4, 0), rock, 24);
        EarthParticles.ring(level, chest.add(0, -1.1, 0), rock, 0.9, 14);
        EarthParticles.ring(level, chest, rock, 0.55, 10);
    }

    /** A refused shackle: grit at the feet as the slabs heave up beside the free target. */
    static void slabsFallShort(ServerLevel level, Vec3 feet, BlockState rock) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), rock, 1.0, 12);
        EarthParticles.dust(level, feet.add(0, 0.2, 0), rock, 10, 0.7);
        EarthParticles.crumble(level, feet.add(0, 0.3, 0), rock, 12);
    }

    // ------------------------------------------------------------------ shared

    /** Nothing to bind (no target, or the ground under it will not answer): a puff at the bender's feet. */
    static void fizzle(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.dust(level, at.add(0, 0.1, 0), ground, 5, 0.3);
        EarthParticles.crumble(level, at.add(0, 0.1, 0), ground, 4);
    }

    /** A release at full Jing: the ground answers in a wide ring round the bender. */
    static void jingRelease(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 2.0, 16);
    }
}
