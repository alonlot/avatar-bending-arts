package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only MOD-bus registrations for air. Tasks 11 and 12 add their hooks here. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirClientSetup {
    private AirClientSetup() {}

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        // Right above the crosshair layer: the ripple frames the crosshair but stays under chat,
        // titles and the key-hint panel.
        event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "air_hypersensitivity", HypersensitivityHud.OVERLAY);
    }
}
