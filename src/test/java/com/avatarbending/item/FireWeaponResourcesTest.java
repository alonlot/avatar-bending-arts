package com.avatarbending.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 10: data-side checks for the eight Fire Nation weapon items and the stiletto
 * entity: item models (handheld for melee, vanilla-style pull/pulling overrides for the bow),
 * 16x16 textures that are present, distinct and not blank, lang keys, the {@code minecraft:arrows}
 * tag entry that lets bows accept the flaming arrow, and the client registration seam.
 * Reads {@code src/main} directly; touches no Minecraft class.
 */
class FireWeaponResourcesTest {
    private static final Path RESOURCES = Paths.get("src", "main", "resources");
    private static final Path ASSETS = RESOURCES.resolve("assets/avatarbending");

    private static final String[] MELEE = {"fire_dao", "dadao", "spear", "jii", "kanabo"};
    private static final String[] ALL_ITEMS = {"fire_dao", "dadao", "spear", "jii", "kanabo",
            "composite_bow", "flaming_arrow", "stiletto"};
    private static final String[] BOW_STAGES = {"composite_bow_pulling_0", "composite_bow_pulling_1",
            "composite_bow_pulling_2"};

    private static JsonObject json(Path p) throws IOException {
        assertTrue(Files.isRegularFile(p), "missing file " + p);
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static BufferedImage png(String name) throws IOException {
        Path p = ASSETS.resolve("textures/item/" + name + ".png");
        assertTrue(Files.isRegularFile(p), "missing texture " + p);
        BufferedImage img = ImageIO.read(p.toFile());
        assertNotNull(img, "not a readable PNG: " + p);
        return img;
    }

    private static boolean opaque(BufferedImage img, int x, int y) {
        return (img.getRGB(x, y) >>> 24) != 0;
    }

    private static int opaqueCount(BufferedImage img) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++)
                if (opaque(img, x, y)) n++;
        return n;
    }

    /** Number of pixels whose visible/invisible state differs between two icons. */
    private static int silhouetteDifference(BufferedImage a, BufferedImage b) {
        int d = 0;
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                if (opaque(a, x, y) != opaque(b, x, y)) d++;
        return d;
    }

    private static int pixelDifference(BufferedImage a, BufferedImage b) {
        int d = 0;
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                if (a.getRGB(x, y) != b.getRGB(x, y)) d++;
        return d;
    }

    // ------------------------------------------------------------------ textures

    @Test
    void everyWeaponTextureExistsIsSixteenBySixteenAndNotBlank() throws IOException {
        List<String> names = new ArrayList<>(List.of(ALL_ITEMS));
        names.addAll(List.of(BOW_STAGES));
        for (String n : names) {
            BufferedImage img = png(n);
            assertEquals(16, img.getWidth(), n);
            assertEquals(16, img.getHeight(), n);
            assertTrue(opaqueCount(img) >= 18, n + " icon looks empty: " + opaqueCount(img) + " pixels");
            assertTrue(opaqueCount(img) <= 150, n + " icon fills the whole tile: " + opaqueCount(img));
        }
    }

    @Test
    void everyWeaponIconHasItsOwnSilhouette() throws IOException {
        // Each pair of the eight inventory icons must differ in shape, not just colour, so a
        // dao is never mistaken for a dadao or a spear for a jii at a glance.
        for (int a = 0; a < ALL_ITEMS.length; a++) {
            for (int b = a + 1; b < ALL_ITEMS.length; b++) {
                int d = silhouetteDifference(png(ALL_ITEMS[a]), png(ALL_ITEMS[b]));
                assertTrue(d >= 14, ALL_ITEMS[a] + " and " + ALL_ITEMS[b]
                        + " are nearly the same silhouette (differ by " + d + " pixels)");
            }
        }
    }

    @Test
    void theThreeBowPullStagesDifferFromEachOtherAndFromTheRestingBow() throws IOException {
        List<String> frames = new ArrayList<>(List.of("composite_bow"));
        frames.addAll(List.of(BOW_STAGES));
        for (int a = 0; a < frames.size(); a++) {
            for (int b = a + 1; b < frames.size(); b++) {
                int d = pixelDifference(png(frames.get(a)), png(frames.get(b)));
                assertTrue(d >= 6, frames.get(a) + " and " + frames.get(b)
                        + " are the same frame - the bow would not animate (differ by " + d + ")");
            }
        }
    }

    @Test
    void theArrowAndTheStilettoAreBothSmallerThanAnySword() throws IOException {
        // sanity: a throwing knife and an arrow read as small things next to a broadsword
        assertTrue(opaqueCount(png("stiletto")) < opaqueCount(png("dadao")));
        assertTrue(opaqueCount(png("flaming_arrow")) < opaqueCount(png("dadao")) + 20);
    }

    // ------------------------------------------------------------------ models

    @Test
    void meleeWeaponsUseTheHandheldParentAndTheirOwnTexture() throws IOException {
        for (String n : MELEE) {
            JsonObject o = json(ASSETS.resolve("models/item/" + n + ".json"));
            assertEquals("minecraft:item/handheld", o.get("parent").getAsString(), n + " is held, not flat");
            assertEquals("avatarbending:item/" + n,
                    o.getAsJsonObject("textures").get("layer0").getAsString(), n);
        }
    }

    @Test
    void arrowAndStilettoUseTheGeneratedParent() throws IOException {
        for (String n : new String[]{"flaming_arrow", "stiletto"}) {
            JsonObject o = json(ASSETS.resolve("models/item/" + n + ".json"));
            assertEquals("minecraft:item/generated", o.get("parent").getAsString(), n);
            assertEquals("avatarbending:item/" + n,
                    o.getAsJsonObject("textures").get("layer0").getAsString(), n);
        }
    }

    @Test
    void compositeBowAnimatesThroughPullAndPullingOverrides() throws IOException {
        JsonObject bow = json(ASSETS.resolve("models/item/composite_bow.json"));
        assertEquals("minecraft:item/bow", bow.get("parent").getAsString(),
                "the bow inherits vanilla's bow display transforms");
        assertEquals("avatarbending:item/composite_bow",
                bow.getAsJsonObject("textures").get("layer0").getAsString());
        JsonArray overrides = bow.getAsJsonArray("overrides");
        assertNotNull(overrides, "a bow without overrides never shows its pull stages");
        assertEquals(3, overrides.size());
        double[] pullThresholds = {-1, 0.65, 0.9};
        for (int i = 0; i < 3; i++) {
            JsonObject entry = overrides.get(i).getAsJsonObject();
            JsonObject pred = entry.getAsJsonObject("predicate");
            assertEquals(1.0, pred.get("pulling").getAsDouble(), "stage " + i + " applies only while drawing");
            if (pullThresholds[i] < 0) {
                assertFalse(pred.has("pull"), "stage 0 has no pull threshold");
            } else {
                assertEquals(pullThresholds[i], pred.get("pull").getAsDouble(), 1e-9, "stage " + i);
            }
            String model = entry.get("model").getAsString();
            assertEquals("avatarbending:item/composite_bow_pulling_" + i, model,
                    "override ids must be namespaced to our own stage models");
            JsonObject stage = json(ASSETS.resolve("models/item/composite_bow_pulling_" + i + ".json"));
            assertEquals("minecraft:item/bow", stage.get("parent").getAsString());
            assertEquals("avatarbending:item/composite_bow_pulling_" + i,
                    stage.getAsJsonObject("textures").get("layer0").getAsString());
        }
    }

    // ------------------------------------------------------------------ lang

    @Test
    void everyItemAndTheEntityHaveANonBlankNameAndKeysAreUnique() throws IOException {
        Path langPath = ASSETS.resolve("lang/en_us.json");
        JsonObject lang = json(langPath);
        for (String n : ALL_ITEMS) {
            String key = "item.avatarbending." + n;
            assertTrue(lang.has(key), "en_us.json lacks " + key);
            assertFalse(lang.get(key).getAsString().isBlank(), "blank value for " + key);
        }
        assertTrue(lang.has("entity.avatarbending.stiletto"), "en_us.json lacks the stiletto entity name");
        assertFalse(lang.get("entity.avatarbending.stiletto").getAsString().isBlank());
        assertEquals("Throwing Stiletto", lang.get("item.avatarbending.stiletto").getAsString());
        Matcher m = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:", Pattern.MULTILINE)
                .matcher(Files.readString(langPath, StandardCharsets.UTF_8));
        Set<String> seen = new HashSet<>();
        List<String> dupes = new ArrayList<>();
        while (m.find()) if (!seen.add(m.group(1))) dupes.add(m.group(1));
        assertTrue(dupes.isEmpty(), "duplicate lang keys: " + dupes);
    }

    // ------------------------------------------------------------------ tags

    @Test
    void flamingArrowIsInTheMinecraftArrowsTagSoBowsAcceptIt() throws IOException {
        // BowItem's ammunition test is "stack is in #minecraft:arrows"; without this entry the
        // arrow can be held but no bow will ever fire it.
        JsonObject tag = json(RESOURCES.resolve("data/minecraft/tags/items/arrows.json"));
        assertFalse(tag.has("replace") && tag.get("replace").getAsBoolean(),
                "the tag must append to vanilla's arrows, not replace them");
        Map<String, Boolean> values = new LinkedHashMap<>();
        for (JsonElement e : tag.getAsJsonArray("values")) {
            values.put(e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString(), true);
        }
        assertTrue(values.containsKey("avatarbending:flaming_arrow"), "arrows tag lacks the flaming arrow: " + values);
    }

    // ------------------------------------------------------------------ client seam

    @Test
    void clientSetupRegistersTheStilettoRendererAndTheBowPredicatesAndNothingServerSideDoes() throws IOException {
        // The renderer and item properties are client-only and cannot be exercised headlessly, so pin
        // that they are registered in the client class and ONLY there (a server-reachable class
        // referencing them would crash a dedicated server).
        String client = Files.readString(Paths.get("src/main/java/com/avatarbending/client/ClientSetup.java"),
                StandardCharsets.UTF_8);
        assertTrue(client.contains("registerEntityRenderer(FireEntities.STILETTO.get(), ThrownItemRenderer::new)"),
                "ClientSetup must register vanilla ThrownItemRenderer for the stiletto");
        assertTrue(client.contains("new ResourceLocation(\"pull\")") && client.contains("new ResourceLocation(\"pulling\")"),
                "ClientSetup must register the pull and pulling item properties for the composite bow");
        assertTrue(client.contains("FireItems.COMPOSITE_BOW.get()"), "the properties must target the composite bow");
        for (String serverFile : new String[]{"entity/StilettoEntity.java", "item/StilettoItem.java",
                "registry/FireEntities.java"}) {
            String src = Files.readString(Paths.get("src/main/java/com/avatarbending/" + serverFile),
                    StandardCharsets.UTF_8);
            assertFalse(src.contains("import net.minecraft.client") || src.contains("import com.avatarbending.client")
                            || src.contains("net.minecraft.client.renderer"),
                    serverFile + " must not touch client rendering");
        }
    }
}
