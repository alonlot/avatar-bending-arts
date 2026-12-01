package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import com.avatarbending.item.air.AirbenderStaffItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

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

    /** Arrow tattoos on both player models (wide "default" and "slim"). */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        int added = 0;
        for (String skin : event.getSkins()) {
            EntityRenderer<? extends Player> renderer = event.getPlayerSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new AirAppearanceLayer(playerRenderer, "slim".equals(skin)));
                added++;
            }
        }
        if (added == 0) {
            AvatarBending.LOGGER.error("Air appearance layer: no player renderers found - arrow tattoos will not render");
        } else {
            AvatarBending.LOGGER.info("Air appearance layer attached to {} player renderer(s)", added);
        }
        AirAppearanceLayer.verifyTextures();
    }

    /** Open while the Open tag says so, plus a short hold after landing (see {@link GliderFoldHold}). */
    private static float openProperty(net.minecraft.world.item.ItemStack stack,
                                      net.minecraft.client.multiplayer.ClientLevel level,
                                      net.minecraft.world.entity.LivingEntity entity, int seed) {
        boolean tag = AirbenderStaffItem.isOpen(stack);
        if (entity == null || level == null) return tag ? 1f : 0f;
        return GliderFoldHold.showsOpen(tag, entity.getId(), level.getGameTime()) ? 1f : 0f;
    }

    /** Task 11: drives the `open` override in the glider staff models (Task 10's gen_air_staff.py). */
    @SubscribeEvent
    public static void registerGliderProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ResourceLocation open = new ResourceLocation(AvatarBending.MODID, "open");
            ItemProperties.register(AirItems.AIRBENDER_STAFF.get(), open, AirClientSetup::openProperty);
            ItemProperties.register(AirItems.MECHANIST_GLIDER.get(), open, AirClientSetup::openProperty);
        });
    }
}
