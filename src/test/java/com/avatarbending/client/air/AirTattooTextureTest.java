package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The arrow tattoo overlays (Air spec lines 219-224, R-TATTOO, R-HEAD) sit on the right faces of
 * the 64x64 player skin layout. A wrong UV only shows in a client, which no automated run opens.
 */
class AirTattooTextureTest {
    private static final String WIDE = "/assets/avatarbending/textures/entity/air/arrow_tattoo_wide.png";
    private static final String SLIM = "/assets/avatarbending/textures/entity/air/arrow_tattoo_slim.png";

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = AirTattooTextureTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing resource " + path);
            BufferedImage img = ImageIO.read(in);
            assertNotNull(img, "not a PNG: " + path);
            assertEquals(64, img.getWidth(), path);
            assertEquals(64, img.getHeight(), path);
            return img;
        }
    }

    private static boolean inked(BufferedImage img, int x, int y) {
        return (img.getRGB(x, y) >>> 24) != 0;
    }

    @Test
    void theLayerPointsAtTheGeneratedTextures() {
        assertEquals(AvatarBending.MODID, AirAppearanceLayer.TATTOO_WIDE.getNamespace());
        assertEquals("/assets/avatarbending/" + AirAppearanceLayer.TATTOO_WIDE.getPath(), WIDE);
        assertEquals("/assets/avatarbending/" + AirAppearanceLayer.TATTOO_SLIM.getPath(), SLIM);
    }

    @Test
    void everyInkedPixelIsOpaqueLightBlueNeverASkinColour() throws IOException {
        for (String path : new String[] {WIDE, SLIM}) {
            BufferedImage img = image(path);
            int inked = 0;
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) {
                    int argb = img.getRGB(x, y);
                    int a = argb >>> 24;
                    if (a == 0) continue;
                    inked++;
                    int r = (argb >> 16) & 0xff, g = (argb >> 8) & 0xff, b = argb & 0xff;
                    assertEquals(255, a, path + " cutout render: fully opaque at " + x + "," + y);
                    assertTrue(b > g && g > r && b >= 200, path + " light blue at " + x + "," + y);
                }
            }
            assertTrue(inked > 100, path + " has arrows at all");
        }
    }

    @Test
    void outerLayerRegionsStayEmpty() throws IOException {
        // hat, jacket, sleeves, pants: the layer hides those parts, ink there would be lost
        int[][] outer = {{32, 0, 64, 16}, {16, 32, 40, 48}, {40, 32, 56, 48}, {48, 48, 64, 64},
                {0, 32, 16, 48}, {0, 48, 16, 64}};
        for (String path : new String[] {WIDE, SLIM}) {
            BufferedImage img = image(path);
            for (int[] r : outer) {
                for (int x = r[0]; x < r[2]; x++) {
                    for (int y = r[1]; y < r[3]; y++) {
                        assertFalse(inked(img, x, y), path + " outer-layer pixel inked at " + x + "," + y);
                    }
                }
            }
        }
    }

    @Test
    void thePrimaryArrowRunsUpTheSpineOverTheCrownToAPointBetweenTheBrows() throws IOException {
        for (String path : new String[] {WIDE, SLIM}) {
            BufferedImage img = image(path);
            for (int y = 20; y < 32; y++) {
                assertTrue(inked(img, 35, y) && inked(img, 36, y), path + " spine (body back) row " + y);
            }
            for (int y = 8; y < 16; y++) {
                assertTrue(inked(img, 27, y) && inked(img, 28, y), path + " back of the head row " + y);
            }
            for (int y = 0; y < 8; y++) {
                assertTrue(inked(img, 11, y) && inked(img, 12, y), path + " over the crown row " + y);
            }
            // Head front (8,8): arrowhead from the hairline, tip on face row 3, eyes (row 4+) bare.
            int wideRowInk = 0;
            for (int x = 8; x < 16; x++) if (inked(img, x, 8)) wideRowInk++;
            assertEquals(6, wideRowInk, path + " arrowhead base at the hairline");
            assertTrue(inked(img, 11, 11) && inked(img, 12, 11), path + " tip between the eyebrows");
            assertFalse(inked(img, 10, 11) || inked(img, 13, 11), path + " the tip is narrow");
            for (int x = 8; x < 16; x++) {
                for (int y = 12; y < 16; y++) {
                    assertFalse(inked(img, x, y), path + " eyes, nose and mouth stay bare at " + x + "," + y);
                }
            }
        }
    }

    @Test
    void armArrowsEndOnTheBacksOfTheHands() throws IOException {
        checkArm(image(WIDE), 40, 16, 4, true);
        checkArm(image(WIDE), 32, 48, 4, false);
        checkArm(image(SLIM), 40, 16, 3, true);
        checkArm(image(SLIM), 32, 48, 3, false);
    }

    @Test
    void legArrowsEndOnTheFeet() throws IOException {
        for (String path : new String[] {WIDE, SLIM}) {
            checkLimb(image(path), 0, 16, 4, true, path + " right leg");
            checkLimb(image(path), 16, 48, 4, false, path + " left leg");
        }
    }

    private static void checkArm(BufferedImage img, int u, int v, int w, boolean right) {
        checkLimb(img, u, v, w, right, (right ? "right" : "left") + " arm w" + w);
        // Over the shoulder: the top face (u+4, v) carries the shaft from the neck side outwards.
        for (int x = u + 4; x < u + 4 + w; x++) {
            assertTrue(inked(img, x, v + 1), "shoulder " + u + "," + v + " col " + x);
        }
    }

    /** Outer side face, d = 4: shaft on its middle columns, arrowhead at the bottom, tip on the last row. */
    private static void checkLimb(BufferedImage img, int u, int v, int w, boolean right, String what) {
        int outerX = right ? u : u + 4 + w;
        int top = v + 4;
        for (int y = top; y < top + 8; y++) {
            assertTrue(inked(img, outerX + 1, y) && inked(img, outerX + 2, y), what + " shaft row " + y);
            assertFalse(inked(img, outerX, y) || inked(img, outerX + 3, y), what + " shaft is 2 wide row " + y);
        }
        for (int x = outerX; x < outerX + 4; x++) {
            assertTrue(inked(img, x, top + 8), what + " arrowhead base spans the outer face");
        }
        assertTrue(inked(img, outerX + 1, top + 11) && inked(img, outerX + 2, top + 11), what + " tip");
        assertFalse(inked(img, outerX, top + 11) || inked(img, outerX + 3, top + 11), what + " tip is narrow");
        // the base wraps onto the front face (the arrowhead reads as a triangle from three-quarters)
        int frontEdgeX = right ? u + 4 : u + 4 + w - 1;
        assertTrue(inked(img, frontEdgeX, top + 8), what + " arrowhead wraps onto the front");
        assertFalse(inked(img, frontEdgeX, top + 10), what + " but narrows before the tip");
    }
}
