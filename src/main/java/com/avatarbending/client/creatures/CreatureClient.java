package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;

import com.avatarbending.client.creatures.model.FlyingBisonModelGeometry;
import com.avatarbending.client.creatures.model.WingedLemurModelGeometry;
import com.avatarbending.entity.creatures.RiderInput;
import com.avatarbending.registry.CreatureEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Client registration of every creature (creatures lane): layer definitions, renderers, the mount
 * descend key (ruling C-10) and the {@link RiderInput} source that reads the local rider's keys.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CreatureClient {
    public static final ModelLayerLocation FLYING_BISON =
            new ModelLayerLocation(ResourceLocation.tryBuild(AvatarBending.MODID, "flying_bison"), "main");
    public static final ModelLayerLocation WINGED_LEMUR =
            new ModelLayerLocation(ResourceLocation.tryBuild(AvatarBending.MODID, "winged_lemur"), "main");

    public static final KeyMapping MOUNT_DESCEND = new KeyMapping("key.avatarbending.mount_descend",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.avatarbending");

    private CreatureClient() {}

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FLYING_BISON, FlyingBisonModelGeometry::createBodyLayer);
        event.registerLayerDefinition(WINGED_LEMUR, WingedLemurModelGeometry::createBodyLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreatureEntities.FLYING_BISON.get(), FlyingBisonRenderer::new);
        event.registerEntityRenderer(CreatureEntities.WINGED_LEMUR.get(), WingedLemurRenderer::new);
    }

    /** The winged lemur on a player's shoulder, on both player skins (spec 3.2). */
    @SubscribeEvent
    public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new LemurOnShoulderLayer<>(renderer, event.getEntityModels()));
        }
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(MOUNT_DESCEND);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        RiderInput.install(new RiderInput.Source() {
            @Override
            public boolean ascend(Player rider) {
                Minecraft mc = Minecraft.getInstance();
                return rider == mc.player && mc.player.input != null && mc.player.input.jumping;
            }

            @Override
            public boolean descend(Player rider) {
                Minecraft mc = Minecraft.getInstance();
                return rider == mc.player && MOUNT_DESCEND.isDown();
            }
        });
    }

}
