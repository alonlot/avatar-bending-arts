package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Avatar State's world VFX through the VFX toolkit (true bloom, vfx-engine lane): an awakening
 * burst (flash, shockwave, camera shake) and, for the whole state, an energy shell and a spinning
 * ring anchored to the Avatar. The eyes and tattoos glow client-side ({@code AvatarGlowClient}).
 */
public final class AvatarStateVfx {
    public static final ResourceLocation ID = new ResourceLocation(AvatarBending.MODID, "avatar_state");
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Radius of the wind sphere round the Avatar (about 3x body height across the diameter in the show). */
    public static final float SHELL_RADIUS = 2.6f;
    private static final Map<UUID, VfxHandle> AURAS = new HashMap<>();
    /** Fire ring (show: a flat ring of fire round the equator): hip height (0.55, so the camera at chest height does not see it across the torso), radius 1.8, 0.3 thick, tilted a little. */
    public static final float FIRE_RING_RADIUS = 1.8f;
    public static final float FIRE_RING_THICKNESS = 0.3f;
    public static final double FIRE_RING_Y = 0.55;
    /** Orbiting rocks and fire blobs: radius, tilt of their orbit plane (30 degrees) and the number of rocks. */
    public static final double ORBIT_RADIUS = 1.6;
    public static final double ORBIT_TILT = Math.toRadians(30);
    public static final int ROCKS = 4;
    /** Orbit speed, radians per tick; the orbit is re-sent every {@link #ORBIT_EVERY} ticks and lives a little longer. */
    public static final double ORBIT_SPEED = 0.11;
    public static final int ORBIT_EVERY = 2;
    /** Width of the air ribbons round the Avatar (the show's cream ribbons are about 0.4 of the body) and of the trailing one. */
    public static final float AIR_RIBBON_WIDTH = 0.3f;
    public static final int AIR_TRAIL_TICKS = AvatarRules.TRAIL_SHORT_TICKS;
    private static final Map<UUID, Integer> TRAIL = new HashMap<>();
    /** Avatars that run a big move: their aura is thinned and moved outward so the body and arm pose read. */
    private static final java.util.Set<UUID> BIG_MOVE = new java.util.HashSet<>();
    /** Width of the aura ribbons during a big move, and the radius they run at (low, round the feet). */
    public static final float MOVE_RIBBON_WIDTH = 0.1f;
    public static final double MOVE_RIBBON_RADIUS = SHELL_RADIUS + 0.9;

    /** Radius of the impact dome (blocks). */
    public static final float IMPACT_RADIUS = 3.4f;

    private AvatarStateVfx() {}

    static void awaken(ServerPlayer player) {
        if (player.connection == null) return;
        TRAIL.remove(player.getUUID());
        BIG_MOVE.remove(player.getUUID());
        // The player emitter reaches trackers AND the Avatar (forEntity with anchor == owner skips the
        // owner, who never counts as "not tracking" itself).
        var emitter = new ServerVfxEmitter(player, ID);
        Vec3 chest = player.position().add(0, 1.1, 0);
        emitter.play(VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, chest).radius(2.6f).lifetime(8).ramp(VfxRamp.LIGHTNING).intensity(2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, player.position().add(0, 0.1, 0)).axis(UP).radius(6f)
                        .lifetime(16).ramp(VfxRamp.AIR).intensity(1.2f))
                .shake(chest, 0.45f, 24f, VfxSpec.ShakeKind.EXPLOSION)
                .build());
        stop(player);
        AURAS.put(player.getUUID(), emitter.startAnchored(aura(player, AIR_TRAIL_TICKS)));
    }

    /** The whole held aura (sphere, rings, ribbons) with the anchored trailing ribbon showing {@code trailTicks} of the body's path. */
    static VfxSpec aura(ServerPlayer player, int trailTicks) {
        // A spinning ring of wind at the feet and the thin wind sphere below; the glowing eyes and arrow tattoos
        // stay the brightest elements.
        boolean move = BIG_MOVE.contains(player.getUUID());
        VfxSpec.Builder aura = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, 0.08, 0)).axis(UP).radius(move ? 2.3f : 1.4f).spin(-0.6f)
                        .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.AIR).intensity(move ? 0.4f : 0.7f));
        // The wind sphere of the show: a thin rim-lit bubble (very low fill) about 3x body height, slowly spinning,
        // centred on the chest so the body stays clearly visible inside; the body is levitated by AvatarState.
        aura.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, new Vec3(0, 1.1, 0)).axis(UP).radius(SHELL_RADIUS).arc(180f).spin(0.08f)
                .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.AIR).intensity(move ? 0.25f : 0.45f));
        // Sandy motes orbit low (round the feet): a mote drifting between the camera and the face would hide the eye glow (depth). Just outside the shell, and a few short ribbons of dust-wind round it.
        aura.emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.25, 0), UP, SHELL_RADIUS + 0.4f)
                .sprite(com.avatarbending.ability.air.AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                .count(1).speed(0.05f).scale(0.6f).lifetime(18));
        for (int k = 0; k < 3; k++) {
            double a0 = k * Math.PI * 2 / 3;
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                double a = a0 + i * 0.22;
                double r = move ? MOVE_RIBBON_RADIUS : SHELL_RADIUS + 0.35;
                // During a big move the ribbons run low and far out: none crosses the body or the raised arms.
                double y = move ? 0.15 + 0.2 * (1 + Math.sin(i * 0.5 + k)) : 1.1 + Math.sin(i * 0.5 + k) * 0.9;
                pts.add(new Vec3(Math.cos(a) * r, y, Math.sin(a) * r));
            }
            aura.ribbon(new VfxSpec.Ribbon(pts, move ? MOVE_RIBBON_WIDTH : AIR_RIBBON_WIDTH, 14, VfxRamp.AIR_DUST, move ? 0.5f : 0.7f));
        }
        // One long cream ribbon trailing behind the Avatar's real path (the show's air streamer).
        aura.ribbon(new VfxSpec.Ribbon(java.util.List.of(), move ? MOVE_RIBBON_WIDTH : AIR_RIBBON_WIDTH, 14, VfxRamp.AIR, move ? 0.5f : 0.9f, trailTicks));
        BenderData.of(player).ifPresent(d -> {
            BenderState st = d.state();
            if (st.bends(Element.FIRE)) {
                aura.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, move ? 0.3 : FIRE_RING_Y, 0)).axis(new Vec3(0.22, 1, 0.1).normalize())
                        .radius(move ? FIRE_RING_RADIUS + 0.9f : FIRE_RING_RADIUS).length(move ? 0.1f : FIRE_RING_THICKNESS).spin(1.5f)
                        .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.FIRE_GLOW).intensity(move ? 0.3f : 0.9f));
            }
            if (st.bends(Element.WATER)) {
                aura.mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, move ? 2.7 : 2.15, 0)).axis(new Vec3(-0.3, 1, 0.12).normalize())
                        .radius(1.45f).length(0.14f).spin(-1.1f)
                        .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.WATER).intensity(move ? 0.5f : 0.9f));
            }
        });
        return aura.build();
    }

    /**
     * A big move starts or ends for this Avatar: re-sends the held aura thinned and moved outward (low ribbons, a wider
     * and fainter ring at the feet, a fainter shell) while it runs, so the caster's body and arm pose read.
     */
    static void bigMove(ServerPlayer player, boolean on) {
        boolean was = on ? BIG_MOVE.add(player.getUUID()) : BIG_MOVE.remove(player.getUUID());
        if (!was) return;
        VfxHandle h = AURAS.get(player.getUUID());
        if (h == null || player.connection == null) return;
        Integer trail = TRAIL.get(player.getUUID());
        h.update(aura(player, trail != null ? trail : AIR_TRAIL_TICKS));
    }

    /** Position of an orbiting part at angle {@code a} on the tilted orbit round the chest. */
    static Vec3 orbitPoint(double a, double radius, double tilt, double phaseYaw) {
        double x = Math.cos(a) * radius, z = Math.sin(a) * radius * Math.cos(tilt), y = Math.sin(a) * radius * Math.sin(tilt);
        double c = Math.cos(phaseYaw), sn = Math.sin(phaseYaw);
        return new Vec3(x * c - z * sn, 1.1 + y, x * sn + z * c);
    }

    /**
     * The orbiting parts: rocks (earth) and fire blobs (fire) circle the Avatar on a tilted orbit. Parts of a
     * moving anchor cannot orbit by themselves, so the orbit is re-sent every {@link #ORBIT_EVERY} ticks as a
     * short one-shot spec at the current angle.
     */
    static void orbit(ServerPlayer player, BenderState s, int tick) {
        if (tick % ORBIT_EVERY != 0 || player.connection == null || !AURAS.containsKey(player.getUUID())) return;
        boolean earth = s.bends(Element.EARTH), fire = s.bends(Element.FIRE);
        if (!earth && !fire) return;
        Vec3 base = player.position();
        double a = tick * ORBIT_SPEED;
        VfxSpec.Builder b = VfxSpec.builder();
        if (earth) {
            for (int k = 0; k < ROCKS; k++) {
                Vec3 p = base.add(orbitPoint(a + k * Math.PI * 2 / ROCKS, ORBIT_RADIUS, ORBIT_TILT, 0));
                b.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, p).axis(UP).radius(k % 2 == 0 ? 0.2f : 0.14f).arc(180f).length(0.1f)
                        .lifetime(ORBIT_EVERY + 2).ramp(VfxRamp.LAVA_CRUST).intensity(1f));
            }
        }
        if (fire) {
            for (int k = 0; k < 2; k++) {
                Vec3 p = base.add(orbitPoint(-a * 0.8 + k * Math.PI, ORBIT_RADIUS + 0.15, -ORBIT_TILT, 0.8));
                b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, p).radius(0.22f)
                        .lifetime(ORBIT_EVERY + 2).ramp(VfxRamp.FIRE_GLOW).intensity(1f));
            }
        }
        new ServerVfxEmitter(player, ID).play(b.build());
    }

    /** Flying faster than {@link AvatarRules#FAST_FLIGHT_SPEED} lengthens the trailing ribbon; re-sent only when the length changes by a few ticks. */
    static void trail(ServerPlayer player, double speed) {
        VfxHandle h = AURAS.get(player.getUUID());
        if (h == null) return;
        int want = AvatarRules.trailTicks(speed);
        Integer have = TRAIL.get(player.getUUID());
        if (have != null && Math.abs(have - want) < 4) return;
        TRAIL.put(player.getUUID(), want);
        h.update(aura(player, want));
    }

    /** Dome-shaped shockwave where the flying Avatar hit a wall or the ground: small, visual only. */
    static void impact(ServerPlayer player, Vec3 at, Vec3 normal) {
        if (player.connection == null) return;
        new ServerVfxEmitter(player, ID).play(VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, at).axis(normal).radius(IMPACT_RADIUS).arc(90f).lifetime(14)
                        .ramp(VfxRamp.AIR).intensity(2.4f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, at).axis(normal).radius(IMPACT_RADIUS * 0.7f).arc(90f).lifetime(10)
                        .ramp(VfxRamp.AIR).intensity(2.0f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, at.add(normal.scale(0.05))).axis(normal).radius(IMPACT_RADIUS * 1.5f)
                        .lifetime(16).ramp(VfxRamp.AIR).intensity(1.8f))
                .emitter(VfxSpec.Emitter.ring(at, normal, IMPACT_RADIUS * 0.8f).sprite(com.avatarbending.ability.air.AirVfx.DUST)
                        .ramp(VfxRamp.AIR_BILLOW).count(30).speed(0.25f).scale(1.6f).lifetime(14))
                .shake(at, 0.2f, 10f)
                .build());
    }

    static void stop(ServerPlayer player) {
        TRAIL.remove(player.getUUID());
        BIG_MOVE.remove(player.getUUID());
        VfxHandle h = AURAS.remove(player.getUUID());
        if (h != null) h.stop();
    }
}
