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

/**
 * Client registration of every creature (creatures lane): layer definitions, renderers, the mount
 * descend key (ruling C-10) and the {@link RiderInput} source that reads the local rider's keys.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CreatureClient {
    public static final ModelLayerLocation FLYING_BISON_CALF =
            new ModelLayerLocation(ResourceLocation.tryBuild(AvatarBending.MODID, "flying_bison_calf"), "main");
    public static final ModelLayerLocation FLYING_BISON =
            new ModelLayerLocation(ResourceLocation.tryBuild(AvatarBending.MODID, "flying_bison"), "main");

    public static final ModelLayerLocation OSTRICH_HORSE = layer("ostrich_horse");
    public static final ModelLayerLocation POLAR_BEAR_DOG = layer("polar_bear_dog");
    public static final ModelLayerLocation KOMODO_RHINO = layer("komodo_rhino");
    public static final ModelLayerLocation EEL_HOUND = layer("eel_hound");
    public static final ModelLayerLocation TURTLE_DUCK = layer("turtle_duck");
    public static final ModelLayerLocation KOI = layer("koi");
    public static final ModelLayerLocation ARMADILLO_LION = layer("armadillo_lion");
    public static final ModelLayerLocation CAT_OWL = layer("cat_owl");
    public static final ModelLayerLocation HOG_MONKEY = layer("hog_monkey");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.tryBuild(AvatarBending.MODID, name), "main");
    }
    public static final ModelLayerLocation WINGED_LEMUR =
            new ModelLayerLocation(ResourceLocation.tryBuild(AvatarBending.MODID, "winged_lemur"), "main");

    public static final KeyMapping MOUNT_DESCEND = new KeyMapping("key.avatarbending.mount_descend",
            InputConstants.Type.KEYSYM, com.avatarbending.primitive.BendingKeyDefaults.MOUNT_DESCEND, "key.categories.avatarbending");

    private CreatureClient() {}

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FLYING_BISON, FlyingBisonModelGeometry::createBodyLayer);
        event.registerLayerDefinition(FLYING_BISON_CALF, com.avatarbending.client.creatures.model.FlyingBisonCalfModelGeometry::createBodyLayer);
        event.registerLayerDefinition(OSTRICH_HORSE, com.avatarbending.client.creatures.model.OstrichHorseModelGeometry::createBodyLayer);
        event.registerLayerDefinition(POLAR_BEAR_DOG, com.avatarbending.client.creatures.model.PolarBearDogModelGeometry::createBodyLayer);
        event.registerLayerDefinition(KOMODO_RHINO, com.avatarbending.client.creatures.model.KomodoRhinoModelGeometry::createBodyLayer);
        event.registerLayerDefinition(EEL_HOUND, com.avatarbending.client.creatures.model.EelHoundModelGeometry::createBodyLayer);
        event.registerLayerDefinition(TURTLE_DUCK, com.avatarbending.client.creatures.model.TurtleDuckModelGeometry::createBodyLayer);
        event.registerLayerDefinition(KOI, com.avatarbending.client.creatures.model.KoiModelGeometry::createBodyLayer);
        event.registerLayerDefinition(WINGED_LEMUR, WingedLemurModelGeometry::createBodyLayer);
        event.registerLayerDefinition(HOG_MONKEY, com.avatarbending.client.creatures.model.HogMonkeyModelGeometry::createBodyLayer);
        event.registerLayerDefinition(ARMADILLO_LION, com.avatarbending.client.creatures.model.ArmadilloLionModelGeometry::createBodyLayer);
        event.registerLayerDefinition(CAT_OWL, com.avatarbending.client.creatures.model.CatOwlModelGeometry::createBodyLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreatureEntities.FLYING_BISON.get(), FlyingBisonRenderer::new);
        event.registerEntityRenderer(CreatureEntities.OSTRICH_HORSE.get(), ctx -> new CreatureMountRenderer<>(ctx, OSTRICH_HORSE,
                new com.avatarbending.client.creatures.model.CreatureMountModel.Anims(
                        com.avatarbending.client.creatures.model.OstrichHorseAnimations.WALK,
                        com.avatarbending.client.creatures.model.OstrichHorseAnimations.IDLE,
                        com.avatarbending.client.creatures.model.OstrichHorseAnimations.CALL,
                        com.avatarbending.client.creatures.model.OstrichHorseAnimations.ATTACK,
                        com.avatarbending.client.creatures.model.OstrichHorseAnimations.REAR, 2.4f, 2.5f),
                "ostrich_horse", 0.7f));
        event.registerEntityRenderer(CreatureEntities.POLAR_BEAR_DOG.get(), ctx -> new CreatureMountRenderer<>(ctx, POLAR_BEAR_DOG,
                new com.avatarbending.client.creatures.model.CreatureMountModel.Anims(
                        com.avatarbending.client.creatures.model.PolarBearDogAnimations.WALK,
                        com.avatarbending.client.creatures.model.PolarBearDogAnimations.IDLE,
                        com.avatarbending.client.creatures.model.PolarBearDogAnimations.CALL,
                        com.avatarbending.client.creatures.model.PolarBearDogAnimations.ATTACK,
                        com.avatarbending.client.creatures.model.PolarBearDogAnimations.REAR, 2.2f, 2.5f),
                "polar_bear_dog", 1.0f));
        event.registerEntityRenderer(CreatureEntities.KOMODO_RHINO.get(), ctx -> new CreatureMountRenderer<>(ctx, KOMODO_RHINO,
                new com.avatarbending.client.creatures.model.CreatureMountModel.Anims(
                        com.avatarbending.client.creatures.model.KomodoRhinoAnimations.WALK,
                        com.avatarbending.client.creatures.model.KomodoRhinoAnimations.IDLE,
                        com.avatarbending.client.creatures.model.KomodoRhinoAnimations.CALL,
                        com.avatarbending.client.creatures.model.KomodoRhinoAnimations.ATTACK,
                        com.avatarbending.client.creatures.model.KomodoRhinoAnimations.REAR, 1.8f, 2.5f),
                "komodo_rhino", 1.1f));
        event.registerEntityRenderer(CreatureEntities.EEL_HOUND.get(), ctx -> new SimpleCreatureRenderer<>(ctx,
                new com.avatarbending.client.creatures.model.EelHoundModel(ctx.bakeLayer(EEL_HOUND)), "eel_hound", 0.9f));
        event.registerEntityRenderer(CreatureEntities.TURTLE_DUCK.get(), ctx -> new SimpleCreatureRenderer<>(ctx,
                new com.avatarbending.client.creatures.model.TurtleDuckModel(ctx.bakeLayer(TURTLE_DUCK)), "turtle_duck", 0.3f));
        event.registerEntityRenderer(CreatureEntities.KOI.get(), KoiRenderer::new);
        event.registerEntityRenderer(CreatureEntities.WINGED_LEMUR.get(), WingedLemurRenderer::new);
        event.registerEntityRenderer(CreatureEntities.ARMADILLO_LION.get(), ctx -> new SimpleCreatureRenderer<>(ctx,
                new com.avatarbending.client.creatures.model.ArmadilloLionModel(ctx.bakeLayer(ARMADILLO_LION)), "armadillo_lion", 0.9f));
        event.registerEntityRenderer(CreatureEntities.CAT_OWL.get(), CatOwlRenderer::new);
        event.registerEntityRenderer(CreatureEntities.HOG_MONKEY.get(), ctx -> new SimpleCreatureRenderer<>(ctx,
                new com.avatarbending.client.creatures.model.HogMonkeyModel(ctx.bakeLayer(HOG_MONKEY)), "hog_monkey", 0.4f));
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
