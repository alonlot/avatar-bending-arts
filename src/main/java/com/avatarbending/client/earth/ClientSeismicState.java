package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicOverlayModel;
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
        MODEL.apply(active, fidelity, bpm, life, markers);
        if (active && !was) activeSince = ticks;
        if (!active) activeSince = -1;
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
    }
}
