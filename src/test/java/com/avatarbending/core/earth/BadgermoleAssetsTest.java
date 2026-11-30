package com.avatarbending.core.earth;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The generated GeckoLib assets of the badgermole (build_scripts/earth/generate_badgermole_assets.py)
 * agree with each other and with BadgermoleEntity, and the texture carries the canon markings.
 */
class BadgermoleAssetsTest {
    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");
    private static final Path ENTITY_SRC = Paths.get("src", "main", "java", "com", "avatarbending", "entity",
            "earth", "BadgermoleEntity.java");

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonArray bones() throws IOException {
        JsonObject geo = read(ASSETS.resolve("geo/entity/badgermole.geo.json"));
        return geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
    }

    /** cube name is not stored, so cubes are found by bone + index; returns {u, v, w, h, d}. */
    private static int[] cube(String bone, int index) throws IOException {
        for (JsonElement b : bones()) {
            JsonObject o = b.getAsJsonObject();
            if (!o.get("name").getAsString().equals(bone)) continue;
            JsonObject c = o.getAsJsonArray("cubes").get(index).getAsJsonObject();
            JsonArray uv = c.getAsJsonArray("uv");
            JsonArray size = c.getAsJsonArray("size");
            return new int[] {uv.get(0).getAsInt(), uv.get(1).getAsInt(),
                    (int) Math.ceil(size.get(0).getAsDouble()), (int) Math.ceil(size.get(1).getAsDouble()),
                    (int) Math.ceil(size.get(2).getAsDouble())};
        }
        throw new AssertionError("no bone " + bone);
    }

    private static BufferedImage texture() throws IOException {
        return ImageIO.read(ASSETS.resolve("textures/entity/badgermole.png").toFile());
    }

    private static int red(BufferedImage img, int x, int y) {
        return (img.getRGB(x, y) >> 16) & 0xFF;
    }

    @Test
    void theEntitysAnimationsExistAndOnlyMoveBonesTheModelHas() throws IOException {
        Set<String> boneNames = new HashSet<>();
        for (JsonElement b : bones()) boneNames.add(b.getAsJsonObject().get("name").getAsString());
        assertTrue(boneNames.containsAll(Set.of("body", "head", "snout", "leg_front_left", "leg_front_right",
                "leg_back_left", "leg_back_right", "paw_front_left", "paw_front_right", "tail")), "the rig: " + boneNames);

        JsonObject anims = read(ASSETS.resolve("animations/entity/badgermole.animation.json")).getAsJsonObject("animations");
        Matcher m = Pattern.compile("\"(animation\\.badgermole\\.[a-z_]+)\"")
                .matcher(Files.readString(ENTITY_SRC, StandardCharsets.UTF_8));
        Set<String> played = new HashSet<>();
        while (m.find()) played.add(m.group(1));
        assertEquals(Set.of("animation.badgermole.idle", "animation.badgermole.walk", "animation.badgermole.calm",
                "animation.badgermole.stamp"), played, "BadgermoleEntity plays idle, walk, calm and stamp");
        for (String name : played) assertTrue(anims.has(name), "missing animation " + name);
        assertFalse(anims.getAsJsonObject("animation.badgermole.stamp").get("loop").getAsBoolean(), "the stamp plays once");
        for (Map.Entry<String, JsonElement> anim : anims.entrySet()) {
            for (String bone : anim.getValue().getAsJsonObject().getAsJsonObject("bones").keySet()) {
                assertTrue(boneNames.contains(bone), anim.getKey() + " animates missing bone " + bone);
            }
        }
    }

    @Test
    void everyCubeNetFitsTheTextureAndOnlyTheFurSkirtHasHoles() throws IOException {
        BufferedImage img = texture();
        JsonObject desc = read(ASSETS.resolve("geo/entity/badgermole.geo.json"))
                .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonObject("description");
        assertEquals(desc.get("texture_width").getAsInt(), img.getWidth());
        assertEquals(desc.get("texture_height").getAsInt(), img.getHeight());
        Map<String, Integer> holes = new HashMap<>();
        for (JsonElement b : bones()) {
            JsonObject bone = b.getAsJsonObject();
            if (!bone.has("cubes")) continue;
            JsonArray cubes = bone.getAsJsonArray("cubes");
            for (int i = 0; i < cubes.size(); i++) {
                int[] c = cube(bone.get("name").getAsString(), i);
                int u = c[0], v = c[1], w = c[2], h = c[3], d = c[4];
                assertTrue(u + 2 * (w + d) <= img.getWidth() && v + d + h <= img.getHeight(),
                        bone.get("name") + " cube " + i + " runs off the texture");
                // the four side faces
                int clear = 0;
                for (int x = u; x < u + 2 * (w + d); x++) {
                    for (int y = v + d; y < v + d + h; y++) if ((img.getRGB(x, y) >>> 24) == 0) clear++;
                }
                holes.merge(bone.get("name").getAsString() + "#" + i, clear, Integer::sum);
            }
        }
        holes.forEach((cube, clear) -> {
            if (cube.equals("body#4")) assertTrue(clear > 0, "the fur skirt has a ragged hem");
            else assertEquals(0, clear, cube + " has transparent pixels on its sides");
        });
    }

    @Test
    void theBackCarriesOneWhiteStripeBetweenTwoBlackOnes() throws IOException {
        BufferedImage img = texture();
        // body cube 1 is the shoulder hump; its top face starts at (u + d, v) and is w wide.
        int[] hump = cube("body", 1);
        int x0 = hump[0] + hump[4], y = hump[1] + hump[4] / 2, w = hump[2];
        int c = w / 2;
        assertTrue(red(img, x0 + c, y) > 190 && red(img, x0 + c - 1, y) > 190, "the white stripe on the spine");
        assertTrue(red(img, x0 + c - 3, y) < 80, "a black stripe on one side");
        assertTrue(red(img, x0 + c + 3, y) < 80, "and on the other");
        int fur = red(img, x0 + 1, y);
        assertTrue(fur > 70 && fur < 190, "brown fur beyond the stripes, was " + fur);
    }

    @Test
    void theClawsArePaleAndTheBellyIsDarkerThanTheBack() throws IOException {
        BufferedImage img = texture();
        int[] claw = cube("paw_front_left", 1);
        int clawTop = red(img, claw[0] + claw[4], claw[1] + 1);
        assertTrue(clawTop > 170, "huge pale digging claws, was " + clawTop);
        int[] chest = cube("body", 0);
        int u = chest[0], v = chest[1], w = chest[2], h = chest[3], d = chest[4];
        int back = red(img, u + d + 1, v + d / 2);           // top face, beside the stripes
        int belly = red(img, u + d + w + w / 2, v + d / 2);   // bottom face
        assertTrue(belly + 30 < back, "darker belly (" + belly + ") than back (" + back + ")");
    }

    @Test
    void nothingInTheDataSpawnsBadgermolesNaturally() throws IOException {
        Path data = Paths.get("src", "main", "resources", "data");
        try (Stream<Path> files = Files.walk(data)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String text = Files.readString(p, StandardCharsets.UTF_8);
                if (text.contains("avatarbending:badgermole")) {
                    assertFalse(text.contains("add_spawns") || text.contains("spawners"),
                            p + " would spawn badgermoles in the wild (P-7 / Plan 3D Task 8: never)");
                }
            }
        }
    }
}
