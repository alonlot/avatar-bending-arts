package com.avatarbending.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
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

    private AvatarStateVfx() {}

    static void awaken(ServerPlayer player) {
        if (player.connection == null) return;
        // The player emitter reaches trackers AND the Avatar (forEntity with anchor == owner skips the
        // owner, who never counts as "not tracking" itself).
        var emitter = new ServerVfxEmitter(player, ID);
        Vec3 chest = player.position().add(0, 1.1, 0);
        emitter.play(VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, chest).radius(2.6f).lifetime(8).ramp(VfxRamp.LIGHTNING).intensity(2f))
                .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, player.position().add(0, 0.1, 0)).axis(UP).radius(6f)
                        .lifetime(16).ramp(VfxRamp.AIR).intensity(1.2f))
                .shake(chest, 0.45f, 24f)
                .build());
        stop(player);
        // A spinning ring of wind at the feet and the thin wind sphere below; the glowing eyes and arrow tattoos
        // stay the brightest elements.
        VfxSpec.Builder aura = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, 0.08, 0)).axis(UP).radius(1.4f).spin(-0.6f)
                        .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.AIR).intensity(0.7f));
        // The wind sphere of the show: a thin rim-lit bubble (very low fill) about 3x body height, slowly spinning,
        // centred on the chest so the body stays clearly visible inside; the body is levitated by AvatarState.
        aura.mesh(VfxSpec.Mesh.of(MeshKind.SHELL, new Vec3(0, 1.1, 0)).axis(UP).radius(SHELL_RADIUS).arc(180f).spin(0.08f)
                .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.AIR).intensity(0.45f));
        // Sandy motes orbit low (round the feet): a mote drifting between the camera and the face would hide the eye glow (depth). Just outside the shell, and a few short ribbons of dust-wind round it.
        aura.emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.25, 0), UP, SHELL_RADIUS + 0.4f)
                .sprite(com.avatarbending.ability.air.AirVfx.DUST).ramp(VfxRamp.AIR_DUST)
                .count(1).speed(0.05f).scale(0.6f).lifetime(18));
        for (int k = 0; k < 3; k++) {
            double a0 = k * Math.PI * 2 / 3;
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                double a = a0 + i * 0.22;
                double r = SHELL_RADIUS + 0.35;
                pts.add(new Vec3(Math.cos(a) * r, 1.1 + Math.sin(i * 0.5 + k) * 0.9, Math.sin(a) * r));
            }
            aura.ribbon(new VfxSpec.Ribbon(pts, 0.1f, 14, VfxRamp.AIR_DUST, 0.7f));
        }
        AURAS.put(player.getUUID(), emitter.startAnchored(aura.build()));
    }

    static void stop(ServerPlayer player) {
        VfxHandle h = AURAS.remove(player.getUUID());
        if (h != null) h.stop();
    }
}
