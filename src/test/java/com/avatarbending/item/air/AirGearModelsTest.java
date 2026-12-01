package com.avatarbending.item.air;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The air gear item models (airbender staff, mechanist glider, metal fans; closed and open) are
 * Forge separate-transforms models with a 3D elements base and a flat gui icon. A bad path only shows
 * as the missing texture in a client, so every model must parse, every element face must stay inside
 * its texture, and every texture and parent model must exist.
 */
class AirGearModelsTest {
    private static final String ASSETS = "/assets/avatarbending/";
    private static final String NS = "avatarbending:";
    private static final List<String> ROOTS = List.of("airbender_staff", "airbender_staff_open",
            "mechanist_glider", "mechanist_glider_open", "metal_fans");

    private static JsonObject model(String name) throws IOException {
        try (InputStream in = AirGearModelsTest.class.getResourceAsStream(ASSETS + "models/item/" + name + ".json")) {
            assertNotNull(in, "missing model item/" + name);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static BufferedImage texture(String id) throws IOException {
        assertTrue(id.startsWith(NS + "item/"), id);
        try (InputStream in = AirGearModelsTest.class.getResourceAsStream(
                ASSETS + "textures/" + id.substring(NS.length()) + ".png")) {
            assertNotNull(in, "missing texture " + id);
            BufferedImage img = ImageIO.read(in);
            assertNotNull(img, id);
            return img;
        }
    }

    private static void checkTextures(JsonObject m, String where) throws IOException {
        if (!m.has("textures")) return;
        for (var e : m.getAsJsonObject("textures").entrySet()) {
            String id = e.getValue().getAsString();
            if (id.startsWith("minecraft:")) continue;
            texture(id);
        }
    }

    private static void checkParent(JsonObject m) throws IOException {
        if (!m.has("parent")) return;
        String p = m.get("parent").getAsString();
        if (p.startsWith(NS + "item/")) checkModel(model(p.substring((NS + "item/").length())));
    }

    private static void checkModel(JsonObject m) throws IOException {
        checkParent(m);
        checkTextures(m, "model");
        if (!m.has("elements")) return;
        JsonArray size = m.getAsJsonArray("texture_size");
        BufferedImage tex = texture(m.getAsJsonObject("textures").get("0").getAsString());
        assertEquals(tex.getWidth(), size.get(0).getAsInt(), "texture_size matches the png");
        assertEquals(tex.getHeight(), size.get(1).getAsInt());
        double k = tex.getWidth() / 16.0;
        int quads = 0;
        for (JsonElement el : m.getAsJsonArray("elements")) {
            JsonObject e = el.getAsJsonObject();
            for (JsonElement v : e.getAsJsonArray("from")) assertTrue(v.getAsDouble() >= -16 && v.getAsDouble() <= 32);
            for (JsonElement v : e.getAsJsonArray("to")) assertTrue(v.getAsDouble() >= -16 && v.getAsDouble() <= 32);
            if (e.has("rotation")) {
                double a = e.getAsJsonObject("rotation").get("angle").getAsDouble();
                assertTrue(Math.abs(a) <= 45 && Math.abs(a / 22.5 - Math.round(a / 22.5)) < 1e-9,
                        "element rotation must be a multiple of 22.5 within +-45: " + a);
            }
            for (var f : e.getAsJsonObject("faces").entrySet()) {
                JsonArray uv = f.getValue().getAsJsonObject().getAsJsonArray("uv");
                for (int i = 0; i < 4; i++) {
                    double v = uv.get(i).getAsDouble() * k;
                    assertTrue(v >= -1e-6 && v <= tex.getWidth() + 1e-6, "uv inside the texture: " + e.get("name"));
                }
                int x0 = (int) Math.round(uv.get(0).getAsDouble() * k), y0 = (int) Math.round(uv.get(1).getAsDouble() * k);
                int x1 = (int) Math.round(uv.get(2).getAsDouble() * k), y1 = (int) Math.round(uv.get(3).getAsDouble() * k);
                boolean any = false;
                for (int y = y0; y < y1 && !any; y++) for (int x = x0; x < x1; x++) {
                    if ((tex.getRGB(x, y) >>> 24) != 0) { any = true; break; }
                }
                assertTrue(any, "face is entirely transparent: " + e.get("name") + " " + f.getKey());
                quads++;
            }
        }
        assertTrue(quads > 0);
    }

    @Test
    void everyGearModelParsesAndReferencesExistingTextures() throws IOException {
        for (String root : ROOTS) {
            JsonObject m = model(root);
            assertEquals("forge:separate_transforms", m.get("loader").getAsString(), root);
            checkTextures(m, root);
            JsonObject base = m.getAsJsonObject("base");
            checkModel(base);
            JsonObject gui = m.getAsJsonObject("perspectives").getAsJsonObject("gui");
            checkParent(gui);
            checkTextures(gui, root + " gui");
            if (m.has("overrides")) {
                for (JsonElement o : m.getAsJsonArray("overrides")) {
                    String target = o.getAsJsonObject().get("model").getAsString();
                    assertTrue(ROOTS.contains(target.substring(NS.length() + "item/".length())), target);
                }
            }
        }
    }

    @Test
    void closedGliderStavesSwitchToTheirOpenModels() throws IOException {
        for (String base : List.of("airbender_staff", "mechanist_glider")) {
            JsonArray ov = model(base).getAsJsonArray("overrides");
            assertEquals(1, ov.size());
            assertEquals(1, ov.get(0).getAsJsonObject().getAsJsonObject("predicate").get(NS + "open").getAsInt());
            assertEquals(NS + "item/" + base + "_open", ov.get(0).getAsJsonObject().get("model").getAsString());
        }
    }

    @Test
    void heldDisplaysAreDefinedForBothHands() throws IOException {
        Set<String> need = Set.of("thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand",
                "firstperson_lefthand", "ground", "fixed");
        List<String> missing = new ArrayList<>();
        for (String name : List.of("airbender_staff_3d", "airbender_staff_open_3d", "mechanist_glider_3d",
                "mechanist_glider_open_3d", "metal_fans_3d")) {
            JsonObject d = model(name).getAsJsonObject("display");
            for (String n : need) if (!d.has(n)) missing.add(name + ":" + n);
        }
        assertTrue(missing.isEmpty(), "missing display transforms " + missing);
    }
}
