package com.avatarbending.item;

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
 * Plan 1E Task 9: data-side checks for the 22 Fire Nation armor items (5 sets x 4 pieces + the
 * two regalia headpieces). Reads src/main/resources directly. Touches no production class, so
 * it describes the resource contract on its own.
 *
 * <p>The UV checks encode the vanilla humanoid armor model layout (verified against vanilla's
 * iron_layer_1 / iron_layer_2): colour must land on a face of a part the slot actually renders,
 * boots must not paint the upper leg (or the boots would render full length), and leggings must
 * not paint the chest or arms.
 */
class FireArmorResourcesTest {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");

    static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    /** Four-piece sets, in Fire spec section 4 order. */
    static final String[] SETS = {"fire_army_light", "fire_army_heavy", "imperial_firebender",
            "yuyan_archer", "fire_sage"};
    /** Section 5 headpieces: helmet slot only, each its own material so each has its own texture. */
    static final String[] REGALIA = {"fire_lord_headpiece", "crown_prince_headpiece"};

    static List<String> allItemNames() {
        List<String> out = new ArrayList<>();
        for (String s : SETS) for (String p : PIECES) out.add(s + "_" + p);
        for (String r : REGALIA) out.add(r);
        return out;
    }

    /** Layer texture names ("<name>_layer_N.png"): sets have layer 1 and 2; regalia layer 1 only. */
    static Map<String, int[]> layersByMaterial() {
        Map<String, int[]> m = new LinkedHashMap<>();
        for (String s : SETS) m.put(s, new int[]{1, 2});
        for (String r : REGALIA) m.put(r, new int[]{1});
        return m;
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

    // ---------------------------------------------------------------- inventory

    @Test
    void twentyTwoItemsAreDeclared() {
        assertEquals(22, allItemNames().size());
    }

    @Test
    void everyItemHasAGeneratedModelPointingAtAnExistingSixteenBySixteenTexture() throws IOException {
        for (String name : allItemNames()) {
            Path model = ASSETS.resolve("models/item/" + name + ".json");
            assertTrue(Files.isRegularFile(model), "missing item model " + model);
            JsonObject o = json(model);
            assertEquals("minecraft:item/generated", o.get("parent").getAsString(), name);
            String layer0 = o.getAsJsonObject("textures").get("layer0").getAsString();
            assertEquals("avatarbending:item/" + name, layer0, name + " model must be namespaced and name its own icon");
            BufferedImage icon = png(ASSETS.resolve("textures/item/" + name + ".png"));
            assertEquals(16, icon.getWidth(), name);
            assertEquals(16, icon.getHeight(), name);
            assertTrue(opaque(icon, 0, 0, 16, 16) >= 40, name + " icon looks empty");
        }
    }

    @Test
    void everyArmorLayerSheetExistsAndIsSixtyFourByThirtyTwo() throws IOException {
        for (Map.Entry<String, int[]> e : layersByMaterial().entrySet()) {
            for (int layer : e.getValue()) {
                BufferedImage img = png(ASSETS.resolve(
                        "textures/models/armor/" + e.getKey() + "_layer_" + layer + ".png"));
                assertEquals(64, img.getWidth(), e.getKey() + " layer " + layer);
                assertEquals(32, img.getHeight(), e.getKey() + " layer " + layer);
            }
        }
    }

    @Test
    void everyItemHasANonBlankDisplayNameAndKeysAreUnique() throws IOException {
        Path langPath = ASSETS.resolve("lang/en_us.json");
        JsonObject lang = json(langPath);
        for (String name : allItemNames()) {
            String key = "item.avatarbending." + name;
            assertTrue(lang.has(key), "en_us.json lacks " + key);
            assertFalse(lang.get(key).getAsString().isBlank(), "blank lang value for " + key);
        }
        // Gson silently keeps the last duplicate, so count raw keys.
        Matcher m = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:", Pattern.MULTILINE)
                .matcher(Files.readString(langPath, StandardCharsets.UTF_8));
        Set<String> seen = new HashSet<>();
        List<String> dupes = new ArrayList<>();
        while (m.find()) if (!seen.add(m.group(1))) dupes.add(m.group(1));
        assertTrue(dupes.isEmpty(), "duplicate lang keys: " + dupes);
    }

    // ---------------------------------------------------------------- UV regions

    /** x, y, w, h in layer-sheet pixels. */
    private record R(int x, int y, int w, int h) {}

    private static int opaque(BufferedImage img, int x, int y, int w, int h) {
        int n = 0;
        for (int j = y; j < y + h; j++)
            for (int i = x; i < x + w; i++)
                if ((img.getRGB(i, j) >>> 24) != 0) n++;
        return n;
    }

    private static int opaque(BufferedImage img, R r) {
        return opaque(img, r.x, r.y, r.w, r.h);
    }

    private static boolean inAny(int x, int y, R... rs) {
        for (R r : rs) if (x >= r.x && x < r.x + r.w && y >= r.y && y < r.y + r.h) return true;
        return false;
    }

    // Box-UV nets of the humanoid armor model (head 8x8x8 @0,0; hat @32,0; body 8x12x4 @16,16;
    // arm 4x12x4 @40,16; leg 4x12x4 @0,16): top+bottom faces in the upper strip, four side
    // faces below. The net's empty corners are dead space no face ever samples.
    private static final R HEAD_TB = new R(8, 0, 16, 8), HEAD_SIDES = new R(0, 8, 32, 8);
    private static final R HAT_TB = new R(40, 0, 16, 8), HAT_SIDES = new R(32, 8, 32, 8);
    private static final R BODY_TB = new R(20, 16, 16, 4), BODY_SIDES = new R(16, 20, 24, 12);
    private static final R ARM_TB = new R(44, 16, 8, 4), ARM_SIDES = new R(40, 20, 16, 12);
    private static final R LEG_TB = new R(4, 16, 8, 4), LEG_SIDES = new R(0, 20, 16, 12);

    private static final R[] LAYER1_ALLOWED = {HEAD_TB, HEAD_SIDES, HAT_TB, HAT_SIDES,
            BODY_TB, BODY_SIDES, ARM_TB, ARM_SIDES, LEG_TB, LEG_SIDES};
    /** Leggings render the body and both legs only. */
    private static final R[] LAYER2_ALLOWED = {BODY_TB, BODY_SIDES, LEG_TB, LEG_SIDES};

    private static List<String> strayPixels(BufferedImage img, R[] allowed) {
        List<String> bad = new ArrayList<>();
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++)
                if ((img.getRGB(x, y) >>> 24) != 0 && !inAny(x, y, allowed))
                    bad.add("(" + x + "," + y + ")");
        return bad;
    }

    @Test
    void layerOnePaintsOnlyUvRegionsAModelPartActuallySamples() throws IOException {
        for (String set : layersByMaterial().keySet()) {
            BufferedImage l1 = png(ASSETS.resolve("textures/models/armor/" + set + "_layer_1.png"));
            List<String> bad = strayPixels(l1, LAYER1_ALLOWED);
            assertTrue(bad.isEmpty(), set + "_layer_1 paints dead UV space (never sampled): " + bad);
        }
    }

    @Test
    void layerTwoPaintsOnlyBodyAndLegRegions() throws IOException {
        for (String set : SETS) {
            BufferedImage l2 = png(ASSETS.resolve("textures/models/armor/" + set + "_layer_2.png"));
            List<String> bad = strayPixels(l2, LAYER2_ALLOWED);
            assertTrue(bad.isEmpty(), set + "_layer_2 paints UV the leggings model never samples "
                    + "(head, hat, arms or dead space): " + bad);
        }
    }

    @Test
    void helmetChestplateAndBootsEachGetColourOnTheirOwnRegions() throws IOException {
        for (String set : SETS) {
            BufferedImage l1 = png(ASSETS.resolve("textures/models/armor/" + set + "_layer_1.png"));
            // helmet: head top and the four side faces
            // Yuyan's helmet is a headband (canon: headband with a small triangle): open crown, so
            // its top face is deliberately bare and its sides are a band, not full coverage.
            boolean headband = set.equals("yuyan_archer");
            assertTrue(headband || opaque(l1, new R(8, 0, 8, 8)) >= 40, set + " helmet top face is bare");
            assertTrue(opaque(l1, HEAD_SIDES) >= (headband ? 50 : 100), set + " helmet side faces are bare");
            // chestplate: body front/back/sides rows 20..28 and the arm (shoulder) region
            assertTrue(opaque(l1, new R(16, 20, 24, 9)) >= 120, set + " chestplate body is bare");
            assertTrue(opaque(l1, new R(40, 20, 16, 6)) >= 16 || opaque(l1, new R(44, 16, 4, 4)) >= 8,
                    set + " chestplate shoulders/arms are bare");
            // boots: sole + lower leg rows 26..31
            assertTrue(opaque(l1, new R(8, 16, 4, 4)) >= 8, set + " boot sole is bare");
            assertTrue(opaque(l1, new R(0, 26, 16, 6)) >= 60, set + " boot uppers are bare");
        }
    }

    @Test
    void bootsDoNotPaintTheUpperLegSoTheyAreNotFullLength() throws IOException {
        for (String set : SETS) {
            BufferedImage l1 = png(ASSETS.resolve("textures/models/armor/" + set + "_layer_1.png"));
            assertEquals(0, opaque(l1, new R(0, 20, 16, 6)),
                    set + "_layer_1 paints leg rows 20..25 - the boots would render knee-high or longer");
        }
    }

    @Test
    void leggingsCoverTheThighsAndWaistButNotTheChestOrAnkles() throws IOException {
        for (String set : SETS) {
            BufferedImage l2 = png(ASSETS.resolve("textures/models/armor/" + set + "_layer_2.png"));
            assertTrue(opaque(l2, new R(0, 20, 16, 9)) >= 100, set + " leggings leg sides are bare");
            assertTrue(opaque(l2, new R(4, 16, 4, 4)) >= 8, set + " leggings leg top face is bare");
            assertTrue(opaque(l2, new R(16, 27, 24, 5)) >= 60, set + " leggings waist is bare");
            assertEquals(0, opaque(l2, new R(16, 20, 24, 7)),
                    set + "_layer_2 paints body rows 20..26 - the leggings would render a corset over the chest");
            assertEquals(0, opaque(l2, new R(0, 29, 16, 3)),
                    set + "_layer_2 paints ankle rows 29..31 - those belong to the boots (layer 1)");
        }
    }

    @Test
    void regaliaPaintTheHeadAndHatOnlyAndAreDistinctFromEachOther() throws IOException {
        BufferedImage lord = png(ASSETS.resolve("textures/models/armor/fire_lord_headpiece_layer_1.png"));
        BufferedImage prince = png(ASSETS.resolve("textures/models/armor/crown_prince_headpiece_layer_1.png"));
        for (BufferedImage img : new BufferedImage[]{lord, prince}) {
            assertEquals(0, opaque(img, 0, 16, 64, 16), "regalia must not paint body, arm or leg regions");
            assertTrue(opaque(img, HEAD_SIDES) >= 30, "regalia head band is missing");
            assertTrue(opaque(img, HAT_SIDES) >= 10, "regalia prongs (hat shell) are missing");
        }
        int differing = 0;
        for (int y = 0; y < 32; y++)
            for (int x = 0; x < 64; x++)
                if (lord.getRGB(x, y) != prince.getRGB(x, y)) differing++;
        assertTrue(differing >= 10, "five-prong and two-prong crowns must not share one texture");
        // canon: five prongs vs two -> the lord's crown paints more of the hat shell
        assertTrue(opaque(lord, HAT_SIDES) > opaque(prince, HAT_SIDES),
                "Fire Lord's five-pronged crown must cover more hat-shell pixels than the Crown Prince's two prongs");
    }

    @Test
    void eachSetHasItsOwnClearColourFamilyAcrossLayersAndIcons() throws IOException {
        // The four pieces of a set must share a colour family (mean hue of opaque pixels within a
        // tolerance), and two different sets' means must differ.
        Map<String, float[]> mean = new LinkedHashMap<>();
        for (String set : SETS) {
            float[] icons = new float[3];
            int n = 0;
            for (String p : PIECES) {
                BufferedImage icon = png(ASSETS.resolve("textures/item/" + set + "_" + p + ".png"));
                float[] c = meanRgb(icon);
                for (int i = 0; i < 3; i++) icons[i] += c[i];
                n++;
            }
            for (int i = 0; i < 3; i++) icons[i] /= n;
            mean.put(set, icons);
            for (String p : PIECES) {
                float[] c = meanRgb(png(ASSETS.resolve("textures/item/" + set + "_" + p + ".png")));
                assertTrue(dist(c, icons) < 70f, set + "_" + p + " icon strays from its set's colour family: "
                        + dist(c, icons));
            }
        }
        List<String> names = new ArrayList<>(mean.keySet());
        for (int a = 0; a < names.size(); a++)
            for (int b = a + 1; b < names.size(); b++)
                assertTrue(dist(mean.get(names.get(a)), mean.get(names.get(b))) > 12f,
                        names.get(a) + " and " + names.get(b) + " are not visually distinguishable");
    }

    private static float[] meanRgb(BufferedImage img) {
        float r = 0, g = 0, b = 0;
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                r += (argb >> 16) & 255;
                g += (argb >> 8) & 255;
                b += argb & 255;
                n++;
            }
        assertTrue(n > 0, "empty image");
        return new float[]{r / n, g / n, b / n};
    }

    private static float dist(float[] a, float[] b) {
        float s = 0;
        for (int i = 0; i < 3; i++) s += (a[i] - b[i]) * (a[i] - b[i]);
        return (float) Math.sqrt(s);
    }
}
