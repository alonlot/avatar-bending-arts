package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.world.phys.Vec3;

/**
 * The look of Leg Forms as {@link VfxSpec} data (VFX seam, ruling R-C); builds specs only, nothing
 * here touches a renderer or the client. Each is a one-shot sent from the player emitter at cast
 * time, so it is also the cast start that carries the release clip (R29).
 *
 * <ul>
 *   <li>{@link #somersault}: the rising crescent a backflip kick draws, from low behind the
 *       caster up and over to the front, with a burst of embers at the foot's end.</li>
 *   <li>{@link #spiral}: two flat rings of flame at hip and chest height flaring outward round the
 *       body (a tornado kick); flat rings are made of camera-facing particles so they read from any
 *       angle.</li>
 *   <li>{@link #dropkick}: a bright streak along the dive and a cone of flame thrown out ahead of
 *       the feet.</li>
 *   <li>{@link #launch}, {@link #dive}, {@link #fireBomb}: the fire bomb's take-off, the downward
 *       thrust and the landing: shockwave rings racing out along the ground, a char mark and a
 *       short puff of smoke (no vanilla fire, nothing tall over the caster).</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class LegFormsVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);

    private LegFormsVfx() {}

    /**
     * @param feet   the caster's position
     * @param facing the caster's horizontal facing, a unit vector (the arc sweeps toward it)
     */
    public static VfxSpec somersault(Vec3 feet, Vec3 facing, VfxRamp ramp) {
        Vec3 from = feet.add(facing.scale(-0.8)).add(0, 0.3, 0);
        Vec3 to = feet.add(facing.scale(2.4)).add(0, 1.7, 0);
        Vec3 f = facing.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : facing.normalize();
        Vec3 side = new Vec3(-f.z, 0, f.x);
        return VfxSpec.builder()
                // VFX engine: the rising kick as a big crescent of fire in the kick's plane, and a
                // flash where the foot snaps up.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, feet.add(0, 1.0, 0)).axis(side).side(f.add(0, 0.6, 0))
                        .radius(2.1f).length(1.4f).arc(160f).lifetime(12).ramp(ramp).intensity(1.7f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, to).radius(0.9f).lifetime(4).ramp(ramp))
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 1.0, 7), 1.2f, 9, ramp, 1.8f))
                .emitter(VfxSpec.Emitter.sphere(to, 0.25f)
                        .count(14).speed(0.06f).scale(1.0f).lifetime(12).ramp(ramp))
                .emitter(VfxSpec.Emitter.point(from)
                        .radius(0.1f).count(6).speed(0.03f).scale(0.8f).lifetime(10).ramp(ramp))
                .heat(to, 0.5f)
                .build();
    }

    /**
     * The chamber of the kick wave (a cast-time effect, held to the strike beat by the client): a small
     * flare gathering at the raised knee, nothing over the body. The wave itself is an entity.
     *
     * @param feet   the caster's position
     * @param facing the caster's horizontal facing, a unit vector
     */
    public static VfxSpec waveChamber(Vec3 feet, Vec3 facing, VfxRamp ramp) {
        Vec3 f = facing.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : facing.normalize();
        Vec3 foot = feet.add(f.scale(0.9)).add(0, 0.55, 0);
        VfxSpec.Builder b = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(foot, 0.25f).sprite(VfxSprite.SPARK.id())
                        .count(8).speed(0.05f).scale(0.9f).lifetime(8).ramp(ramp))
                .heat(foot, 0.4f);
        return FireLook.windup(b, foot, ramp, 0.5f).build();
    }

    /**
     * The flame on the kicking foot for one tick of the kick wave (fight feel 2.1): a flat orb and a few bold sparks,
     * played every tick from the moment the leg starts to extend until the sheet appears, so the foot is never bare.
     * The foot follows the clip's leg: chambered at the knee, dipping as it unfolds, level and out on the beat.
     *
     * @param tick ticks since the cast (the leg is fully out at {@link LegForms#WAVE_DELAY_TICKS})
     */
    public static VfxSpec kickFootFlame(Vec3 feet, Vec3 facing, VfxRamp ramp, int tick) {
        Vec3 f = facing.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : facing.normalize();
        double u = Math.min(1.0, Math.max(0.0, tick / (double) LegForms.WAVE_DELAY_TICKS));
        double fwd = u < 0.33 ? 0.70 - 0.2 * (u / 0.33) : 0.50 + 0.42 * ((u - 0.33) / 0.67);
        double up = u < 0.33 ? 0.60 - 0.25 * (u / 0.33) : 0.35 + 0.40 * ((u - 0.33) / 0.67);
        Vec3 foot = feet.add(f.scale(fwd)).add(0, up, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.ORB, foot).radius(0.26f + 0.08f * (float) u).lifetime(3).ramp(ramp)
                        .intensity(1.1f))
                .emitter(VfxSpec.Emitter.sphere(foot, 0.08f).sprite(VfxSprite.SPARK.id())
                        .count(3).speed(0.06f).scale(1.4f).lifetime(5).ramp(ramp))
                .build();
    }

    /** @param centre the middle of the caster's body */
    public static VfxSpec spiral(Vec3 centre, VfxRamp ramp) {
        return VfxSpec.builder()
                // VFX engine: the tornado kick throws a horizontal crescent round the body (spinning)
                // and a wave of fire outward.
                .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, centre.add(0, 0.5, 0)).axis(UP)
                        .radius((float) LegFormsMath.SPIRAL_RADIUS).length(0.8f).arc(300f).spin(2.5f)
                        .lifetime(9).ramp(ramp).intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, centre.add(0, 0.3, 0)).axis(UP)
                        .radius((float) LegFormsMath.SPIRAL_RADIUS + 0.8f).length(0.7f).lifetime(9).ramp(ramp))
                .shake(centre, 0.15f, 10f)
                .emitter(VfxSpec.Emitter.ring(centre.add(0, -0.2, 0), UP, 1.6f)
                        .count(16).speed(0.1f).scale(1.1f).lifetime(12).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(centre.add(0, 0.5, 0), UP, (float) (LegFormsMath.SPIRAL_RADIUS - 0.3))
                        .count(22).speed(0.1f).scale(1.1f).lifetime(12).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(centre, 0.5f)
                        .count(8).speed(0.05f).scale(0.8f).lifetime(10).ramp(ramp))
                .heat(centre, 0.6f)
                .build();
    }

    /**
     * @param feet the caster's position
     * @param dir  the lunge direction, a unit vector (the dive: always pointing downward)
     */
    public static VfxSpec dropkick(Vec3 feet, Vec3 dir, VfxRamp ramp) {
        Vec3 from = feet.add(0, 1.0, 0).subtract(dir.scale(0.5));
        Vec3 to = from.add(dir.scale(3.0));
        return VfxSpec.builder()
                // VFX engine: a cone of fire driven ahead of both feet and a flash at their tip.
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, from).axis(dir).length(3.2f).radius(0.9f).lifetime(8).ramp(ramp)
                        .intensity(1.3f))
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, to).radius(1.0f).lifetime(4).ramp(ramp))
                .shake(to, 0.15f, 10f)
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.0, 5), 1.05f, 8, ramp, 2.0f))
                .emitter(VfxSpec.Emitter.cone(from.add(dir.scale(1.0)), dir, 20f)
                        .count(18).speed(0.25f).scale(1.0f).lifetime(10).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(to, 0.2f)
                        .count(10).speed(0.05f).scale(0.9f).lifetime(10).ramp(ramp))
                .heat(to, 0.5f)
                .build();
    }

    /** The take-off of the fire bomb: a small flat puff at the feet, nothing over the body. */
    public static VfxSpec launch(Vec3 feet, VfxRamp ramp) {
        Vec3 low = feet.add(0, 0.1, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius(1.4f).length(0.3f).lifetime(6).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(low, UP, 0.6f).count(8).speed(0.12f).scale(0.9f).lifetime(8).ramp(ramp))
                .heat(low, 0.4f)
                .build();
    }

    /**
     * The dive: the legs thrown straight down, a streak of fire running down from the feet and a
     * cone of flame under them (all below the body).
     *
     * @param feet where the caster is when the dive starts
     */
    public static VfxSpec dive(Vec3 feet, VfxRamp ramp) {
        Vec3 down = new Vec3(0, -1, 0);
        Vec3 from = feet.add(0, 1.0, 0);
        Vec3 to = feet.add(0, -1.8, 0);
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.CONE, feet.add(0, 0.2, 0)).axis(down).length(2.2f).radius(0.6f)
                        .lifetime(4).ramp(ramp).intensity(1.2f))
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.0, 6), 1.05f, 6, ramp, 2.0f))
                .emitter(VfxSpec.Emitter.cone(feet, down, 25f).count(14).speed(0.3f).scale(1.0f).lifetime(8).ramp(ramp))
                .heat(feet, 0.5f)
                .build();
    }

    /**
     * The landing: a flash at the ground, two flat shockwave rings racing out along it to the edge
     * of the blast, a low ring of embers, a char mark and a short puff of smoke (under half a
     * second). Everything hugs the ground so the caster stays in view.
     *
     * @param centre the blast centre, on the surface it goes off against
     */
    public static VfxSpec fireBomb(Vec3 centre, VfxRamp ramp) {
        Vec3 low = centre.add(0, 0.12, 0);
        float r = (float) LegFormsMath.BOMB_RADIUS;
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, centre.add(0, 0.2, 0)).radius(1.1f).lifetime(3).ramp(ramp))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius(r + 0.8f).length(0.7f)
                        .lifetime(10).ramp(ramp).intensity(1.7f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low.add(0, 0.05, 0)).axis(UP).radius(r * 0.65f).length(0.5f)
                        .lifetime(7).ramp(ramp).intensity(1.3f))
                .decal(centre.add(0, 0.01, 0), UP, (float) Math.min(4.0, LegFormsMath.BOMB_RADIUS * 0.8),
                        DecalKind.CHAR, FireLook.SCORCH_TICKS)
                .shake(centre, 0.3f, 12f, VfxSpec.ShakeKind.EXPLOSION)
                .emitter(VfxSpec.Emitter.ring(low, UP, r - 0.3f)
                        .count(24).speed(0.16f).scale(1.0f).lifetime(10).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(low, UP, r * 0.5f).sprite(VfxSprite.SPARK.id())
                        .count(14).speed(0.3f).scale(0.9f).lifetime(8).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(low, UP, r * 0.8f).sprite(VfxSprite.SMOKE.id())
                        .count(4).speed(0.04f).scale(1.0f).lifetime(9).ramp(VfxRamp.SMOKE).emissive(0f))
                .heat(centre.add(0, 0.5, 0), 0.9f)
                .build();
    }
}
