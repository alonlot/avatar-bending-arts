package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.avatar.AvatarBigMoves.Move;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Effects of the Avatar State's big moves (fight feel 2.5) with the VFX toolkit. Every effect is a handful of thin
 * strokes and flat meshes sent as short one-shot specs; none of them sits over the head or the chest of the caster
 * or the target for more than a moment (white water wraps the legs and trunk, rocks lie on the floor, the dome is a
 * third opaque).
 *
 * <ul>
 *   <li>Water carry: one arm sweep draws a white-water stream from the caster's hand to the target (windup); then
 *       ribbons wind round the target's body and a wake streams behind it (control).</li>
 *   <li>Stone pin: two rocks gather from the ground to the caster's hands (windup); then one white ground ring rolls
 *       out once and rock pieces press down round the target and shiver as it struggles (control).</li>
 *   <li>Air dome: a ribbon sphere rises above the caster (windup); one white stroke slams down on the target and a
 *       translucent dome with one white rim holds it (control).</li>
 * </ul>
 */
public final class AvatarBigMoveVfx {
    public static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "avatar_move");
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Pulses are re-sent this often; each lives a little longer so the effect is continuous. */
    static final int PULSE = 2;

    private AvatarBigMoveVfx() {}

    static Vec3 forward(ServerPlayer p) {
        double yaw = Math.toRadians(p.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    static Vec3 right(ServerPlayer p) {
        double yaw = Math.toRadians(p.getYRot());
        return new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
    }

    /** The caster's hand, {@code side} -1 (left) or +1 (right), spread {@code spread} blocks out and at {@code height}. */
    static Vec3 hand(ServerPlayer p, int side, double spread, double forwardBy, double height) {
        return p.position().add(forward(p).scale(forwardBy)).add(right(p).scale(spread * side)).add(0, height, 0);
    }

    private static boolean live(ServerPlayer caster) { return caster.connection != null; }

    private static void play(ServerPlayer caster, VfxSpec spec) {
        new ServerVfxEmitter(caster, ID).play(spec);
    }

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    // ------------------------------------------------------------------ windup

    /** One windup pulse; {@code age} counts from 0 at the first tick of the cast. */
    static void windup(ServerPlayer caster, LivingEntity target, Move move, int age) {
        if (!live(caster) || age % PULSE != 0) return;
        double p = Math.min(1.0, (age + PULSE) / (double) move.windupTicks());
        VfxSpec.Builder b = VfxSpec.builder();
        switch (move) {
            case WATER_CARRY -> waterWindup(b, caster, target, p, age);
            case EARTH_PIN -> earthWindup(b, caster, p, age);
            case AIR_DOME -> airWindup(b, caster, p, age);
        }
        play(caster, b.build());
    }

    /** One arm sweep: the stream's root swings from the caster's side to the front while the stream reaches out to the target. */
    private static void waterWindup(VfxSpec.Builder b, ServerPlayer caster, LivingEntity target, double p, int age) {
        Vec3 f = forward(caster), r = right(caster);
        double sweep = smooth(p);
        Vec3 root = caster.position().add(f.scale(0.35 + 0.35 * sweep)).add(r.scale(1.0 * (1 - sweep))).add(0, 1.05 + 0.25 * sweep, 0);
        Vec3 aim = target.position().add(0, 0.9, 0);
        Vec3 d = aim.subtract(root);
        double dist = Math.max(1.5, d.length());
        Vec3 dir = d.scale(1.0 / dist);
        double len = Math.max(1.2, dist * smooth(p * 1.1));
        Vec3 tip = root.add(dir.scale(len));
        b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(root, tip, 0.5 + 0.5 * (1 - p), 12), 0.34f, PULSE + 3, VfxRamp.WATER_WHITE, 1.1f));
        b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(root, tip.add(0, 0.25, 0), -0.25, 12), 0.18f, PULSE + 3, VfxRamp.WATER_WHITE, 0.9f));
        if (age == 0) {
            b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, caster.position().add(0, 0.08, 0)).axis(UP).radius(1.8f)
                    .lifetime(10).ramp(VfxRamp.WATER_WHITE).intensity(1.0f));
        }
    }

    /** Two rocks leave the ground at the caster's sides and settle in the hands, held out to the sides. */
    private static void earthWindup(VfxSpec.Builder b, ServerPlayer caster, double p, int age) {
        double gather = smooth(Math.min(1.0, p * 1.5));
        for (int side : new int[]{-1, 1}) {
            Vec3 ground = hand(caster, side, 1.6, 0.4, 0.2);
            Vec3 held = hand(caster, side, 1.0, 0.25, 1.3 + 0.04 * Math.sin(age * 0.5 + side));
            Vec3 at = ground.lerp(held, gather).add(0, Math.sin(gather * Math.PI) * 0.5, 0);
            b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, at).axis(UP).radius(0.42f).arc(180f).length(0.1f)
                    .lifetime(PULSE + 2).ramp(VfxRamp.LAVA_CRUST).intensity(1.2f));
            if (age < 14) { // a little floor dust where the rock was taken
                b.mesh(VfxSpec.Mesh.of(MeshKind.POOL, ground.add(0, -0.15, 0)).radius(0.5f).lifetime(PULSE + 2)
                        .ramp(VfxRamp.EARTH_DIRT).intensity(0.6f));
            }
        }
    }

    /** Ribbon sphere (three great circles) rising above the caster, well clear of the head. */
    private static void airWindup(VfxSpec.Builder b, ServerPlayer caster, double p, int age) {
        Vec3 c = caster.position().add(0, 2.7 + 1.1 * smooth(p), 0);
        double rad = 0.5 + 0.45 * smooth(p);
        for (int k = 0; k < 3; k++) {
            double tilt = k * Math.PI / 3;
            List<Vec3> pts = new ArrayList<>();
            for (int i = 0; i <= 18; i++) {
                double a = age * 0.3 + i * (Math.PI * 2 / 18);
                double x = Math.cos(a) * rad, y = Math.sin(a) * rad;
                pts.add(c.add(x * Math.cos(tilt), y, x * Math.sin(tilt)));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.1f, PULSE + 2, VfxRamp.RING_WHITE, 1.0f));
        }
    }

    // ------------------------------------------------------------------ the moment the target is taken

    /** The first tick of control. {@code anchor} is where the target is held (pin, dome) or taken from (carry). */
    static void grab(ServerPlayer caster, LivingEntity target, Move move, Vec3 anchor) {
        if (!live(caster)) return;
        VfxSpec.Builder b = VfxSpec.builder();
        switch (move) {
            case WATER_CARRY -> b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, anchor.add(0, 0.08, 0)).axis(UP).radius(1.8f)
                    .lifetime(10).ramp(VfxRamp.WATER_WHITE).intensity(1.1f));
            case EARTH_PIN -> {
                // ONE white ring rolls out over the ground, once.
                b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, anchor.add(0, 0.06, 0)).axis(UP).radius(4.5f).length(0.5f)
                        .lifetime(16).ramp(VfxRamp.RING_WHITE).intensity(1.5f));
                b.shake(anchor, 0.25f, 12f);
            }
            case AIR_DOME -> {
                // ONE white stroke slams down on the target.
                b.ribbon(new VfxSpec.Ribbon(List.of(anchor.add(0, 7.0, 0), anchor.add(0, 4.5, 0), anchor.add(0, 2.0, 0), anchor.add(0, 0.05, 0)),
                        0.5f, 5, VfxRamp.RING_WHITE, 1.6f));
                b.shake(anchor, 0.25f, 12f);
            }
        }
        play(caster, b.build());
    }

    // ------------------------------------------------------------------ control

    /** One control pulse; {@code controlAge} counts from 0 at the first control tick. */
    static void hold(ServerPlayer caster, LivingEntity target, Move move, int controlAge, Vec3 anchor) {
        if (!live(caster) || controlAge % PULSE != 0) return;
        VfxSpec.Builder b = VfxSpec.builder();
        switch (move) {
            case WATER_CARRY -> waterHold(b, caster, target, controlAge, anchor);
            case EARTH_PIN -> earthHold(b, anchor, controlAge);
            case AIR_DOME -> airHold(b, anchor);
        }
        play(caster, b.build());
    }

    /** White water winds round the legs and trunk (the head stays clear), a link runs back to the caster's hand and a wake trails behind. */
    private static void waterHold(VfxSpec.Builder b, ServerPlayer caster, LivingEntity target, int age, Vec3 start) {
        Vec3 c = target.position();
        for (int k = 0; k < 3; k++) {
            double phase = age * 0.4 + k * Math.PI * 2 / 3;
            List<Vec3> pts = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                double a = phase + i * 0.65;
                pts.add(c.add(Math.cos(a) * 0.55, 0.1 + i * 0.15, Math.sin(a) * 0.55));
            }
            b.ribbon(new VfxSpec.Ribbon(pts, 0.14f, PULSE + 3, VfxRamp.WATER_WHITE, 1.0f));
        }
        Vec3 hand = hand(caster, 1, 0.4, 0.5, 1.2);
        b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(hand, c.add(0, 0.6, 0), 0.9, 14), 0.26f, PULSE + 3, VfxRamp.WATER_WHITE, 1.0f));
        Vec3 away = c.subtract(start);
        Vec3 behind = new Vec3(away.x, 0, away.z);
        behind = behind.lengthSqr() < 1e-4 ? Vec3.ZERO : behind.normalize().scale(-2.6);
        b.ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(c.add(0, 0.25, 0), c.add(behind).add(0, 0.2, 0), 0.15, 8), 0.3f, PULSE + 4, VfxRamp.WATER_WHITE, 0.9f));
    }

    /** Rock pieces press down round the pinned target, then shiver with its struggle. */
    private static void earthHold(VfxSpec.Builder b, Vec3 anchor, int age) {
        double fall = smooth(age / 8.0);
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI * 2 / 6 + 0.3;
            double shake = age > 8 ? 0.05 * Math.sin(age * 1.7 + k * 2.1) : 0;
            double radius = 0.95 + shake;
            double y = 0.12 + (1 - fall) * 1.4 + (age > 8 ? 0.03 * Math.sin(age * 2.3 + k) : 0);
            b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, anchor.add(Math.cos(a) * radius, y, Math.sin(a) * radius)).axis(UP)
                    .radius(k % 2 == 0 ? 0.32f : 0.24f).arc(180f).length(0.1f)
                    .lifetime(PULSE + 2).ramp(VfxRamp.LAVA_CRUST).intensity(1.2f));
        }
    }

    /** The translucent dome and its one white rim. */
    private static void airHold(VfxSpec.Builder b, Vec3 anchor) {
        double rad = AvatarBigMoves.DOME_RADIUS;
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, anchor.add(0, 0.02, 0)).axis(UP).radius((float) rad).arc(90f)
                .lifetime(PULSE + 4).ramp(VfxRamp.DOME_GLASS).intensity(0.55f));
        List<Vec3> rim = new ArrayList<>();
        for (int i = 0; i <= 24; i++) {
            double a = i * Math.PI * 2 / 24;
            rim.add(anchor.add(Math.cos(a) * rad, 0.06, Math.sin(a) * rad));
        }
        b.ribbon(new VfxSpec.Ribbon(rim, 0.12f, PULSE + 4, VfxRamp.RING_WHITE, 1.0f));
    }

    // ------------------------------------------------------------------ release

    /** The target is set down. */
    static void release(ServerPlayer caster, Move move, Vec3 at) {
        if (!live(caster)) return;
        if (move == Move.WATER_CARRY) {
            play(caster, VfxSpec.builder().mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(0, 0.08, 0)).axis(UP).radius(2.0f)
                    .lifetime(10).ramp(VfxRamp.WATER_WHITE).intensity(1.1f)).build());
        }
    }
}
