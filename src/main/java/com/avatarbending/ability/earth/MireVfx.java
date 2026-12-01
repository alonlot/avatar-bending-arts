package com.avatarbending.ability.earth;

import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import com.avatarbending.registry.EarthBlocks;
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
    public static void sinking(ServerLevel level, Vec3 at, BlockState quicksand) {
        EarthParticles.chips(level, at.add(0, 0.2, 0), quicksand, 4, 0.07);
        EarthParticles.chips(level, at.add(0, 0.2, 0), mud(), 2, 0.1);
    }

    /** Thick mud underfoot: a squelch of wet clods. */
    public static void squelch(ServerLevel level, Vec3 at, BlockState mud) {
        EarthParticles.chips(level, at.add(0, 0.1, 0), mud, 5, 0.12);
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
        EarthParticles.chips(level, centre.add(0, -0.4, 0), mud(), 2, 0.03);
        if ((tick & 1) == 0) EarthParticles.dust(level, centre, mud(), 2, 0.25);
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
}
