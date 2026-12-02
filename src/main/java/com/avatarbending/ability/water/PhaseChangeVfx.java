package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.CounterOrbit;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole look of #13 Phase Change as data in ONE place (so it can be re-skinned): the visible
 * change on every re-phased construct (liquid to ice is a frost burst, ice to vapor a steam puff,
 * vapor to liquid condensing droplets that fall, ice to liquid a melt), the counter's seizing sweep
 * (water curving once round the bender) and its push back out, the tunnel's melting ice and the
 * pinwheel's spinning ring. Built from {@link WaterLook}'s emitters so it matches every other water
 * effect; every public builder clamps its inputs.
 */
public final class PhaseChangeVfx {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 DOWN = new Vec3(0, -1, 0);
    private static final int RIBBON_POINTS = 14;

    private PhaseChangeVfx() {}

    /** The visible change of one construct at {@code at}, by the phase it ends in. */
    public static VfxSpec transition(Vec3 at, WaterPhase from, WaterPhase to, float size) {
        float p = WaterLook.clamp(size / 2f);
        return switch (to) {
            case ICE -> frostBurst(at, p);
            case VAPOR -> steamPuff(at, p);
            case LIQUID -> from == WaterPhase.VAPOR ? condense(at, p) : melt(at, p);
        };
    }

    /** Liquid to ice: a white flash, a shockwave of cold, glints and chips flung out, frost mist. */
    static VfxSpec frostBurst(Vec3 at, float p) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.3f + 0.25f * p).lifetime(3).ramp(VfxRamp.ICE))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at).axis(UP).radius(0.8f + 0.6f * p).length(0.3f)
                        .lifetime(4).ramp(VfxRamp.ICE))
                .emitter(WaterLook.glints(VfxSpec.Emitter.sphere(at, 0.2f), 1.7f)
                        .count(WaterLook.n(14 + 10 * p)).speed(0.3f).lifetime(14))
                .emitter(WaterLook.chips(VfxSpec.Emitter.sphere(at, 0.3f), WaterLook.CHIP_SCALE)
                        .count(WaterLook.n(14 + 8 * p)).speed(0.2f).lifetime(20))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.4f), WaterLook.MIST_SCALE)
                        .count(WaterLook.n(4 + 3 * p)).speed(0.05f).lifetime(22))
                .build();
    }

    /** Ice (or liquid) to vapor: a soft billow of steam that rises, a hiss of fine spray. */
    static VfxSpec steamPuff(Vec3 at, float p) {
        return VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.4f + 0.3f * p), WaterLook.MIST_SCALE * 1.5f)
                        .count(WaterLook.n(12 + 8 * p)).speed(0.05f).lifetime(28).turbulence(0.06f))
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(at, UP, 35f), WaterLook.MIST_SCALE * 1.2f)
                        .count(WaterLook.n(8 + 6 * p)).speed(0.14f).lifetime(24))
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.3f), VfxRamp.VAPOR, WaterLook.SPRAY_SCALE * 0.8f)
                        .count(WaterLook.n(8 + 4 * p)).speed(0.12f).lifetime(14))
                .build();
    }

    /** Vapor to liquid: the steam collapses inward, then beads of water fall out of it. */
    static VfxSpec condense(Vec3 at, float p) {
        return VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.9f + 0.4f * p), WaterLook.MIST_SCALE)
                        .count(WaterLook.n(8 + 4 * p)).speed(-0.06f).lifetime(12))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(at.add(0, 0.2, 0), DOWN, 40f), VfxRamp.WATER,
                        WaterLook.SPRAY_SCALE * 1.2f).count(WaterLook.n(16 + 10 * p)).speed(0.12f).lifetime(20))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(at, UP, 0.5f + 0.3f * p), VfxRamp.WATER,
                        WaterLook.SPRAY_SCALE).count(WaterLook.n(8 + 4 * p)).speed(0.1f).lifetime(14))
                .build();
    }

    /** Ice to liquid: the shell lets go of its water in a rush of drops and a ripple. */
    static VfxSpec melt(Vec3 at, float p) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at).axis(UP).radius(0.9f + 0.6f * p).length(0.35f)
                        .lifetime(8).ramp(VfxRamp.WATER))
                .emitter(WaterLook.spray(VfxSpec.Emitter.sphere(at, 0.3f), VfxRamp.WATER, WaterLook.SPRAY_SCALE * 1.2f)
                        .count(WaterLook.n(18 + 10 * p)).speed(0.16f).lifetime(20))
                .emitter(WaterLook.chips(VfxSpec.Emitter.sphere(at, 0.25f), WaterLook.CHIP_SCALE * 0.7f)
                        .count(WaterLook.n(6 + 4 * p)).speed(0.1f).lifetime(14))
                .build();
    }

    /**
     * The counter's seizing sweep: a ribbon of water that winds once round the bender (the same
     * path {@link CounterOrbit} carries the construct along) and spray thrown off the turning ring.
     */
    public static VfxSpec seize(Vec3 from, Vec3 bender, WaterPhase phase) {
        List<Vec3> points = new ArrayList<>(RIBBON_POINTS);
        for (int i = 0; i < RIBBON_POINTS; i++) {
            double[] p = CounterOrbit.position(bender.x, bender.y, bender.z, from.x, from.y, from.z,
                    i / (double) (RIBBON_POINTS - 1));
            points.add(new Vec3(p[0], p[1], p[2]));
        }
        VfxRamp ramp = WaterVfx.ramp(phase);
        Vec3 chest = bender.add(0, CounterOrbit.HOLD_HEIGHT, 0);
        return VfxSpec.builder()
                .ribbon(WaterLook.ribbon(points, 0.5f, 16, phase, 1f))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(chest, UP, (float) CounterOrbit.HOLD_RADIUS), ramp,
                        WaterLook.SPRAY_SCALE).count(WaterLook.n(14)).speed(0.06f).lifetime(14))
                .emitter(WaterLook.glints(VfxSpec.Emitter.sphere(from, 0.3f), 1.3f).count(WaterLook.n(6))
                        .speed(0.1f).lifetime(10))
                .build();
    }

    /** The push back out: a shockwave off the palm and a spray cone along {@code direction}. */
    public static VfxSpec sendBack(Vec3 palm, Vec3 direction, WaterPhase phase) {
        Vec3 d = WaterLook.unit(direction);
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, palm).axis(d).radius(1.1f).length(0.4f).lifetime(7).ramp(ramp))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(palm, d, 28f), ramp, WaterLook.SPRAY_SCALE)
                        .count(WaterLook.n(20)).speed(0.34f).lifetime(14))
                .build();
    }

    /**
     * Ice tunneling: a jet of steam streams out along the bored passage and billows from its mouth
     * (white on blue, so the bore reads at a distance), with drips and glints along the walls.
     */
    public static VfxSpec tunnel(Vec3 from, Vec3 to) {
        Vec3 mid = from.add(to).scale(0.5);
        Vec3 axis = from.subtract(to);
        Vec3 out = axis.lengthSqr() < 1e-6 ? UP : WaterLook.unit(axis);
        Vec3 in = out.scale(-1);
        // The mouth sits just inside the face block (the face is 0.5 out from its centre), and nothing
        // here travels more than ~0.35 past the face: the jet runs along the bore, not at the caster.
        Vec3 mouth = from.add(out.scale(0.2));
        return VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.line(from, to).radius(0.3f), WaterLook.MIST_SCALE * 0.4f)
                        .count(WaterLook.n(40)).speed(0.1f).lifetime(10).turbulence(0.03f))
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(from, in, 10f), WaterLook.MIST_SCALE * 0.45f)
                        .count(WaterLook.n(36)).speed(0.3f).lifetime(10).turbulence(0.03f))
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(mouth, out, 20f), WaterLook.MIST_SCALE * 0.4f)
                        .count(WaterLook.n(14)).speed(0.08f).lifetime(8).turbulence(0.03f))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(from, in, 12f), VfxRamp.VAPOR,
                        WaterLook.SPRAY_SCALE * 0.8f).count(WaterLook.n(24)).speed(0.35f).lifetime(10))
                .emitter(WaterLook.chips(VfxSpec.Emitter.line(from, to).radius(0.3f), WaterLook.CHIP_SCALE * 0.7f)
                        .count(WaterLook.n(8)).speed(0.05f).lifetime(12))
                .emitter(WaterLook.glints(VfxSpec.Emitter.sphere(mid, 0.4f), 1.2f).count(WaterLook.n(6))
                        .speed(0.02f).lifetime(10))
                .build();
    }

    /**
     * The bore's mouth venting: a big white steam puff rolling out of the opening along {@code out} (the face normal),
     * short-lived and kept within about a block and a half of the face, so it marks the opening without covering it.
     */
    public static VfxSpec mouthPuff(Vec3 face, Vec3 out) {
        Vec3 o = WaterLook.unit(out);
        Vec3 c = face.add(o.scale(0.3));
        return VfxSpec.builder()
                .emitter(WaterLook.mist(VfxSpec.Emitter.cone(c, o, 38f), WaterLook.MIST_SCALE * 1.5f)
                        .count(WaterLook.n(26)).speed(0.09f).lifetime(18).turbulence(0.04f))
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(c, 0.7f), WaterLook.MIST_SCALE * 1.2f)
                        .count(WaterLook.n(14)).speed(0.03f).lifetime(20).turbulence(0.04f))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(c, o, 45f), VfxRamp.WATER, WaterLook.SPRAY_SCALE)
                        .count(WaterLook.n(10)).speed(0.2f).lifetime(10))
                .build();
    }

    /** One block of the bore letting go: a puff of steam and a ripple at the melt front. */
    public static VfxSpec meltFront(Vec3 at, Vec3 out) {
        Vec3 o = WaterLook.unit(out);
        return VfxSpec.builder()
                // A puff of steam at each new depth: the ice is boiled away, not melted to water.
                .emitter(WaterLook.mist(VfxSpec.Emitter.sphere(at, 0.5f), WaterLook.MIST_SCALE * 0.7f)
                        .count(WaterLook.n(14)).speed(0.06f).lifetime(14).turbulence(0.03f))
                .emitter(WaterLook.spray(VfxSpec.Emitter.cone(at, o.scale(-1), 40f), VfxRamp.WATER,
                        WaterLook.SPRAY_SCALE * 0.8f).count(WaterLook.n(8)).speed(0.08f).lifetime(8))
                .build();
    }

    /** The pinwheel: a ring of water spun hard round the raised ward, flinging spray outward. */
    public static VfxSpec pinwheel(Vec3 centre, double radius, WaterPhase phase) {
        float r = (float) Math.max(0.5, Math.min(4.0, radius));
        VfxRamp ramp = WaterVfx.ramp(phase);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre).axis(UP).radius(r + 0.4f).length(0.4f).lifetime(9)
                        .ramp(ramp))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(centre, UP, r), ramp, WaterLook.SPRAY_SCALE)
                        .count(WaterLook.n(26)).speed(0.22f).lifetime(14))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(centre.add(0, 0.5, 0), UP, r * 0.8f), ramp,
                        WaterLook.SPRAY_SCALE).count(WaterLook.n(16)).speed(0.14f).lifetime(12))
                .build();
    }
}
