package com.avatarbending.ability.earth;

import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Earth Gauntlet (#4) emits, in ONE class (LB-1). P-14: the actual block's vanilla
 * crumbs and dust only; the rock on the fists is {@code RockBindingConstruct} GAUNTLET(S), drawn on
 * the arms by {@code EarthGauntletLayer} (P-15), the pebbles and glyphs are real blocks.
 *
 * <p>Intent (earth spec #4): the rock climbs out of the ground onto the fist (a column of grit from
 * the feet to the hand, a dust ring at the feet); the punch lands with a crunch of chips and a dust
 * burst, heavier with both gauntlets (a crack ring under the target); etching is quiet and precise -
 * a thin line of dust drawn across the stone without touching it, then a small spit of chips as the
 * mark bites in, and a dark flare when a glyph is armed; earth writing raises each pebble with a pop
 * of grit, letter by letter.
 */
final class EarthGauntletVfx {
    private EarthGauntletVfx() {}

    /** Where a bender's fist is, roughly (for particles only): forward of the chest, to the right. */
    static Vec3 fist(ServerPlayer p, boolean right) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x).scale(right ? -0.35 : 0.35);
        return p.position().add(0, 1.05, 0).add(flat.scale(0.45)).add(side);
    }

    /** The hold: grit climbing from the ground onto the fists, a dust ring at the feet. */
    static void gathering(ServerLevel level, ServerPlayer p, BlockState rock, float charge, int held) {
        Vec3 feet = p.position().add(0, 0.05, 0);
        for (boolean right : new boolean[]{true, false}) {
            Vec3 hand = fist(p, right);
            double t = (held % 6) / 6.0;
            Vec3 along = feet.add(hand.subtract(feet).scale(t));
            EarthParticles.crumble(level, along, rock, 3 + Math.round(3 * charge));
            EarthParticles.dust(level, hand, rock, 2, 0.12);
        }
        if (held % 4 == 0) EarthParticles.ring(level, feet, rock, 0.7 + 0.3 * charge, 8);
    }

    /** The rock forms on the fist at the cast: a burst of grit at the hand(s) and a ring at the feet. */
    static void sheathe(ServerLevel level, ServerPlayer p, BlockState rock, boolean both) {
        EarthParticles.chips(level, fist(p, true), rock, 10, 0.12);
        if (both) EarthParticles.chips(level, fist(p, false), rock, 10, 0.12);
        EarthParticles.ring(level, p.position().add(0, 0.05, 0), rock, 0.9, 10);
        EarthParticles.dust(level, p.position().add(0, 0.2, 0), rock, 6, 0.5);
    }

    /** The punch lands: chips and a dust burst at the body; both gauntlets crack the ground under it too. */
    static void impact(ServerLevel level, Vec3 chest, Vec3 feet, BlockState rock, boolean both) {
        EarthParticles.chips(level, chest, rock, both ? 24 : 16, both ? 0.45 : 0.32);
        EarthParticles.dust(level, chest, rock, both ? 14 : 8, 0.5);
        if (both) EarthParticles.ring(level, feet.add(0, 0.05, 0), rock, 1.2, 14);
    }

    /** A punch into the air: a short puff of grit off the knuckles. */
    static void whiff(ServerLevel level, Vec3 fist, BlockState rock) {
        EarthParticles.dust(level, fist, rock, 5, 0.25);
    }

    /** The gauntlets fall away when their time is up. */
    static void shed(ServerLevel level, ServerPlayer p, BlockState rock, boolean both) {
        EarthParticles.crumble(level, fist(p, true), rock, 8);
        if (both) EarthParticles.crumble(level, fist(p, false), rock, 8);
    }

    // ------------------------------------------------------------------ earth etching

    /** One stroke of the two fingers: a thin line of dust traced across the top of the stone. */
    static void trace(ServerLevel level, BlockPos pos, Direction face, BlockState rock, int stroke) {
        Vec3 c = Vec3.atCenterOf(pos).add(face.getStepX() * 0.52, face.getStepY() * 0.52, face.getStepZ() * 0.52);
        double off = -0.35 + 0.35 * stroke;
        Vec3 a = face.getAxis().isVertical() ? c.add(off, 0, -0.35 + 0.23 * stroke) : c.add(0, off, 0);
        EarthParticles.dust(level, a, rock, 4, 0.05);
        EarthParticles.chips(level, a, rock, 3, 0.04);
    }

    /** The mark bites in: the claim sigil appears with a spit of chips. */
    static void carved(ServerLevel level, BlockPos pos, Direction face, BlockState rock) {
        Vec3 c = Vec3.atCenterOf(pos).add(face.getStepX() * 0.55, face.getStepY() * 0.55, face.getStepZ() * 0.55);
        EarthParticles.chips(level, c, rock, 12, 0.15);
        EarthParticles.dust(level, c, rock, 6, 0.3);
    }

    /** A glyph is armed: a dark flare of grit and a tight ring on the stone. */
    static void armed(ServerLevel level, BlockPos pos, BlockState glyph) {
        Vec3 top = Vec3.atCenterOf(pos).add(0, 0.55, 0);
        EarthParticles.chips(level, top, glyph, 18, 0.25);
        EarthParticles.ring(level, top, glyph, 0.6, 10);
    }

    // ------------------------------------------------------------------ earth writing

    /** A pebble pops up out of the ground. */
    static void pebble(ServerLevel level, BlockPos raised, BlockState rock) {
        Vec3 c = Vec3.atCenterOf(raised);
        EarthParticles.crumble(level, c.add(0, 0.5, 0), rock, 5);
        EarthParticles.dust(level, c.add(0, -0.4, 0), rock, 3, 0.4);
    }

    /** Nothing to bend: a little dust at the bender's feet. */
    static void fizzle(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.dust(level, at.add(0, 0.1, 0), ground, 5, 0.3);
    }
}
