package com.avatarbending.world.earth;

import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.earth.EarthWavePalisade;
import com.avatarbending.primitive.DecalKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Every particle Earth Wave (#8) emits, in ONE class so a later VFX toolkit can re-skin the family
 * here without touching its rules. P-14: only the actual blocks' vanilla crumbs and falling dust;
 * the crest itself is drawn from the ground's own block models by {@code EarthWaveRenderer}.
 *
 * <p>Intent (earth spec 2 and 8, canon earth skating): while L is held the ground under the
 * bender swells - grit churning out of a ring around the feet and a lip of chips building in front.
 * Riding, the crest churns: crumbs boil up off its front lip, dust sprays out behind and to the
 * sides, the ground it rolls onto spits grit. A creature in the way is struck in a burst of chips.
 * The outward surge is a wider, angrier crest that ends in a berm thrown up in a debris fan. The
 * elevator grinds chips and dust off the face it slides up; stair folding sends a cascade of grit
 * and dust down the folded flight.
 *
 * <p>VFX toolkit (merged from dev): a low camera rumble for anyone near a riding wave and a
 * climbing elevator, a heavy jolt and a crack decal where the surge or a crest breaks against
 * earth. Rock stays block models and vanilla block dust (P-14/P-15); only shake and cracks come
 * from the toolkit, and only from here.
 */
public final class EarthWaveVfx {
    /** Most directional crumbs one call throws (each is one particle packet). */
    static final int MAX_THROWN = 10;

    private EarthWaveVfx() {}

    // ------------------------------------------------------------------ hold L (the wave gathering)

    /**
     * One tick of the hold: the ground under the feet swells. A ring of grit churning around the
     * feet that widens with the hold, dust lifting, and from {@code lipFrom} a lip of chips building
     * up in front, along the look.
     */
    public static void swell(ServerLevel level, Vec3 feet, Vec3 look, BlockState ground, int ticksHeld, float charge,
                             int lipFrom) {
        if (ground.isAir()) return;
        RandomSource r = level.random;
        double radius = 0.7 + 1.1 * charge;
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        // grit hopping up out of a ring that widens with the hold (directed: they arc up and fall back)
        int hops = 4 + (int) (6 * charge);
        for (int i = 0; i < hops; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = radius * (0.6 + 0.4 * r.nextDouble());
            level.sendParticles(crumb, feet.x + Math.cos(a) * d, feet.y + 0.05, feet.z + Math.sin(a) * d, 0,
                    Math.cos(a) * 0.15, 0.7 + 0.5 * charge, Math.sin(a) * 0.15, 1.0);
        }
        if ((ticksHeld & 1) == 0) EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, radius, 8 + (int) (8 * charge));
        EarthParticles.dust(level, feet.add(0, 0.25, 0), ground, 6 + (int) (10 * charge), 0.5 + 0.5 * charge);
        level.sendParticles(crumb, feet.x, feet.y + 0.05, feet.z, 8 + (int) (10 * charge), radius * 0.6, 0.02,
                radius * 0.6, 0.08);
        if (ticksHeld >= lipFrom) {
            Vec3 lip = feet.add(look.scale(1.0)).add(0, 0.1, 0);
            throwUp(level, lip, ground, 4 + (int) (6 * charge), 1.0 + 0.6 * charge);
            EarthParticles.chips(level, lip, ground, 6, 0.15);
            EarthParticles.dust(level, lip.add(0, 0.3, 0), ground, 4, 0.4);
        }
    }

    /** The release: the wave heaves up under the bender - grit burst, a dust ring, chips flung up. */
    public static void launch(ServerLevel level, Vec3 feet, BlockState ground, float scale) {
        EarthParticles.crumble(level, feet.add(0, 0.3, 0), ground, 18);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.1 * scale, 12);
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.9 * scale, 16);
        EarthParticles.dust(level, feet.add(0, 0.4, 0), ground, 12, 0.8);
        throwUp(level, feet.add(0, 0.4, 0), ground, 8, 1.2);
    }

    /** Nothing to ride (no earth underfoot): dust kicked at the feet. */
    public static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 5, 0.4);
    }

    // ------------------------------------------------------------------ the ride

    /**
     * One tick of riding: the crest churns. Crumbs boil up off the front lip (thrown forward and up),
     * a dust spray fans out behind and to both sides, chunks of the trail tumble in its wake.
     */
    public static void crest(ServerLevel level, Vec3 pos, Vec3 heading, BlockState crest, BlockState trail,
                             float scale, double speed, int tick) {
        if (crest.isAir()) return;
        RandomSource r = level.random;
        double h = 0.8 * scale;
        Vec3 lip = pos.add(heading.scale(0.75 * scale)).add(0, h * 0.7, 0);
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, crest);
        int boil = 2 + (int) Math.round(speed * 8);
        for (int i = 0; i < Math.min(boil, MAX_THROWN); i++) {
            double jx = (r.nextDouble() - 0.5) * 0.7 * scale;
            double jz = (r.nextDouble() - 0.5) * 0.7 * scale;
            level.sendParticles(crumb, lip.x + jx, lip.y, lip.z + jz, 0,
                    heading.x * 0.6 + jx, 0.9, heading.z * 0.6 + jz, 1.0);
        }
        Vec3 side = new Vec3(heading.z, 0, -heading.x);
        Vec3 back = pos.subtract(heading.scale(0.9 * scale)).add(0, 0.25, 0);
        // dust spray behind and out to both sides (directed: it streams away from the crest)
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, trail.isAir() ? crest : trail);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 at = back.add(side.scale(0.55 * s * scale));
            level.sendParticles(dust, at.x, at.y, at.z, 3, 0.25, 0.15, 0.25, 0.0);
            level.sendParticles(crumb, at.x, at.y, at.z, 0, side.x * s * 0.6 - heading.x * 0.5, 0.55,
                    side.z * s * 0.6 - heading.z * 0.5, 1.0);
        }
        EarthParticles.dust(level, back.subtract(heading.scale(0.6)), trail.isAir() ? crest : trail, 4, 0.45 * scale);
        if ((tick & 1) == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, trail.isAir() ? crest : trail),
                    back.x, back.y, back.z, 4, 0.35 * scale, 0.1, 0.35 * scale, 0.08);
        }
    }

    /** The ground the crest rolls onto: grit spat out of it. */
    public static void churn(ServerLevel level, BlockPos ground, BlockState state) {
        if (state.isAir()) return;
        Vec3 top = Vec3.atCenterOf(ground).add(0, 0.52, 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), top.x, top.y, top.z,
                6, 0.4, 0.02, 0.4, 0.1);
    }

    /** A creature bumped aside by the ridden crest. */
    public static void bump(ServerLevel level, Vec3 at, BlockState state) {
        EarthParticles.chips(level, at, state, 14, 0.25);
        EarthParticles.dust(level, at, state, 6, 0.4);
    }

    /** The crest breaking up (dismount, Concentration lost, ride over): it slumps into a heap of grit. */
    public static void collapse(ServerLevel level, Vec3 pos, BlockState crest, BlockState trail, float scale) {
        EarthParticles.crumble(level, pos.add(0, 0.4 * scale, 0), crest, 22);
        EarthParticles.crumble(level, pos.add(0, 0.2, 0), trail, 10);
        EarthParticles.dust(level, pos.add(0, 0.3, 0), crest, 14, 0.7 * scale);
        EarthParticles.ring(level, pos.add(0, 0.05, 0), crest, 1.2 * scale, 12);
        throwUp(level, pos.add(0, 0.6 * scale, 0), crest, 6, 0.8);
    }

    /** Rock striking something hard (a wall ahead, a creature hit by the surge): debris and a dust burst. */
    public static void impact(ServerLevel level, Vec3 at, BlockState state) {
        EarthParticles.chips(level, at, state, 30, 0.4);
        EarthParticles.dust(level, at, state, 16, 0.6);
        throwUp(level, at, state, 8, 1.3);
    }

    // ------------------------------------------------------------------ outward surge (R)

    /** The outward push: a fan of grit thrown ahead along the ground from the bender's feet. */
    public static void push(ServerLevel level, Vec3 feet, Vec3 dir, BlockState ground) {
        if (ground.isAir()) return;
        EarthParticles.ring(level, feet.add(0, 0.05, 0), ground, 1.0, 10);
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        RandomSource r = level.random;
        for (int i = 0; i < MAX_THROWN; i++) {
            double spread = (r.nextDouble() - 0.5) * 0.9;
            level.sendParticles(crumb, feet.x + dir.x * 0.8, feet.y + 0.2, feet.z + dir.z * 0.8, 0,
                    dir.x + dir.z * spread, 0.5, dir.z - dir.x * spread, 1.0);
        }
        EarthParticles.dust(level, feet.add(dir.scale(1.2)).add(0, 0.2, 0), ground, 10, 0.7);
    }

    /** True when the source is loose (gravel, sand, coal, soul sand): the crest is a sheet of block particles. */
    public static boolean loose(BlockState state) {
        return EarthWavePalisade.isLoose(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
    }

    /** One tick of the surge's three-wide crest racing over the ground. */
    public static void surge(ServerLevel level, Vec3 pos, Vec3 heading, BlockState state, int tick) {
        if (state.isAir()) return;
        Vec3 side = new Vec3(heading.z, 0, -heading.x);
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        boolean loose = loose(state);
        for (int w = -1; w <= 1; w++) {
            Vec3 c = pos.add(side.scale(w * 1.0));
            Vec3 lip = c.add(heading.scale(0.6)).add(0, 0.8, 0);
            level.sendParticles(crumb, lip.x, lip.y, lip.z, 0, heading.x * 0.5, 0.9, heading.z * 0.5, 1.0);
            level.sendParticles(crumb, lip.x, lip.y, lip.z, 3, 0.35, 0.2, 0.35, 0.1);
            EarthParticles.dust(level, c.subtract(heading.scale(0.8)).add(0, 0.3, 0), state, 3, 0.45);
            if (loose) looseChips(level, c.add(heading.scale(EarthWavePalisade.sheetForward(3.2f))), heading, state, tick);
        }
        if (loose) looseSheet(level, pos, heading, side, state);
        if ((tick & 1) == 0) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 flank = pos.add(side.scale(1.7 * s)).add(0, 0.3, 0);
                level.sendParticles(crumb, flank.x, flank.y, flank.z, 0, side.x * s * 0.7, 0.6, side.z * s * 0.7, 1.0);
            }
        }
    }

    /**
     * A loose source's crest: a forward-leaning sheet of block particles 3 to 4 blocks high across the three
     * crests, each row shifted ahead with its height so the whole sheet leans over like a breaking wave.
     */
    private static void looseSheet(ServerLevel level, Vec3 pos, Vec3 heading, Vec3 side, BlockState state) {
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        int rows = 8;
        double dx = 0.25 + Math.abs(side.x) * 1.5, dz = 0.25 + Math.abs(side.z) * 1.5;
        for (int row = 0; row < rows; row++) {
            float h = EarthWavePalisade.sheetLayerHeight(row, rows);
            Vec3 at = pos.add(heading.scale(0.3 + EarthWavePalisade.sheetForward(h) * 0.6)).add(0, h, 0);
            level.sendParticles(crumb, at.x, at.y, at.z, 12, dx, 0.12, dz, 0.0);
        }
    }

    /** Loose chips spraying forward off the leading edge of the crest (the rubble breaking over the top). */
    private static void looseChips(ServerLevel level, Vec3 top, Vec3 heading, BlockState state, int tick) {
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        RandomSource r = level.random;
        for (int i = 0; i < 3; i++) {
            double jx = (r.nextDouble() - 0.5) * 0.6, jz = (r.nextDouble() - 0.5) * 0.6;
            level.sendParticles(crumb, top.x + jx, top.y, top.z + jz, 0,
                    heading.x * 0.7 + jx, 0.25 + r.nextDouble() * 0.3, heading.z * 0.7 + jz, 1.0);
        }
    }

    /** One tick of the Dai Li palisade sweeping over the ground: dust at the feet of the planks, chips off the points. */
    public static void palisade(ServerLevel level, Vec3 pos, Vec3 heading, BlockState state, int tick) {
        if (state.isAir()) return;
        Vec3 side = new Vec3(heading.z, 0, -heading.x);
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        RandomSource r = level.random;
        for (int i = 0; i < EarthWavePalisade.PLANKS; i++) {
            float off = EarthWavePalisade.offset(i);
            Vec3 foot = pos.add(side.scale(off));
            EarthParticles.dust(level, foot.subtract(heading.scale(0.5)).add(0, 0.25, 0), state, 2, 0.4);
            if ((tick + i) % 3 == 0) {
                Vec3 tip = foot.add(heading.scale(EarthWavePalisade.topLean(i))).add(0, EarthWavePalisade.height(i), 0);
                level.sendParticles(crumb, tip.x, tip.y, tip.z, 0, heading.x * 0.3 + (r.nextDouble() - 0.5) * 0.2, 0.15,
                        heading.z * 0.3 + (r.nextDouble() - 0.5) * 0.2, 1.0);
            }
        }
        if ((tick & 1) == 0) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 flank = pos.add(side.scale((EarthWavePalisade.REACH_HALF + 0.2) * s)).add(0, 0.3, 0);
                level.sendParticles(crumb, flank.x, flank.y, flank.z, 0, side.x * s * 0.7, 0.6, side.z * s * 0.7, 1.0);
            }
        }
    }

    /** The surge ends: a berm column thrown up, a fan of debris off its face. */
    public static void berm(ServerLevel level, BlockPos foot, int height, BlockState state, Vec3 heading) {
        Vec3 top = Vec3.atCenterOf(foot.above(height)).add(0, 0.5, 0);
        throwUp(level, top, state, 6, 1.4);
        EarthParticles.chips(level, top, state, 14, 0.3);
        for (int y = 1; y <= height; y++) {
            Vec3 c = Vec3.atCenterOf(foot.above(y)).subtract(heading.scale(0.6));
            EarthParticles.dust(level, c, state, 8, 0.45);
        }
        EarthParticles.ring(level, Vec3.atCenterOf(foot).add(0, 0.55, 0), state, 1.4, 10);
    }

    // ------------------------------------------------------------------ earth elevator / stair folding (shift)

    /** The chunk under the feet breaking loose: a seam of grit around it and a dust ring. */
    public static void loosen(ServerLevel level, BlockPos chunk, BlockState state) {
        Vec3 top = Vec3.atCenterOf(chunk).add(0, 0.52, 0);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Vec3 seam = top.add(d.getStepX() * 0.5, 0, d.getStepZ() * 0.5);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), seam.x, seam.y, seam.z,
                    4, 0.25, 0.02, 0.25, 0.08);
        }
        EarthParticles.ring(level, top, state, 1.0, 12);
        EarthParticles.dust(level, top, state, 8, 0.5);
    }

    /**
     * One tick of the chunk grinding up the face: chips torn off the face where the chunk's edge
     * scrapes it, dust pouring down the face below, grit falling off the chunk's underside.
     */
    public static void grind(ServerLevel level, BlockPos faceCell, Direction face, BlockState faceState,
                             BlockState chunk, double topY, int tick) {
        double x = faceCell.getX() + 0.5 - face.getStepX() * 0.52;
        double z = faceCell.getZ() + 0.5 - face.getStepZ() * 0.52;
        BlockState scraped = faceState.isAir() ? chunk : faceState;
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, scraped);
        double tx = face.getStepZ() * 0.45, tz = face.getStepX() * 0.45; // along the face
        level.sendParticles(crumb, x, topY - 0.05, z, 6, tx, 0.05, tz, 0.12);
        level.sendParticles(crumb, x, topY - 0.1, z, 0, -face.getStepX() * 0.6, 0.4, -face.getStepZ() * 0.6, 1.0);
        EarthParticles.dust(level, new Vec3(x, topY - 0.8, z), scraped, 4, 0.3);
        EarthParticles.dust(level, new Vec3(x - face.getStepX() * 0.5, topY - 1.0, z - face.getStepZ() * 0.5), chunk, 3, 0.3);
        if ((tick & 1) == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chunk),
                    x - face.getStepX() * 0.5, topY - 1.0, z - face.getStepZ() * 0.5, 3, 0.3, 0.05, 0.3, 0.02);
        }
    }

    /** The elevator sets into the face at the top: grit out of the seams, a dust puff. */
    public static void arrive(ServerLevel level, Vec3 top, Direction face, BlockState chunk) {
        EarthParticles.chips(level, top.subtract(0, 0.5, 0), chunk, 16, 0.2);
        EarthParticles.dust(level, top, chunk, 8, 0.6);
        EarthParticles.ring(level, top.add(0, 0.02, 0), chunk, 0.9, 10);
    }

    /** One step of a staircase folding flat: the riser crumbles, dust pours down the flight. */
    public static void fold(ServerLevel level, BlockPos stair, BlockState was) {
        Vec3 c = Vec3.atCenterOf(stair);
        // A short grind at the cell: dust and a few crumbs on the spot, nothing thrown.
        EarthParticles.crumble(level, c.add(0, 0.3, 0), was, 8);
        EarthParticles.dust(level, c.add(0, 0.2, 0), was, 14, 0.6);
    }

    /** The whole flight settled: a long dust fall along every folded step. */
    public static void folded(ServerLevel level, List<BlockPos> steps, List<BlockState> was) {
        for (int i = 0; i < steps.size(); i++) {
            EarthParticles.dust(level, Vec3.atCenterOf(steps.get(i)).add(0, 0.1, 0), was.get(i), 4, 0.6);
        }
    }

    // ------------------------------------------------------------------ VFX toolkit: shake and cracks

    /** The ride's rumble: a low, wide camera tremor around the crest (sent every few ticks). */
    public static void rumble(VfxEmitter emitter, Vec3 at, double speed) {
        float strength = (float) Math.max(0.04, Math.min(0.14, 0.04 + speed * 0.22));
        emitter.play(VfxSpec.builder().shake(at, strength, 7f).build());
    }

    /** The elevator grinding up a face: a fine tremor for whoever is near. */
    public static void grindRumble(VfxEmitter emitter, Vec3 at) {
        emitter.play(VfxSpec.builder().shake(at, 0.07f, 5f).build());
    }

    /**
     * Rock slamming into earth (the surge's berm, a creature it throws, a crest breaking on a
     * wall): a camera jolt scaled by {@code power} (0..1) and, when {@code ground} is given, a crack
     * spreading on the ground's top face.
     */
    public static void slam(VfxEmitter emitter, Vec3 at, float power, BlockPos ground) {
        float p = Math.max(0f, Math.min(1f, power));
        VfxSpec.Builder b = VfxSpec.builder().shake(at, 0.15f + 0.3f * p, 9f + 9f * p, VfxSpec.ShakeKind.LANDING);
        if (ground != null) {
            b.decal(Vec3.atCenterOf(ground).add(0, 0.5, 0), new Vec3(0, 1, 0), 0.7f + 0.8f * p, DecalKind.CRACK, 400);
        }
        emitter.play(b.build());
    }

    // ------------------------------------------------------------------ primitives

    /** Crumbs thrown upward from {@code at} (count 0 = a directed particle that arcs and falls back). */
    private static void throwUp(ServerLevel level, Vec3 at, BlockState state, int n, double up) {
        if (state.isAir()) return;
        RandomSource r = level.random;
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < Math.min(n, MAX_THROWN); i++) {
            double dx = (r.nextDouble() - 0.5) * 0.6;
            double dz = (r.nextDouble() - 0.5) * 0.6;
            level.sendParticles(crumb, at.x + dx * 0.5, at.y, at.z + dz * 0.5, 0, dx, up, dz, 1.0);
        }
    }
}
