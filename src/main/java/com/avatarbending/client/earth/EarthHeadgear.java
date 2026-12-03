package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.earth.EarthArmorItem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Sculpted Earth Kingdom headgear and garments as armor models (earth spec 5). The boxes and their UVs come
 * from {@code assets/avatarbending/headgear/earth_headgear.json}, written by
 * build_scripts/earth/generate_earth_armor_textures.py together with the textures, so geometry
 * and paint can never drift apart. Each style becomes a {@link LayerDefinition} whose head part
 * holds the boxes; vanilla's armor layer copies the wearer's pose onto it, so the hat follows the
 * head.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarthHeadgear {
    public static final String GEO = "/assets/avatarbending/headgear/earth_headgear.json"; // not geo/: GeckoLib parses that folder

    private static final Map<String, HumanoidModel<LivingEntity>> MODELS = new ConcurrentHashMap<>();

    private EarthHeadgear() {}

    public static ModelLayerLocation layer(String style) {
        return new ModelLayerLocation(new ResourceLocation(AvatarBending.MODID, "earth_headgear_" + style), "main");
    }

    /** One sculpted style: its boxes and its texture size. */
    public record Style(JsonArray boxes, int textureWidth, int textureHeight) {}

    /**
     * Parses the generated geometry: style -> boxes. A style is either a plain box list (head-only
     * headgear, 64x64) or an object {@code {"texture_size": [w, h], "boxes": [...]}}; each box may
     * name its humanoid {@code part} (default {@code head}) and set {@code mirror}.
     */
    public static Map<String, Style> styles() {
        try (InputStream in = EarthHeadgear.class.getResourceAsStream(GEO)) {
            if (in == null) throw new IllegalStateException("missing " + GEO);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, Style> out = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("styles").entrySet()) {
                if (e.getValue().isJsonArray()) {
                    out.put(e.getKey(), new Style(e.getValue().getAsJsonArray(), 64, 64));
                } else {
                    JsonObject st = e.getValue().getAsJsonObject();
                    JsonArray size = st.getAsJsonArray("texture_size");
                    out.put(e.getKey(), new Style(st.getAsJsonArray("boxes"), size.get(0).getAsInt(), size.get(1).getAsInt()));
                }
            }
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + GEO, e);
        }
    }

    /** The humanoid parts and vanilla's poses for them (HumanoidModel.createMesh). */
    private static final String[] PARTS = {"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"};

    private static PartPose pose(String part) {
        return switch (part) {
            case "right_arm" -> PartPose.offset(-5.0f, 2.0f, 0.0f);
            case "left_arm" -> PartPose.offset(5.0f, 2.0f, 0.0f);
            case "right_leg" -> PartPose.offset(-1.9f, 12.0f, 0.0f);
            case "left_leg" -> PartPose.offset(1.9f, 12.0f, 0.0f);
            default -> PartPose.ZERO;
        };
    }

    /**
     * Builds the layer. A box may carry an optional {@code "rotation": [xDeg, yDeg, zDeg]} and
     * {@code "pivot": [x, y, z]} (default 0,0,0 in the humanoid part's own frame): it then becomes a child part
     * posed at the pivot with the box origin read relative to the pivot. Boxes without rotation are unchanged.
     */
    public static LayerDefinition definition(Style style) {
        Map<String, CubeListBuilder> parts = new LinkedHashMap<>();
        for (String part : PARTS) parts.put(part, CubeListBuilder.create());
        java.util.List<JsonObject> rotated = new java.util.ArrayList<>();
        for (JsonElement el : style.boxes()) {
            JsonObject box = el.getAsJsonObject();
            String part = box.has("part") ? box.get("part").getAsString() : "head";
            CubeListBuilder builder = parts.get(part);
            if (builder == null) throw new IllegalStateException("unknown humanoid part " + part);
            if (box.has("rotation")) {
                rotated.add(box);
                continue;
            }
            addBox(builder, box, 0f, 0f, 0f);
        }
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, PartDefinition> defs = new LinkedHashMap<>();
        for (Map.Entry<String, CubeListBuilder> e : parts.entrySet()) {
            defs.put(e.getKey(), root.addOrReplaceChild(e.getKey(), e.getValue(), pose(e.getKey())));
        }
        int n = 0;
        for (JsonObject box : rotated) {
            String part = box.has("part") ? box.get("part").getAsString() : "head";
            float[] pv = box.has("pivot") ? floats(box.getAsJsonArray("pivot")) : new float[3];
            float[] rot = floats(box.getAsJsonArray("rotation"));
            CubeListBuilder b = CubeListBuilder.create();
            addBox(b, box, pv[0], pv[1], pv[2]);
            String name = (box.has("name") ? box.get("name").getAsString() : "box") + "_r" + n++;
            defs.get(part).addOrReplaceChild(name, b, PartPose.offsetAndRotation(pv[0], pv[1], pv[2],
                    (float) Math.toRadians(rot[0]), (float) Math.toRadians(rot[1]), (float) Math.toRadians(rot[2])));
        }
        return LayerDefinition.create(mesh, style.textureWidth(), style.textureHeight());
    }

    private static float[] floats(JsonArray a) {
        return new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static void addBox(CubeListBuilder builder, JsonObject box, float px, float py, float pz) {
        JsonArray uv = box.getAsJsonArray("uv");
        float[] o = floats(box.getAsJsonArray("origin"));
        float[] sz = floats(box.getAsJsonArray("size"));
        boolean mirror = box.has("mirror") && box.get("mirror").getAsBoolean();
        builder.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(mirror)
                .addBox(o[0] - px, o[1] - py, o[2] - pz, sz[0], sz[1], sz[2],
                        new CubeDeformation(box.get("inflate").getAsFloat()))
                .mirror(false);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (Map.Entry<String, Style> e : styles().entrySet()) {
            Style style = e.getValue();
            event.registerLayerDefinition(layer(e.getKey()), () -> definition(style));
        }
    }

    /**
     * Attaches the headgear model to every sculpted earth helmet. Items may not name client types
     * (ItemEntityClientBoundaryTest), so instead of overriding {@code Item#initializeClient} the
     * client sets Forge's own render-properties field, which {@code IClientItemExtensions.of(item)}
     * reads at render time. The field is added by Forge's patch, so its name is not obfuscated.
     */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item item : ForgeRegistries.ITEMS.getValues()) {
                if (item instanceof EarthArmorItem armor && armor.style() != null) {
                    ObfuscationReflectionHelper.setPrivateValue(Item.class, item,
                            extensions(armor::style, armor.getEquipmentSlot()), "renderProperties");
                }
            }
        });
    }

    @SubscribeEvent
    public static void onReload(EntityRenderersEvent.AddLayers event) {
        MODELS.clear(); // baked parts belong to the previous EntityModelSet
    }

    public static HumanoidModel<LivingEntity> model(String style) {
        return MODELS.computeIfAbsent(style, s ->
                new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer(s))));
    }

    /** {@code style} is read at render time (it may be null: a flat piece keeps the vanilla model). */
    public static IClientItemExtensions extensions(Supplier<String> style, EquipmentSlot itemSlot) {
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                         HumanoidModel<?> original) {
                String s = style.get();
                return slot == itemSlot && s != null ? model(s) : original;
            }
        };
    }
}
