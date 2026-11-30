package com.avatarbending.ability.earth;

import com.avatarbending.world.earth.EarthParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;

import java.util.ArrayList;
import java.util.List;

/**
 * Every particle Sand Spout (#11) emits - the whirling column, the ridden spout's slump and
 * collapse, the charge whirl, compaction's squeeze and footing - in ONE class so a later VFX
 * toolkit can re-skin the family here (ruling LB-1). P-14: vanilla crumbs and falling dust of the
 * actual sand (sand or red sand) and of the sandstone it compacts into.
 *
 * <p>Intent (earth spec #11: sand "travels in flows", the style is closer to air and water): sand
 * is never thrown as grit chips here but STREAMED - spiral bands of grains climbing the column,
 * a skirt of dust at its foot, sheets of sand sliding off a slumping spout; compaction is the
 * reverse, loose sand spiralling IN and cracking into stone.
 */
public final class SandSpoutVfx {
    /** Sand colour on the VFX engine: the tan dust ramp (earth's own ramps are lane-earth's to add). */
    static final VfxRamp SAND = VfxRamp.AIR_DUST;

    private SandSpoutVfx() {}

    // ---------------------------------------------------------------- VFX engine (toolkit) parts

    /**
     * The column's streams on the VFX engine: two textured ribbons spiralling up round the column
     * (each a short-lived helix re-sent every other tick, a little further round, so the bands
     * visibly climb and turn) and a skirt of dust sprites at its foot.
     */
    public static VfxSpec column(Vec3 base, float height, int tick) {
        VfxSpec.Builder b = VfxSpec.builder();
        int n = Math.max(6, Math.min(24, Math.round(height * 4)));
        for (int arm = 0; arm < 2; arm++) {
            List<Vec3> pts = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                double f = i / (double) (n - 1);
                double y = f * (height + 0.3);
                double r = 0.75 + 0.25 * Math.sin(f * 5.0 + tick * 0.2) + (f < 0.2 ? (0.2 - f) * 2.0 : 0.0);
                double a = tick * 0.5 + arm * Math.PI + f * height * 1.6;
                pts.add(base.add(Math.cos(a) * r, y, Math.sin(a) * r));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.18f, 4, SAND, 0.3f));
        }
        if ((tick & 3) == 0) {
            b.emitter(VfxSpec.Emitter.ring(base.add(0, 0.15, 0), new Vec3(0, 1, 0), 1.1f)
                    .sprite(VfxSprite.DUST.id()).count(6).speed(0.05f).scale(1.4f).lifetime(24).ramp(SAND).emissive(0f));
        }
        return b.build();
    }

    /** The spout bursting out of the sand: an expanding ring of sand and a dust burst. */
    public static VfxSpec eruptSpec(Vec3 base) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, base.add(0, 0.1, 0)).axis(new Vec3(0, 1, 0))
                        .radius(2.4f).length(0.5f).lifetime(9).ramp(SAND))
                .emitter(VfxSpec.Emitter.sphere(base.add(0, 0.4, 0), 0.6f).sprite(VfxSprite.DUST.id())
                        .count(10).speed(0.12f).scale(1.6f).lifetime(30).ramp(SAND).emissive(0f))
                .build();
    }

    /** Hold feedback on the engine: a ring of dust lifting off the sand round the feet. */
    public static VfxSpec chargeSpec(Vec3 feet, float charge, int heldTicks) {
        VfxSpec.Builder b = VfxSpec.builder();
        // two sand streams spiralling up round the bender, climbing higher as the charge grows
        double top = 0.4 + 2.2 * charge;
        for (int arm = 0; arm < 2; arm++) {
            List<Vec3> pts = new ArrayList<>(10);
            for (int i = 0; i < 10; i++) {
                double f = i / 9.0;
                double r = 1.2 - 0.4 * f;
                double a = heldTicks * 0.45 + arm * Math.PI + f * 4.0;
                pts.add(feet.add(Math.cos(a) * r, 0.1 + f * top, Math.sin(a) * r));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.14f + 0.06f * charge, 5, SAND, 0.3f));
        }
        return b
                .emitter(VfxSpec.Emitter.ring(feet.add(0, 0.1, 0), new Vec3(0, 1, 0), 1.4f - 0.5f * charge)
                        .sprite(VfxSprite.DUST.id()).count(4 + Math.round(6 * charge)).speed(0.06f + 0.06f * charge)
                        .scale(1.2f + 0.6f * charge).lifetime(20).ramp(SAND).emissive(0f))
                .build();
    }

    /** The sand cracking into stone on the push beat: a small jolt and a puff. */
    public static VfxSpec compactSpec(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f).sprite(VfxSprite.DUST.id()).count(6).speed(0.08f)
                        .scale(1.2f).lifetime(18).ramp(SAND).emissive(0f))
                .shake(at, 0.08f, 6f)
                .build();
    }

    /** The compacted stone striking: debris, a dust burst and a camera jolt for those near. */
    public static VfxSpec impactSpec(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f).sprite(VfxSprite.DEBRIS.id()).count(10).speed(0.25f)
                        .scale(1f).lifetime(20).ramp(SAND).emissive(0f))
                .emitter(VfxSpec.Emitter.sphere(at, 0.4f).sprite(VfxSprite.DUST.id()).count(10).speed(0.1f)
                        .scale(1.6f).lifetime(30).ramp(SAND).emissive(0f))
                .shake(at, 0.25f, 10f)
                .build();
    }

    // ---------------------------------------------------------------- vanilla block particles (P-14)

    /**
     * One tick of a standing spout: two spiral streams of grains climbing the column (they turn
     * with the column's spin), a dust skirt at the foot, a spray off the top.
     */
    public static void whirl(ServerLevel level, Vec3 base, float height, BlockState sand, int tick) {
        BlockParticleOption grain = new BlockParticleOption(ParticleTypes.BLOCK, sand);
        int rings = Math.max(2, Math.min(16, Math.round(height * 1.5f)));
        double spin = tick * 0.55;
        for (int i = 0; i < rings; i++) {
            double y = height * (i + (tick % 3) / 3.0) / rings;
            double r = 0.55 + 0.25 * Math.sin(y * 0.9 + tick * 0.2);
            for (int arm = 0; arm < 2; arm++) {
                double a = spin + y * 1.4 + arm * Math.PI;
                double x = base.x + Math.cos(a) * r;
                double z = base.z + Math.sin(a) * r;
                // tangential speed: the grains are thrown round the column, slightly upward
                double vx = -Math.sin(a) * 0.25;
                double vz = Math.cos(a) * 0.25;
                level.sendParticles(grain, x, base.y + y, z, 0, vx, 0.6, vz, 0.35);
            }
        }
        if ((tick & 1) == 0) EarthParticles.dust(level, base.add(0, 0.15, 0), sand, 4, 0.8);
        if (tick % 3 == 0) EarthParticles.crumble(level, base.add(0, height + 0.2, 0), sand, 4);
        // grains spilling off the top, outward and down round the rider's feet
        BlockParticleOption spill = new BlockParticleOption(ParticleTypes.FALLING_DUST, sand);
        for (int k = 0; k < 2; k++) {
            double a = spin * 1.3 + k * Math.PI + tick;
            level.sendParticles(spill, base.x + Math.cos(a) * 0.7, base.y + height + 0.1, base.z + Math.sin(a) * 0.7,
                    0, Math.cos(a), -0.1, Math.sin(a), 0.12);
        }
        // the sand column's own skirt: grains thrown out low along the ground
        for (int k = 0; k < 3; k++) {
            double a = spin * 0.7 + k * 2.1;
            level.sendParticles(grain, base.x + Math.cos(a) * 1.3, base.y + 0.15, base.z + Math.sin(a) * 1.3,
                    0, -Math.cos(a) * 0.3 - Math.sin(a) * 0.3, 0.25, -Math.sin(a) * 0.3 + Math.cos(a) * 0.3, 0.3);
        }
    }

    /** A travelling spout leaves a trail of sand on the ground behind it (dust and grains along its path). */
    public static void trail(ServerLevel level, Vec3 base, Vec3 travelDir, BlockState sand, int tick) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, sand);
        for (int k = 1; k <= 3; k++) {
            Vec3 at = base.subtract(travelDir.scale(0.6 * k));
            double sideways = Math.sin(tick * 0.9 + k) * 0.6;
            level.sendParticles(dust, at.x - travelDir.z * sideways, base.y + 0.1, at.z + travelDir.x * sideways,
                    1, 0.3, 0.05, 0.3, 0.0);
        }
        EarthParticles.dust(level, base.subtract(travelDir.scale(1.0)).add(0, 0.15, 0), sand, 5, 0.9);
        EarthParticles.crumble(level, base.subtract(travelDir.scale(1.4)).add(0, 0.2, 0), sand, 3);
    }

    /** A creature caught by the spout: a burst of sand in its face. */
    public static void caught(ServerLevel level, Vec3 at, BlockState sand) {
        EarthParticles.crumble(level, at, sand, 14);
        EarthParticles.dust(level, at, sand, 8, 0.5);
    }

    /** The spout leaving sand: a sheet of sand sliding off it all the way down. */
    public static void slump(ServerLevel level, Vec3 base, float height, BlockState sand) {
        for (int i = 0; i <= Math.min(10, Math.round(height)); i++) {
            EarthParticles.dust(level, base.add(0, i, 0), sand, 4, 0.7);
        }
        EarthParticles.ring(level, base.add(0, 0.1, 0), sand, 1.4, 12);
    }

    /** The spout gone: the column falls as a pile of grit and a wide dust ring. */
    public static void collapse(ServerLevel level, Vec3 base, float height, BlockState sand) {
        EarthParticles.crumble(level, base.add(0, height * 0.5, 0), sand, 18);
        EarthParticles.dust(level, base.add(0, 0.3, 0), sand, 16, 1.0);
        EarthParticles.ring(level, base.add(0, 0.1, 0), sand, 1.8, 14);
    }

    /** The spout bursting out of the ground under its target or its bender: a ring of sand thrown out. */
    static void erupt(ServerLevel level, Vec3 base, BlockState sand) {
        EarthParticles.ring(level, base.add(0, 0.1, 0), sand, 1.1, 12);
        EarthParticles.crumble(level, base.add(0, 0.4, 0), sand, 16);
    }

    /**
     * Hold feedback: sand streaming up off the ground round the bender in a climbing spiral - four
     * streams, rising to above the head and pulling in tighter as the charge grows - plus a skirt of
     * dust at the feet. Drawn every tick so the spiral reads as motion.
     */
    static void chargeWhirl(ServerLevel level, Vec3 feet, BlockState sand, int heldTicks, float charge) {
        BlockParticleOption grain = new BlockParticleOption(ParticleTypes.BLOCK, sand);
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, sand);
        double spin = heldTicks * 0.45;
        double top = 0.6 + 2.0 * charge;
        double r = 1.5 - 0.6 * charge;
        int streams = 4;
        for (int i = 0; i < streams; i++) {
            double a = spin + (Math.PI * 2.0 * i) / streams;
            for (int k = 0; k < 3; k++) {
                double y = top * ((heldTicks + k * 3) % 9) / 9.0;
                double ak = a + y * 1.2;
                double x = feet.x + Math.cos(ak) * r;
                double z = feet.z + Math.sin(ak) * r;
                level.sendParticles(grain, x, feet.y + 0.1 + y, z, 0, -Math.sin(ak) * 0.3, 0.45, Math.cos(ak) * 0.3, 0.35);
                if (k == 0) level.sendParticles(dust, x, feet.y + 0.1 + y, z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        EarthParticles.dust(level, feet.add(0, 0.1, 0), sand, 3 + Math.round(5 * charge), 1.0);
    }

    /** Compaction gathering: loose sand spiralling IN on the source and squeezing. */
    static void squeeze(ServerLevel level, Vec3 centre, BlockState sand, int tick) {
        BlockParticleOption grain = new BlockParticleOption(ParticleTypes.BLOCK, sand);
        for (int i = 0; i < 4; i++) {
            double a = tick * 0.7 + i * Math.PI / 2;
            double r = 1.4 - 0.12 * tick;
            if (r < 0.3) r = 0.3;
            level.sendParticles(grain, centre.x + Math.cos(a) * r, centre.y + 0.2 * Math.sin(a * 2), centre.z + Math.sin(a) * r,
                    0, -Math.cos(a) * 0.5, 0.05, -Math.sin(a) * 0.5, 0.4);
        }
    }

    /** The sand cracking into stone: a tight puff of sandstone chips. */
    static void compacted(ServerLevel level, Vec3 centre, BlockState stone) {
        EarthParticles.chips(level, centre, stone, 12, 0.15);
        EarthParticles.dust(level, centre, stone, 4, 0.3);
    }

    /** The source sand leaving the ground. */
    static void pulled(ServerLevel level, BlockPos source, Direction face, BlockState sand) {
        Vec3 mouth = Vec3.atCenterOf(source).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        EarthParticles.crumble(level, mouth, sand, 12);
        EarthParticles.dust(level, mouth, sand, 8, 0.5);
        if (face == Direction.UP) EarthParticles.ring(level, mouth.add(0, 0.05, 0), sand, 0.9, 10);
    }

    /** Firm footing: the sand underfoot packs down into stone with a ring of grit squeezed out. */
    static void footing(ServerLevel level, Vec3 feet, BlockState sand, BlockState stone) {
        EarthParticles.ring(level, feet.add(0, 0.1, 0), sand, 1.6, 14);
        EarthParticles.chips(level, feet.add(0, 0.05, 0), stone, 14, 0.12);
        EarthParticles.dust(level, feet.add(0, 0.2, 0), sand, 8, 1.0);
    }

    /** No sand to bend: a few grains of whatever is underfoot. */
    static void fizzle(ServerLevel level, Vec3 feet, BlockState ground) {
        EarthParticles.dust(level, feet.add(0, 0.1, 0), ground, 4, 0.3);
    }
}
