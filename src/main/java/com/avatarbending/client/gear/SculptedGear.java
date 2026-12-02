package com.avatarbending.client.gear;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.earth.EarthHeadgear;
import com.avatarbending.item.SculptedArmor;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared sculpted-armor mechanism (fire headgear, air garments). For each geometry file in
 * {@link #GEOMETRY_FILES} that exists under {@code assets/avatarbending/headgear/<name>.json} it
 * registers one layer per style ({@code avatarbending:<name>_<style>#main}) and, in client setup,
 * attaches the baked model to every {@link SculptedArmor} item with a style. Same JSON format and
 * box-to-part logic as {@link EarthHeadgear}, which it reuses. A missing file is skipped.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SculptedGear {
    public static final List<String> GEOMETRY_FILES = List.of("fire_headgear", "air_garments", "water_gear");

    private static final Map<String, HumanoidModel<LivingEntity>> MODELS = new ConcurrentHashMap<>();

    private SculptedGear() {}

    public static ModelLayerLocation layer(String geometry, String style) {
        return new ModelLayerLocation(new ResourceLocation(AvatarBending.MODID, geometry + "_" + style), "main");
    }

    /** Style -> boxes of one geometry file, or an empty map when the file does not exist. */
    static Map<String, EarthHeadgear.Style> styles(String name) {
        String path = "/assets/avatarbending/headgear/" + name + ".json";
        try (InputStream in = SculptedGear.class.getResourceAsStream(path)) {
            if (in == null) return Map.of();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, EarthHeadgear.Style> out = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("styles").entrySet()) {
                if (e.getValue().isJsonArray()) {
                    out.put(e.getKey(), new EarthHeadgear.Style(e.getValue().getAsJsonArray(), 64, 64));
                } else {
                    JsonObject st = e.getValue().getAsJsonObject();
                    JsonArray size = st.getAsJsonArray("texture_size");
                    out.put(e.getKey(), new EarthHeadgear.Style(st.getAsJsonArray("boxes"),
                            size.get(0).getAsInt(), size.get(1).getAsInt()));
                }
            }
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (String name : GEOMETRY_FILES) {
            for (Map.Entry<String, EarthHeadgear.Style> e : styles(name).entrySet()) {
                EarthHeadgear.Style style = e.getValue();
                event.registerLayerDefinition(layer(name, e.getKey()), () -> EarthHeadgear.definition(style));
            }
        }
    }

    /** Sets Forge's renderProperties field (items must not name client types), as EarthHeadgear does. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item item : ForgeRegistries.ITEMS.getValues()) {
                if (item instanceof SculptedArmor sculpted && sculpted.sculptStyle() != null
                        && item instanceof ArmorItem armor) {
                    ObfuscationReflectionHelper.setPrivateValue(Item.class, item,
                            extensions(sculpted, armor.getEquipmentSlot()), "renderProperties");
                }
            }
        });
    }

    @SubscribeEvent
    public static void onReload(EntityRenderersEvent.AddLayers event) {
        MODELS.clear();
    }

    private static HumanoidModel<LivingEntity> model(String geometry, String style) {
        return MODELS.computeIfAbsent(geometry + "_" + style, k ->
                new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer(geometry, style))));
    }

    private static IClientItemExtensions extensions(SculptedArmor armor, EquipmentSlot itemSlot) {
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                         HumanoidModel<?> original) {
                String s = armor.sculptStyle();
                return slot == itemSlot && s != null ? model(armor.sculptGeometry(), s) : original;
            }
        };
    }
}
