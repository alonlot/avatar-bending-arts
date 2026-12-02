package com.avatarbending.item.water;

import com.google.gson.JsonArray;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 2B Tasks 2-3: the resource contract of the 20 Water Tribe armor pieces (water spec 4),
 * read straight from src/main. The full canon pixel asserts live in
 * {@code generate_water_armor_textures.py --check}; this test keeps the load-bearing ones (and the
 * UV hygiene the armor layer depends on) inside {@code ./gradlew test}.
 */
class WaterArmorResourcesTest {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");
    private static final Path WATER_ITEMS = Paths.get("src", "main", "java", "com", "avatarbending", "registry", "WaterItems.java");
    private static final Path FREEZE_TAG = Paths.get("src", "main", "resources", "data", "minecraft", "tags", "items",
            "freeze_immune_wearables.json");

    static final String[] SETS = {"water_tribe_parka", "southern_warrior", "wolf_armor", "northern_water_warrior", "foggy_swamp"};
    static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

    static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (String s : SETS) for (String p : PIECES) out.add(s + "_" + p);
        return out;
    }

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static BufferedImage png(Path p) throws IOException {
        assertTrue(Files.isRegularFile(p), "missing file " + p);
        BufferedImage img = ImageIO.read(p.toFile());
        assertNotNull(img, "not a readable PNG: " + p);
        return img;
    }

    private static BufferedImage layer(String set, int n) throws IOException {
        return png(ASSETS.resolve("textures/models/armor/" + set + "_layer_" + n + ".png"));
    }

    private static int alpha(BufferedImage img, int x, int y) { return img.getRGB(x, y) >>> 24; }
    private static int r(BufferedImage img, int x, int y) { return (img.getRGB(x, y) >> 16) & 0xFF; }
    private static int g(BufferedImage img, int x, int y) { return (img.getRGB(x, y) >> 8) & 0xFF; }
    private static int b(BufferedImage img, int x, int y) { return img.getRGB(x, y) & 0xFF; }

    @Test
    void waterItemsRegistersEachOfTheTwentyPiecesOnItsOwnLiteralLine() throws IOException {
        Matcher m = Pattern.compile("registerArmor\\(\"([a-z_]+)\"").matcher(Files.readString(WATER_ITEMS, StandardCharsets.UTF_8));
        Set<String> found = new LinkedHashSet<>();
        while (m.find()) assertTrue(found.add(m.group(1)), "registered twice: " + m.group(1));
        assertEquals(new LinkedHashSet<>(ids()), found, "drift D-4: one literal registerArmor line per piece");
    }

    @Test
    void everyPieceHasAGeneratedModelAnIconAndAName() throws IOException {
        JsonObject lang = json(ASSETS.resolve("lang/en_us.json"));
        for (String id : ids()) {
            JsonObject model = json(ASSETS.resolve("models/item/" + id + ".json"));
            assertEquals("minecraft:item/generated", model.get("parent").getAsString(), id);
            assertEquals("avatarbending:item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString(), id);
            BufferedImage icon = png(ASSETS.resolve("textures/item/" + id + ".png"));
            assertEquals(16, icon.getWidth(), id);
            assertEquals(16, icon.getHeight(), id);
            int opaque = 0;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (alpha(icon, x, y) != 0) opaque++;
            assertTrue(opaque >= 40, id + " icon looks empty");
            String key = "item.avatarbending." + id;
            assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "en_us.json lacks " + key);
        }
    }

    @Test
    void parkaAndNorthernWarriorAreExactlyTheFreezeImmuneSets() throws IOException {
        JsonObject tag = json(FREEZE_TAG);
        assertFalse(tag.get("replace").getAsBoolean(), "the vanilla tag must be extended, never replaced");
        Set<String> values = new TreeSet<>();
        JsonArray arr = tag.getAsJsonArray("values");
        arr.forEach(e -> values.add(e.getAsString()));
        Set<String> expected = new TreeSet<>();
        for (String s : new String[] {"water_tribe_parka", "northern_water_warrior"})
            for (String p : PIECES) expected.add("avatarbending:" + s + "_" + p);
        assertEquals(expected, values);
    }

    /** x, y, w, h: the UV regions the humanoid armor model samples (head, hat, body, arms, legs). */
    private static final int[][] LAYER1 = {{8, 0, 16, 8}, {0, 8, 32, 8}, {40, 0, 16, 8}, {32, 8, 32, 8},
            {20, 16, 16, 4}, {16, 20, 24, 12}, {44, 16, 8, 4}, {40, 20, 16, 12}, {4, 16, 8, 4}, {0, 20, 16, 12}};
    /** Leggings render the body and both legs only. */
    private static final int[][] LAYER2 = {{20, 16, 16, 4}, {16, 20, 24, 12}, {4, 16, 8, 4}, {0, 20, 16, 12}};

    private static boolean inAny(int x, int y, int[][] rs) {
        for (int[] q : rs) if (x >= q[0] && x < q[0] + q[2] && y >= q[1] && y < q[1] + q[3]) return true;
        return false;
    }

    @Test
    void sheetsAreSixtyFourByThirtyTwoAndPaintOnlySampledUv() throws IOException {
        for (String set : SETS) {
            for (int n = 1; n <= 2; n++) {
                BufferedImage img = layer(set, n);
                assertEquals(64, img.getWidth(), set + " layer " + n);
                assertEquals(32, img.getHeight(), set + " layer " + n);
                List<String> stray = new ArrayList<>();
                for (int y = 0; y < 32; y++)
                    for (int x = 0; x < 64; x++)
                        if (alpha(img, x, y) != 0 && !inAny(x, y, n == 1 ? LAYER1 : LAYER2)) stray.add(x + "," + y);
                assertTrue(stray.isEmpty(), set + "_layer_" + n + " paints UV its slot never samples: " + stray);
            }
            // Boots share layer 1's leg box with nothing else: the upper leg (rows 20-22) must stay
            // clear or the boots render full length.
            BufferedImage l1 = layer(set, 1);
            for (int y = 20; y < 23; y++)
                for (int x = 0; x < 16; x++)
                    assertEquals(0, alpha(l1, x, y), set + " boots paint the upper leg at " + x + "," + y);
        }
    }

    @Test
    void northernWarriorHasThreeRedForeheadLinesAboveTheBlackBandAndAMask() throws IOException {
        BufferedImage n = layer("northern_water_warrior", 1);
        // Head front face is (8,8)-(15,15): black forehead rows 9-10 with red lines, white band row 11, mask rows 13-15.
        List<Integer> redCols = new ArrayList<>();
        for (int x = 8; x < 16; x++) {
            boolean red = r(n, x, 9) > 170 && g(n, x, 9) < 70 && b(n, x, 9) < 70 && alpha(n, x, 9) != 0;
            boolean red2 = r(n, x, 10) > 170 && g(n, x, 10) < 70 && b(n, x, 10) < 70;
            assertEquals(red, red2, "each red line spans both forehead rows at column " + x);
            if (red) redCols.add(x - 8);
        }
        assertEquals(List.of(2, 4, 6), redCols, "three red lines across the forehead");
        for (int x = 8; x < 16; x++) {
            assertTrue(Math.min(r(n, x, 11), Math.min(g(n, x, 11), b(n, x, 11))) > 180, "white paint band at " + x);
            for (int y = 13; y < 16; y++) assertTrue(alpha(n, x, y) != 0, "the mask covers the mouth at " + x + "," + y);
            assertTrue(b(n, x, 15) > r(n, x, 15) + 30, "navy mask at " + x);
        }
        for (int c : List.of(1, 3, 5)) {
            int x = 8 + c;
            assertTrue(Math.max(r(n, x, 9), Math.max(g(n, x, 9), b(n, x, 9))) < 60,
                    "the red lines sit on black paint, not white (no flag stripes), at column " + c);
        }
    }

    @Test
    void wolfHelmetWearsAWolfFaceAboveAnOpenFace() throws IOException {
        BufferedImage w = layer("wolf_armor", 1);
        // Hat-shell front is (40,8)-(47,15): eyes at (42,9) and (45,9), nose at (43,10)/(44,10).
        for (int[] eye : new int[][] {{42, 9}, {45, 9}})
            assertTrue(r(w, eye[0], eye[1]) > 190 && b(w, eye[0], eye[1]) < 100, "amber wolf eye at " + eye[0]);
        assertTrue(Math.max(r(w, 43, 10), b(w, 43, 10)) < 60, "black nose");
        for (int x = 9; x < 15; x++)
            for (int y = 12; y < 16; y++)
                assertEquals(0, alpha(w, x, y), "the wearer's face shows under the snout at " + x + "," + y);
    }

    @Test
    void foggySwampLeavesTheFeetAndTheFlanksOfTheChestBare() throws IOException {
        BufferedImage f = layer("foggy_swamp", 1);
        for (int x = 0; x < 16; x++)
            for (int y = 30; y < 32; y++)
                assertEquals(0, alpha(f, x, y), "bare feet at " + x + "," + y);
        for (int y = 21; y < 32; y++) {
            assertEquals(0, alpha(f, 20, y), "bare chest beside the wooden guard (left edge)");
            assertEquals(0, alpha(f, 27, y), "bare chest beside the wooden guard (right edge)");
        }
        // The chest is straps and a small plate only; the head sheet is clear (the helmets are sculpted).
        int chest = 0;
        for (int x = 20; x < 28; x++)
            for (int y = 20; y < 32; y++)
                if (alpha(f, x, y) != 0) chest++;
        assertTrue(chest <= 28, "chest guard is straps and a small plate (" + chest + " px)");
        for (int x = 0; x < 64; x++)
            for (int y = 0; y < 16; y++)
                assertEquals(0, alpha(f, x, y), "the leaf hat is sculpted; sheet head clear at " + x + "," + y);
    }
}
