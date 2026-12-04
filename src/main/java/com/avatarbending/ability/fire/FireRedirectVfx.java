package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Visuals of the flame-shield parry ({@link FireRedirectMath}): catch flash, swing ribbon, throw flash, the blast. */
public final class FireRedirectVfx {

    /** Width of the swing ribbon, blocks (the show's ribbon is a thick bright band, about half a block once the flat-ribbon scale is applied). */
    public static final float RIBBON_WIDTH = 1.4f;
    /** Size of the returned blast's heart, blocks of radius (the caught ball's is 0.85 to 1.05, times 1.3). */
    public static final float BLAST_RADIUS = 1.2f;

    private FireRedirectVfx() {}

    /** The palm meets the fire: a flash and a spray of sparks at the hand. */
    public static VfxSpec catchFlash(Vec3 at, VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(0.7f).lifetime(5).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).count(10).speed(0.25f).scale(0.8f).lifetime(8).ramp(ramp))
                .shake(at, 0.1f, 5f)
                .build();
    }

    /**
     * One frame of the swing, {@code tick} ticks after the catch: a fire ribbon along the arc from a tail to
     * the head (the ball), played every tick so it follows the hand round the body.
     *
     * @param world maps a body-local {right, up, forward} point to world space
     */
    public static VfxSpec swing(int tick, VfxRamp ramp, java.util.function.Function<double[], Vec3> world) {
        double head = FireRedirectMath.headFraction(tick);
        double tail = Math.max(0.0, head - FireRedirectMath.TAIL_FRACTION);
        List<Vec3> pts = new ArrayList<>(FireRedirectMath.ARC_SAMPLES);
        for (int i = 0; i < FireRedirectMath.ARC_SAMPLES; i++) {
            double f = tail + (head - tail) * i / (FireRedirectMath.ARC_SAMPLES - 1);
            pts.add(world.apply(FireRedirectMath.arcPoint(f)));
        }
        Vec3 ball = pts.get(pts.size() - 1);
        return VfxSpec.builder()
                .ribbon(new VfxSpec.Ribbon(pts, RIBBON_WIDTH, 4, ramp, 1.6f))
                .ribbon(new VfxSpec.Ribbon(pts, RIBBON_WIDTH * 0.45f, 4, ramp, 3.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, ball).radius(0.55f).lifetime(3).ramp(ramp).intensity(1.3f))
                .emitter(VfxSpec.Emitter.sphere(ball, 0.1f).count(3).speed(0.08f).scale(0.6f).lifetime(6).ramp(ramp))
                .build();
    }

    /** The punch: the fire leaves the fist as the bigger blast. */
    public static VfxSpec throwFlash(Vec3 at, Vec3 dir, VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, at).radius(1.0f).lifetime(5).ramp(ramp))
                .emitter(VfxSpec.Emitter.cone(at, dir, 35f).count(14).speed(0.4f).scale(1f).lifetime(8).ramp(ramp))
                .shake(at, 0.18f, 8f)
                .heat(at, 0.7f)
                .build();
    }

    /** The returned blast in flight: the fireball at 1.3 times the size with a thick comet tail. */
    public static VfxSpec blastFlight(VfxRamp ramp) {
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).radius(BLAST_RADIUS).lifetime(4).ramp(ramp).intensity(1.4f))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.08f).count(2).speed(0f).scale(0.8f).lifetime(4).ramp(ramp))
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).radius(0.1f).count(5).speed(0f).scale(0.7f).lifetime(4).ramp(ramp))
                .ribbon(VfxSpec.Ribbon.anchorTrail(8, 1.0f, 8, ramp, 1.0f))
                .heat(Vec3.ZERO, 0.7f)
                .build();
    }
}
