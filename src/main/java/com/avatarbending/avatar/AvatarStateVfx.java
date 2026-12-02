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
        // A faint wind vortex rim round the body (no hard shell: it veiled the body and is not from the show);
        // the glowing eyes and arrow tattoos stay the brightest elements. A spinning ring of wind at the feet.
        VfxSpec.Builder aura = VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(MeshKind.RING, new Vec3(0, 0.08, 0)).axis(UP).radius(1.4f).spin(-0.6f)
                        .lifetime(AvatarRules.AVATAR_STATE_TICKS).ramp(VfxRamp.AIR).intensity(0.7f));
        com.avatarbending.ability.air.AirVfx.swirlRing(aura, new Vec3(0, 1.0, 0), 1.2f, 1, 14); // one sparse mote ring at the edge
        // A few thin wind ribbons arcing up round the body at the edge (radius 1.1, never in front of the torso/face).
        for (int k = 0; k < 3; k++) {
            double a0 = k * Math.PI * 2 / 3;
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                double a = a0 + i * 0.32;
                pts.add(new Vec3(Math.cos(a) * 1.1, 0.1 + i * 0.17, Math.sin(a) * 1.1));
            }
            aura.ribbon(new VfxSpec.Ribbon(pts, 0.12f, 14, VfxRamp.AIR, 0.9f));
        }
        AURAS.put(player.getUUID(), emitter.startAnchored(aura.build()));
    }

    static void stop(ServerPlayer player) {
        VfxHandle h = AURAS.remove(player.getUUID());
        if (h != null) h.stop();
    }
}
