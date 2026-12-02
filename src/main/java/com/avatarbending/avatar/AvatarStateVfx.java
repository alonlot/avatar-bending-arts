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
        com.avatarbending.ability.air.AirVfx.vortexShell(aura, new Vec3(0, 0.2, 0), 1.0f, 2.0f, 1.15f, 1);
        AURAS.put(player.getUUID(), emitter.startAnchored(aura.build()));
    }

    static void stop(ServerPlayer player) {
        VfxHandle h = AURAS.remove(player.getUUID());
        if (h != null) h.stop();
    }
}
