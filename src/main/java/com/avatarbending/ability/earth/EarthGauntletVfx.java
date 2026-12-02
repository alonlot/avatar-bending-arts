package com.avatarbending.ability.earth;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Earth Gauntlet (#4) emits, in ONE class (LB-1). P-14: the actual block's vanilla
 * crumbs and dust only; the rock on the fists is {@code RockBindingConstruct} GAUNTLET(S), drawn on
 * the arms by {@code EarthGauntletLayer} (P-15), the glyphs are real blocks, the writing pebbles are small block display pieces.
 *
 * <p>Intent (earth spec #4): the rock climbs out of the ground onto the fist (a column of grit from
 * the feet to the hand, a dust ring at the feet); the punch lands with a crunch of chips and a dust
 * burst, heavier with both gauntlets (a crack ring under the target); etching is quiet and precise -
 * a thin line of dust drawn across the stone without touching it, then a small spit of chips as the
 * mark bites in, and a dark flare when a glyph is armed; earth writing sets each pebble piece down with a
 * puff of dust, letter by letter.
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

    /** Grit never rises above the elbow: this many blocks above the feet at most (clear of the chest, face and head). */
    static final double GRIT_CEILING = 0.45;

    /** Grit count while holding: about half the old density. */
    static int gritCount(float charge) {
        return 1 + Math.round(1.5f * charge);
    }

    /** {@code y} limited to the grit ceiling above {@code feetY}. */
    static double belowElbow(double feetY, double y) {
        return Math.min(y, feetY + GRIT_CEILING);
    }

    /** The hold: grit climbing from the ground onto the fists (kept below the elbow), a dust ring at the feet. */
    static void gathering(ServerLevel level, ServerPlayer p, BlockState rock, float charge, int held) {
        Vec3 feet = p.position().add(0, 0.05, 0);
        for (boolean right : new boolean[]{true, false}) {
            Vec3 hand = fist(p, right);
            hand = new Vec3(hand.x, belowElbow(p.getY(), hand.y - 0.5), hand.z);
            double t = (held % 6) / 6.0;
            // the grit only climbs to knee height: the fist itself stays clear so the stone reads
            Vec3 along = feet.add(hand.subtract(feet).scale(t * 0.4));
            // zero speed: the crumbs sit and fall instead of being thrown up past the face
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                    net.minecraft.core.particles.ParticleTypes.BLOCK, rock),
                    along.x, along.y, along.z, gritCount(charge), 0.15, 0.03, 0.15, 0.0);
        }
        if (held % 8 == 0) EarthParticles.ring(level, feet, rock, 0.7 + 0.3 * charge, 8);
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

    /** A pebble piece pops up out of the ground. */
    static void pebble(ServerLevel level, Vec3 base, BlockState floor) {
        EarthParticles.dust(level, base.add(0, 0.05, 0), floor, 2, 0.12);
    }

    /** A piece of writing crumbles away. */
    static void crumbleAway(ServerLevel level, Vec3 base, BlockState piece) {
        EarthParticles.crumble(level, base.add(0, 0.1, 0), piece, 3);
    }

    /** Nothing to bend: a little dust at the bender's feet. */
    static void fizzle(ServerLevel level, Vec3 at, BlockState ground) {
        EarthParticles.dust(level, at.add(0, 0.1, 0), ground, 5, 0.3);
    }

    // ------------------------------------------------------------------ VFX toolkit layer (engine sprites, shake, decals)

    /** How long an etched crack mark or a punch crack stays on the stone, ticks. */
    static final int MARK_TICKS = 1200;

    /** Sends {@code spec} from {@code p}'s emitter (a later, non-cast-start effect when outside the cast). */
    static void emit(ServerPlayer p, String abilityId, VfxSpec spec) {
        new ServerVfxEmitter(p, new ResourceLocation(abilityId)).play(spec);
    }

    /** The punch lands: tumbling debris and settling dust from the body, a camera jolt; both gauntlets crack the ground. */
    static VfxSpec impactSpec(Vec3 chest, Vec3 feet, boolean both) {
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(chest, 0.2f).sprite(VfxSprite.DEBRIS.id()).count(both ? 18 : 10)
                        .speed(both ? 0.3f : 0.22f).scale(1.1f).lifetime(24).ramp(VfxRamp.SMOKE).emissive(0f))
                .emitter(VfxSpec.Emitter.sphere(chest, 0.35f).sprite(VfxSprite.DUST.id()).count(both ? 12 : 7)
                        .speed(0.05f).scale(1.3f).lifetime(32).ramp(VfxRamp.SMOKE).emissive(0f))
                .shake(chest, both ? 0.4f : 0.2f, both ? 10f : 6f);
        if (both) {
            b.decal(feet.add(0, 0.02, 0), new Vec3(0, 1, 0), 1.1f, DecalKind.CRACK, MARK_TICKS)
                    .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), new Vec3(0, 1, 0), 1.0f)
                            .sprite(VfxSprite.DUST.id()).count(12).speed(0.06f).scale(1.4f).lifetime(30)
                            .ramp(VfxRamp.SMOKE).emissive(0f));
        }
        return b.build();
    }

    /** The rock climbs onto the fist(s) at the cast: dust and chips at the feet. */
    static VfxSpec sheatheSpec(Vec3 feet) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.8f).sprite(VfxSprite.DUST.id())
                        .count(8).speed(0.04f).scale(1.1f).lifetime(24).ramp(VfxRamp.SMOKE).emissive(0f))
                .build();
    }

    /** The etched mark: a crack decal laid on the carved face (a sigil), larger and darker for an armed glyph. */
    static VfxSpec markSpec(BlockPos pos, Direction face, boolean glyph) {
        Vec3 n = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
        Vec3 at = Vec3.atCenterOf(pos).add(n.scale(0.505));
        VfxSpec.Builder b = VfxSpec.builder().decal(at, n, glyph ? 0.5f : 0.38f, DecalKind.CRACK, MARK_TICKS)
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f).sprite(VfxSprite.DEBRIS.id()).count(glyph ? 8 : 5)
                        .speed(0.08f).scale(0.7f).lifetime(16).ramp(VfxRamp.SMOKE).emissive(0f));
        if (glyph) b.shake(at, 0.08f, 4f);
        return b.build();
    }

    /**
     * One tick of the glowing groove drawing itself along the sigil path: pale sand sparks lit along the stretch between
     * the fractions {@code from} and {@code to} of the path, on the carved face, that glow for a few ticks.
     */
    static VfxSpec grooveSpec(BlockPos pos, Direction face, double from, double to) {
        Vec3 at = Vec3.atCenterOf(pos).add(face.getStepX() * 0.51, face.getStepY() * 0.51, face.getStepZ() * 0.51);
        VfxSpec.Builder b = VfxSpec.builder();
        int n = 0;
        for (double[] uv : com.avatarbending.core.earth.EtchGroove.samples(from, to, 0.1)) {
            if (n++ >= 12) break;
            double[] w = com.avatarbending.core.earth.EtchGroove.toWorld(uv[0], uv[1], face.getStepX(), face.getStepY(), face.getStepZ());
            // the cut itself: a dark groove that stays and grows along the path, with the sand glow on top of it
            b.emitter(VfxSpec.Emitter.sphere(at.add(w[0], w[1], w[2]), 0.02f).sprite(VfxSprite.DEBRIS.id()).count(1)
                    .speed(0.0f).scale(0.55f).lifetime(20).ramp(VfxRamp.EARTH_DARK).emissive(0f));
            b.emitter(VfxSpec.Emitter.sphere(at.add(w[0], w[1], w[2]), 0.02f).sprite(VfxSprite.SPARK.id()).count(1)
                    .speed(0.0f).scale(0.9f).lifetime(16).ramp(VfxRamp.EARTH_SAND).emissive(1f));
        }
        return b.build();
    }

    /** A letter of pebbles pops up: dust puffs off each raised pebble. */
    static VfxSpec letterSpec(java.util.List<BlockPos> raised) {
        VfxSpec.Builder b = VfxSpec.builder();
        int n = 0;
        for (BlockPos p : raised) {
            if (n++ >= 8) break;
            b.emitter(VfxSpec.Emitter.sphere(Vec3.atCenterOf(p).add(0, -0.3, 0), 0.25f).sprite(VfxSprite.DUST.id())
                    .count(3).speed(0.04f).scale(0.9f).lifetime(20).ramp(VfxRamp.SMOKE).emissive(0f));
        }
        return b.build();
    }
}
