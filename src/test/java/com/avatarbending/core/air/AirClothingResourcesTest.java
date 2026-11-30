package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The garment resources must exist at the paths Forge's armor layer and the item model loader
 * build ("ns:textures/models/armor/<name>_layer_<1|2>.png"). A wrong path renders as the missing
 * texture only in a client, which no automated run opens, so this fails loudly instead.
 */
class AirClothingResourcesTest {
    private static final String ASSETS = "/assets/avatarbending/";

    /** Where the garments are registered; the piece list is read from it so none can be missed. */
    private static final Path AIR_ITEMS = Paths.get("src", "main", "java", "com", "avatarbending",
            "registry", "AirItems.java");
    private static final Pattern GARMENT = Pattern.compile("registerGarment\\(\\s*\"([a-z0-9_]+)\"");

    /**
     * Registry names of every garment piece, derived from AirItems' registerGarment calls (loading
     * AirItems itself needs a running Forge registry, which a JUnit run does not have).
     */
    private static List<String> pieces() throws IOException {
        Matcher m = GARMENT.matcher(Files.readString(AIR_ITEMS));
        List<String> names = new ArrayList<>();
        while (m.find()) names.add(m.group(1));
        return names;
    }

    @Test
    void piecesMatchTheGarmentEnum() throws IOException {
        int expected = 0;
        for (AirClothing.Garment g : AirClothing.Garment.values()) expected += g.pieces();
        List<String> pieces = pieces();
        assertEquals(expected, pieces.size(),
                "every piece AirClothing.Garment counts is registered with registerGarment: " + pieces);
    }

    private static byte[] resource(String path) throws IOException {
        try (InputStream in = AirClothingResourcesTest.class.getResourceAsStream(ASSETS + path)) {
            assertNotNull(in, "missing resource " + path);
            return in.readAllBytes();
        }
    }

    private static BufferedImage image(String path) throws IOException {
        BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(resource(path)));
        assertNotNull(img, "not a PNG: " + path);
        return img;
    }

    @Test
    void everyGarmentHasBothArmorLayersOnTheVanillaUvSize() throws IOException {
        for (AirClothing.Garment g : AirClothing.Garment.values()) {
            for (int layer = 1; layer <= 2; layer++) {
                BufferedImage img = image("textures/models/armor/" + g.textureName() + "_layer_" + layer + ".png");
                assertEquals(64, img.getWidth(), g + " layer " + layer);
                assertEquals(32, img.getHeight(), g + " layer " + layer);
            }
        }
    }

    @Test
    void everyPieceHasAnIconAModelAndALangName() throws IOException {
        String lang = new String(resource("lang/en_us.json"), StandardCharsets.UTF_8);
        for (String piece : pieces()) {
            BufferedImage icon = image("textures/item/" + piece + ".png");
            assertEquals(16, icon.getWidth(), piece);
            assertEquals(16, icon.getHeight(), piece);
            String model = new String(resource("models/item/" + piece + ".json"), StandardCharsets.UTF_8);
            assertTrue(model.contains("avatarbending:item/" + piece), "model points at its own icon: " + piece);
            assertTrue(lang.contains("\"item.avatarbending." + piece + "\""), "lang name for " + piece);
        }
    }

    @Test
    void monkAndNunLayersActuallyDiffer() throws IOException {
        BufferedImage monk = image("textures/models/armor/monk_robes_layer_1.png");
        BufferedImage nun = image("textures/models/armor/nun_robes_layer_1.png");
        boolean differs = false;
        for (int x = 0; x < 64 && !differs; x++) {
            for (int y = 0; y < 32; y++) {
                if (monk.getRGB(x, y) != nun.getRGB(x, y)) { differs = true; break; }
            }
        }
        assertTrue(differs, "line 373: a second model, not a copy");
    }
}
