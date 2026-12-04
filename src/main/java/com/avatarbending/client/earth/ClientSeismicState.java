package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicMarker;
import com.avatarbending.core.earth.SeismicOverlayModel;
import com.avatarbending.core.earth.SeismicOverlayStyle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * The local player's seismic overlay state (Plan 3B Task 16/17): the model the server's
 * {@code SSeismicSensePacket} fills, a 20 Hz client tick counter for the overlay's pulse, and the
 * tick the sense came on (the rings' phase). Markers age on the client tick. Cleared on logout and
 * respawn / dimension change. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientSeismicState {
    private static final SeismicOverlayModel MODEL = new SeismicOverlayModel();
    private static int ticks;
    private static int activeSince = -1;
    private static int stompAt = -1000;
    private static net.minecraft.world.phys.Vec3 stompOrigin = net.minecraft.world.phys.Vec3.ZERO;
    private static float stompReach;

    private ClientSeismicState() {}

    public static SeismicOverlayModel model() {
        return MODEL;
    }

    /** Client ticks since start (20 Hz), for the overlay pulse; never frame-counted. */
    public static int ticks() {
        return ticks;
    }

    /** Client ticks since the sense came on, or -1 while it is off. */
    public static int ticksOn() {
        return activeSince < 0 ? -1 : ticks - activeSince;
    }

    /** Applies a server update, noting when the sense switches on. */
    static void apply(boolean active, com.avatarbending.core.earth.SeismicFidelity fidelity, int bpm, int life,
                      List<com.avatarbending.core.earth.SeismicMarker> markers) {
        boolean was = MODEL.active();
        int delay = 0;
        boolean fresh = ticks > stompAt + 25; // reads repeat every 10 ticks while a sense is on; a new cast comes much later
        if (active && !was) {
            delay = SeismicOverlayStyle.REVEAL_TOGGLE_TICKS;
            startStomp(delay, 8f);
        } else if (fresh && hasKind(markers, SeismicMarker.CAVITY)) {
            delay = SeismicOverlayStyle.REVEAL_PROBE_TICKS;
            startStomp(delay, 8f);
        } else if (fresh && hasKind(markers, SeismicMarker.HEART)) {
            delay = SeismicOverlayStyle.REVEAL_HEART_TICKS;
            startStomp(delay, 3.5f);
        }
        MODEL.apply(active, fidelity, bpm, life, markers, delay);
        if (active && !was) activeSince = ticks;
        if (!active) activeSince = -1;
    }

    private static boolean hasKind(List<com.avatarbending.core.earth.SeismicMarker> markers, byte kind) {
        for (com.avatarbending.core.earth.SeismicMarker m : markers) if (m.kind() == kind) return true;
        return false;
    }

    private static void startStomp(int delay, float reach) {
        net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) return;
        stompAt = ticks + delay;
        stompOrigin = player.position();
        stompReach = reach;
    }

    /** Ticks (with the partial tick) since the foot landed, negative while it is still coming down. */
    public static float stompAge(float partial) {
        return ticks + partial - stompAt;
    }

    public static net.minecraft.world.phys.Vec3 stompOrigin() {
        return stompOrigin;
    }

    public static float stompReach() {
        return stompReach;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        MODEL.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onRespawnOrDimensionChange(ClientPlayerNetworkEvent.Clone event) {
        clear();
    }

    private static void clear() {
        MODEL.apply(false, 1, List.of());
        activeSince = -1;
        stompAt = -1000;
    }
}
