package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.vfx.CameraShake;
import com.avatarbending.primitive.vfx.ShakePolicy;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client camera shake: impacts and heavy casts add trauma to one {@link CameraShake}, attenuated by
 * the viewer's distance from the source ({@link CameraShake#attenuate}, nothing beyond the
 * impulse's radius, so a far cast by another player never moves your camera). Off with the
 * viewer's "cameraShake" setting and always off while spectating. Applied as small yaw, pitch and
 * roll offsets in {@link ViewportEvent.ComputeCameraAngles}; it never touches the player's real
 * rotation. Client only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class CameraShaker {

    private static final CameraShake SHAKE = new CameraShake(0x5EED5EEDL);
    private static long ticks;

    private CameraShaker() {}

    /** Applies a spec's shake impulse to this viewer. */
    public static void impulse(VfxSpec.Shake shake) {
        Minecraft mc = Minecraft.getInstance();
        if (!VfxConfig.cameraShake() || mc.player == null || mc.player.isSpectator()) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double distance = cam.distanceTo(shake.position());
        // Spec section 0: only earthquakes, big landings and explosions close to the camera shake it.
        SHAKE.add(ShakePolicy.trauma(ShakePolicy.Kind.valueOf(shake.kind().name()), shake.strength(),
                shake.radius(), distance));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SHAKE.clear();
            return;
        }
        if (mc.isPaused()) return;
        ticks++;
        SHAKE.tick();
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!SHAKE.active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!VfxConfig.cameraShake() || mc.player == null || mc.player.isSpectator()) {
            SHAKE.clear();
            return;
        }
        double t = (ticks + event.getPartialTick()) / 20.0;
        event.setYaw(event.getYaw() + SHAKE.yaw(t));
        event.setPitch(event.getPitch() + SHAKE.pitch(t));
        event.setRoll(event.getRoll() + SHAKE.roll(t));
    }
}
