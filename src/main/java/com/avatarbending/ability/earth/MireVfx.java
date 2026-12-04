package com.avatarbending.ability.earth;

import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import com.avatarbending.core.earth.MudStrandMath;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import com.avatarbending.registry.EarthBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every particle Mire (#7) emits - quicksand, thick mud, mudbending, the charge churn, and the
 * two earthbent blocks' own feedback - in ONE class so a later VFX toolkit can re-skin the family
 * here (ruling LB-1). The mud bolus's own flight trail and hit puff come from
 * {@code EarthConstructVfx} (it is an ordinary block construct carrying mud); the wet splat when it
 * bursts is here. P-14: vanilla block crumbs and falling dust of the actual blocks only - the
 * ground it was, the quicksand or mud it becomes.
 *
 * <p>Intent (earth spec #7: "the one earth form with a wet, churning quality"): the ground does
 * not crack, it <i>softens</i> - wet clods heave up and slump back across the whole patch, a low
 * ring of slurry spreads at its rim, and the patch keeps bubbling for a while after the cast;
 * whatever stands in it sinks with a slow sucking gurgle of grit around it.
 */
public final class MireVfx {
    private MireVfx() {}

    /** The wet stuff itself: Mire's own brown slurry (vanilla mud reads near-black at range). */
    static BlockState mud() {
        return EarthBlocks.QUICKSAND.get().defaultBlockState();
    }

    /**
     * The ground turning to quicksand or thick mud: wet clods of the old ground heave up from every
     * cell of the patch, the new surface spits grit, and a ring of slurry spreads around the rim.
     */
    static void liquefy(ServerLevel level, BlockPos centre, int radius, BlockState was, BlockState now) {
        Vec3 top = Vec3.atCenterOf(centre).add(0, 0.55, 0);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Vec3 c = top.add(dx, 0, dz);
                EarthParticles.chips(level, c, (dx + dz & 1) == 0 ? was : now, 3, 0.14);
                if (((dx * 3 + dz) & 3) == 0) EarthParticles.dust(level, c, mud(), 2, 0.3);
            }
        }
        EarthParticles.ring(level, top, now, radius + 0.7, 10 + 2 * radius);
        EarthParticles.ring(level, top, was, radius + 1.2, 8 + 2 * radius);
        EarthParticles.crumble(level, top.add(0, 0.2, 0), mud(), 8 + 4 * radius);
    }

    /** One bubble pass over a fresh patch (scheduled a few times after the cast): clods pop and slump. */
    static void churn(ServerLevel level, BlockPos centre, int radius, BlockState now, int pass) {
        Vec3 top = Vec3.atCenterOf(centre).add(0, 0.55, 0);
        int cells = 2 * radius + 1;
        for (int i = 0; i < 2 + radius; i++) {
            int k = (pass * 7 + i * 5) % (cells * cells);
            Vec3 c = top.add(k % cells - radius, 0, k / cells - radius);
            EarthParticles.chips(level, c, now, 3, 0.09);
            EarthParticles.chips(level, c, mud(), 2, 0.12);
        }
    }

    /** Hold-L churn: a ring of grit swirling inward over the aimed patch, tighter as the charge grows, plus the bender's palms over the ground. */
    static void chargeChurn(ServerLevel level, Vec3 patchTop, Vec3 feet, BlockState ground, int heldTicks, float charge) {
        double radius = 2.8 - 1.6 * charge;
        double spin = heldTicks * 0.45;
        int points = 6;
        for (int i = 0; i < points; i++) {
            double a = spin + (Math.PI * 2.0 * i) / points;
            Vec3 p = patchTop.add(Math.cos(a) * radius, 0.05, Math.sin(a) * radius);
            EarthParticles.chips(level, p, i % 2 == 0 ? ground : mud(), 3, 0.07);
        }
        // the centre heaves: wet clods thrown up, more and higher as the charge grows
        EarthParticles.chips(level, patchTop, mud(), 3 + Math.round(9 * charge), 0.08 + 0.14 * charge);
        EarthParticles.crumble(level, patchTop, ground, 2 + Math.round(6 * charge));
        if ((heldTicks & 3) == 0) EarthParticles.ring(level, patchTop, mud(), radius * 0.6, 8);
        if ((heldTicks & 7) == 0) EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 0.8, 6);
    }

    /** The falling bender plunging into the quicksand they just made: a big wet splash ring. */
    static void softLanding(ServerLevel level, BlockPos centre, BlockState now) {
        Vec3 top = Vec3.atCenterOf(centre).add(0, 0.55, 0);
        EarthParticles.ring(level, top, mud(), 1.6, 14);
        EarthParticles.ring(level, top, now, 2.2, 12);
        EarthParticles.dust(level, top, now, 12, 1.2);
    }

    /** Something inside quicksand: grit and slurry gurgling up around it as it sinks. */
    public static void sinking(ServerLevel level, Entity entity, BlockState quicksand) {
        Vec3 at = entity.position();
        // wet mud splashing up round the legs where the surface meets the body, plus bubbles popping through it
        Vec3 surface = new Vec3(at.x, Math.floor(at.y + 0.5) + 0.05, at.z);
        double legs = Math.max(0.1, Math.min(0.7, entity.getBbHeight() * 0.35));
        Vec3 knee = at.add(0, legs, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, quicksand), knee.x, knee.y, knee.z,
                6, entity.getBbWidth() * 0.45, 0.1, entity.getBbWidth() * 0.45, 0.12);
        EarthParticles.chips(level, surface, mud(), 3, 0.14);
        level.sendParticles(ParticleTypes.BUBBLE_POP, surface.x, surface.y, surface.z,
                3, entity.getBbWidth() * 0.5, 0.02, entity.getBbWidth() * 0.5, 0.01);
    }

    /** Horizontal distance squared the entity moved this tick (position based: a player's server-side motion is not reliable). */
    public static double crawlSpeedSqr(Entity entity) {
        double dx = entity.getX() - entity.xo, dz = entity.getZ() - entity.zo;
        return dx * dx + dz * dz;
    }

    private static final net.minecraft.core.particles.DustParticleOptions STRAND_BEAD =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.20f, 0.13f, 0.08f), 1.5f);

    /**
     * Thick mud stretching off a foot: a few particles strung along a sagging strand from the lifted
     * foot back to where it was stuck to the ground ({@link MudStrandMath}), glossy dark mud pulled thin.
     */
    public static void strands(ServerLevel level, Entity entity, BlockState mud, double groundY) {
        double vx = entity.getX() - entity.xo, vz = entity.getZ() - entity.zo;
        double side = entity.getBbWidth() * 0.22;
        double yaw = Math.toRadians(entity.getYRot());
        for (int leg = -1; leg <= 1; leg += 2) {
            double fx = entity.getX() - Math.cos(yaw) * side * leg;
            double fz = entity.getZ() - Math.sin(yaw) * side * leg;
            double[][] s = MudStrandMath.strand(fx, groundY + 0.5, fz, vx, vz, groundY + 0.02, 9);
            for (double[] p : s) {
                // a thick glossy thread: a sized dark dust bead with a crumb of the mud in it
                level.sendParticles(STRAND_BEAD, p[0], p[1], p[2], 1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, mud), p[0], p[1], p[2], 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (s.length > 0) {
                // the glob clinging to the lifted foot, pulled up with it
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, mud), fx, groundY + 0.55, fz, 2, 0.05, 0.05, 0.05, 0.02);
            }
        }
    }

    /**
     * A mud bolus slapping a creature: mud smeared up the body from the legs to the face, dripping
     * down it, with a spray off the front.
     */
    public static void splatOn(ServerLevel level, LivingEntity target) {
        double w = target.getBbWidth() * 0.5, h = target.getBbHeight();
        Vec3 at = target.position();
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, mud());
        level.sendParticles(crumb, at.x, at.y + h * 0.85, at.z, 14, w, 0.1, w, 0.08); // the face
        level.sendParticles(crumb, at.x, at.y + h * 0.55, at.z, 10, w, 0.25, w, 0.05); // the chest
        level.sendParticles(crumb, at.x, at.y + h * 0.2, at.z, 6, w, 0.2, w, 0.05); // the legs
        // drips sliding down the body
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, mud()), at.x, at.y + h * 0.9, at.z,
                10, w * 0.8, h * 0.25, w * 0.8, 0.0);
        EarthParticles.chips(level, at.add(0, h * 0.7, 0), mud(), 12, 0.3);
    }

    /** Thick mud underfoot: a squelch of wet clods. */
    public static void squelch(ServerLevel level, Vec3 at, BlockState mud) {
        EarthParticles.chips(level, at.add(0, 0.1, 0), mud, 5, 0.12);
        level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + 0.05, at.z, 2, 0.25, 0.02, 0.25, 0.01);
    }

    /** Thick mud slapping up out of the converted patch: heavy clods, no ring of dust (it is wet). */
    static void thickMud(ServerLevel level, BlockPos centre, BlockState was, BlockState mud) {
        Vec3 top = Vec3.atCenterOf(centre).add(0, 0.55, 0);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                EarthParticles.chips(level, top.add(dx, 0, dz), mud, 4, 0.16);
            }
        }
        EarthParticles.crumble(level, top.add(0, 0.3, 0), was, 10);
        EarthParticles.ring(level, top, mud, 1.8, 12);
    }

    /** Mudbending's gather: the ground is churned into a wet bolus that tears up with a spray of slurry. */
    static void gatherBolus(ServerLevel level, BlockPos source, Direction face, BlockState was) {
        Vec3 mouth = Vec3.atCenterOf(source).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        EarthParticles.crumble(level, mouth, was, 12);
        EarthParticles.chips(level, mouth, mud(), 12, 0.2);
        if (face == Direction.UP) EarthParticles.ring(level, mouth.add(0, 0.05, 0), mud(), 1.0, 10);
    }

    /** The bolus in flight: wet clods dripping off it. */
    static void bolusDrip(ServerLevel level, Vec3 centre, int tick) {
        // drops falling away from the blob (falling dust has gravity), a few clods thrown off behind it
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, mud()), centre.x, centre.y - 0.3, centre.z,
                2, 0.2, 0.05, 0.2, 0.0);
        if ((tick & 1) == 0) EarthParticles.chips(level, centre.add(0, -0.3, 0), mud(), 2, 0.03);
    }

    /** The bolus bursting (on a face, on the ground): a wide wet splat. */
    static void splat(ServerLevel level, Vec3 at) {
        EarthParticles.chips(level, at, mud(), 24, 0.32);
        EarthParticles.crumble(level, at, mud(), 16);
        EarthParticles.ring(level, at.add(0, -0.3, 0), mud(), 1.3, 12);
    }

    /** Nothing that can turn to mire in reach: a little dust at the feet. */
    static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 4, 0.3);
    }

    /** The shoved wall of mud: slurry sheeting off the lumps, drips falling, clods slapped up at the front. */
    static void surgeTrail(ServerLevel level, Vec3 front, Vec3 dir, int tick) {
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        for (int i = -1; i <= 1; i++) {
            Vec3 p = front.add(side.scale(i * 1.0)).add(0, 1.6 + 0.2 * ((tick + i) & 1), 0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, mud()), p.x, p.y, p.z,
                    2, 0.25, 0.1, 0.25, 0.0);
        }
        level.sendParticles(ParticleTypes.FALLING_WATER, front.x, front.y + 1.9, front.z, 2, 0.9, 0.05, 0.4, 0.0);
        if ((tick & 1) == 0) {
            EarthParticles.chips(level, front.add(dir.scale(0.7)).add(0, 0.5, 0), mud(), 3, 0.12);
            EarthParticles.chips(level, front.subtract(dir.scale(0.8)).add(0, 0.1, 0), Blocks.MUD.defaultBlockState(), 2, 0.05);
        }
        if (tick % 5 == 0) EarthParticles.ring(level, front.add(0, 0.1, 0), mud(), 1.6, 10);
    }

    /** The wall running out: the lumps slump and spread, a wet splat on the ground. */
    static void surgeSlump(ServerLevel level, Vec3 front, Vec3 dir, int tick) {
        EarthParticles.chips(level, front.add(0, 0.6, 0), mud(), 6, 0.18);
        EarthParticles.dust(level, front.add(0, 0.4, 0), mud(), 3, 0.9);
        if (tick == 0) {
            EarthParticles.ring(level, front.add(0, 0.1, 0), mud(), 2.0, 14);
            EarthParticles.crumble(level, front.add(0, 0.6, 0), Blocks.MUD.defaultBlockState(), 14);
        }
    }

    /** The mud heaving up under the bender: a ring of slurry at the base and clods thrown off the rim. */
    static void mesaHeave(ServerLevel level, Vec3 base, int tick) {
        EarthParticles.ring(level, base.add(0, 0.2 + 0.2 * tick, 0), mud(), 1.8, 14);
        EarthParticles.chips(level, base.add(0, 0.3, 0), mud(), 4, 0.2);
        level.sendParticles(ParticleTypes.FALLING_WATER, base.x, base.y + 0.6 + 0.2 * tick, base.z, 3, 1.3, 0.05, 1.3, 0.0);
    }

    /** The mesa slumping back into the pool. */
    static void mesaSlump(ServerLevel level, Vec3 base) {
        EarthParticles.crumble(level, base.add(0, 1.0, 0), Blocks.MUD.defaultBlockState(), 20);
        EarthParticles.chips(level, base.add(0, 1.4, 0), mud(), 20, 0.28);
        EarthParticles.ring(level, base.add(0, 0.2, 0), mud(), 2.2, 16);
    }
}
