package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.BetrothalRules;
import com.avatarbending.item.water.BetrothalItem;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.List;

/** Client-only setup for Plan 2B's Water Tribe gear: item model properties (and later renderers). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterClientSetup {
    private WaterClientSetup() {}

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // avatarbending:fill = charges / max; the model swaps to the plump full skin above 0.
            ItemProperties.register(WaterItems.WATER_SKIN.get(), new ResourceLocation(AvatarBending.MODID, "fill"),
                    (stack, level, entity, seed) -> WaterSkinItem.charges(stack) / (float) WaterSkinItem.MAX_CHARGES);
            // Plan B Task 4: vanilla registers minecraft:blocking only for Items.SHIELD; the wolf
            // shield's model swaps to wolf_shield_blocking while it is raised.
            ItemProperties.register(WaterItems.WOLF_SHIELD.get(), new ResourceLocation("blocking"),
                    (stack, level, entity, seed) ->
                            entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0f : 0.0f);
            // Plan B Task 10: avatarbending:motif = 0 insignia, 1 full moon, 2 ocean wave (carved stone art).
            for (var pendant : List.of(WaterItems.BETROTHAL_NECKLACE, WaterItems.BETROTHAL_ARMBAND)) {
                ItemProperties.register(pendant.get(), new ResourceLocation(AvatarBending.MODID, "motif"),
                        (stack, level, entity, seed) -> BetrothalRules.motifIndex(BetrothalItem.motif(stack)));
            }
        });
    }

    /** Plan B Task 12: the painted ice-dodging mark on every player's forehead. */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new IceDodgingMarkLayer(renderer));
                renderer.addLayer(new IceGauntletLayer(renderer));
                renderer.addLayer(new WornGearLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Plan B Task 6: thrown weapons fly as their own 3D item model, spinning (SpinningThrownRenderer).
        event.registerEntityRenderer(WaterEntities.BOOMERANG.get(), ctx -> new SpinningThrownRenderer<>(ctx, 1.0f, 40f, 25f));
        event.registerEntityRenderer(WaterEntities.FLOWER_STAR.get(), ctx -> new SpinningThrownRenderer<>(ctx, 0.7f, 55f, 25f));
        // Plan B Task 8: the swamp skiff, raft hull with its own swamp-wood texture.
        event.registerEntityRenderer(WaterEntities.SWAMP_SKIFF.get(), SwampSkiffRenderer::new);

        // Plan B Task 7: the tangle mine bobs on the water as its 3D item model (TangleMineRenderer).
        event.registerEntityRenderer(WaterEntities.TANGLE_MINE.get(), TangleMineRenderer::new);
    }
}
