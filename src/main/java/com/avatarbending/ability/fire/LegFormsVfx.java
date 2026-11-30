package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.resources.ResourceLocation;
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
 *   <li>{@link #fireBomb}: the downward thrust going off: a ring racing out along the ground, a
 *       burst above the landing spot and heavy smoke.</li>
 * </ul>
 * {@code ramp} is {@code FIRE}, or {@code BLUE_FIRE} for a Master who opted in (the caller reads
 * {@code FirePassives.rampFor}).
 */
public final class LegFormsVfx {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final ResourceLocation LARGE_SMOKE = new ResourceLocation("minecraft", "large_smoke");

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
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 1.0, 7), 0.4f, 9, ramp, 1.8f))
                .emitter(VfxSpec.Emitter.sphere(to, 0.25f)
                        .count(14).speed(0.06f).scale(1.0f).lifetime(12).ramp(ramp))
                .emitter(VfxSpec.Emitter.point(from)
                        .radius(0.1f).count(6).speed(0.03f).scale(0.8f).lifetime(10).ramp(ramp))
                .heat(to, 0.5f)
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
                .ribbon(new VfxSpec.Ribbon(VfxSpec.Ribbon.arc(from, to, 0.0, 5), 0.35f, 8, ramp, 2.0f))
                .emitter(VfxSpec.Emitter.cone(from.add(dir.scale(1.0)), dir, 20f)
                        .count(18).speed(0.25f).scale(1.0f).lifetime(10).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(to, 0.2f)
                        .count(10).speed(0.05f).scale(0.9f).lifetime(10).ramp(ramp))
                .heat(to, 0.5f)
                .build();
    }

    /** @param centre the blast centre, on the surface it goes off against */
    public static VfxSpec fireBomb(Vec3 centre, VfxRamp ramp) {
        Vec3 low = centre.add(0, 0.15, 0);
        VfxSpec.Builder b = VfxSpec.builder();
        FireLook.impact(b, centre.add(0, 0.6, 0), ramp, 1f, true);
        return b
                // VFX engine: the downward bomb - a ground blast ring, a dome of fire and a scorch.
                // A standing ring of fire racing out over the blast (taller than the ground fire it lights).
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, low).axis(UP).radius((float) LegFormsMath.BOMB_RADIUS + 0.5f)
                        .length(2.2f).lifetime(14).ramp(ramp).intensity(1.8f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, low).axis(UP).radius((float) LegFormsMath.BOMB_RADIUS + 1f)
                        .length(1.2f).lifetime(11).ramp(ramp).intensity(1.5f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, low).axis(UP).radius((float) LegFormsMath.BOMB_RADIUS * 0.6f)
                        .arc(90f).lifetime(8).ramp(ramp))
                .decal(centre.add(0, 0.01, 0), UP, (float) Math.min(4.0, LegFormsMath.BOMB_RADIUS * 0.7),
                        DecalKind.SCORCH, FireLook.SCORCH_TICKS)
                .emitter(VfxSpec.Emitter.ring(low, UP, (float) (LegFormsMath.BOMB_RADIUS - 0.3))
                        .count(24).speed(0.14f).scale(1.2f).lifetime(12).ramp(ramp))
                .emitter(VfxSpec.Emitter.ring(low, UP, (float) (LegFormsMath.BOMB_RADIUS * 0.5))
                        .count(12).speed(0.1f).scale(1.0f).lifetime(12).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(centre.add(0, 0.6, 0), 0.6f)
                        .count(20).speed(0.15f).scale(1.2f).lifetime(14).ramp(ramp))
                .emitter(VfxSpec.Emitter.sphere(centre.add(0, 0.5, 0), 0.8f)
                        .sprite(VfxSprite.SMOKE.id()).count(8).speed(0.05f).scale(1.4f).lifetime(34)
                        .ramp(VfxRamp.SMOKE).emissive(0f))
                .heat(centre.add(0, 0.5, 0), 0.9f)
                .build();
    }
}
