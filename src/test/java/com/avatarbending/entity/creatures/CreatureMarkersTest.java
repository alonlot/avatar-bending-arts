package com.avatarbending.entity.creatures;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** The marker position transform, the marker files the build script writes, and their species ids. */
class CreatureMarkersTest {
    private static final Path DIR = Path.of("src/main/resources/data/avatarbending/creature_markers");

    @Test
    void rotationsTurnTheTemplateLocalOffsetLikeTheTemplateBlocks() {
        assertArrayEquals(new int[]{3, 5, 7}, CreatureMarkers.transform(3, 5, 7, Rotation.NONE, Mirror.NONE));
        assertArrayEquals(new int[]{-7, 5, 3}, CreatureMarkers.transform(3, 5, 7, Rotation.CLOCKWISE_90, Mirror.NONE));
        assertArrayEquals(new int[]{-3, 5, -7}, CreatureMarkers.transform(3, 5, 7, Rotation.CLOCKWISE_180, Mirror.NONE));
        assertArrayEquals(new int[]{7, 5, -3}, CreatureMarkers.transform(3, 5, 7, Rotation.COUNTERCLOCKWISE_90, Mirror.NONE));
    }

    @Test
    void mirrorsFlipOneAxisBeforeTheRotation() {
        assertArrayEquals(new int[]{3, 5, -7}, CreatureMarkers.transform(3, 5, 7, Rotation.NONE, Mirror.LEFT_RIGHT));
        assertArrayEquals(new int[]{-3, 5, 7}, CreatureMarkers.transform(3, 5, 7, Rotation.NONE, Mirror.FRONT_BACK));
        // LEFT_RIGHT then CLOCKWISE_90: (3,-7) -> (7, 3)
        assertArrayEquals(new int[]{7, 5, 3}, CreatureMarkers.transform(3, 5, 7, Rotation.CLOCKWISE_90, Mirror.LEFT_RIGHT));
    }

    @Test
    void fourQuarterTurnsAreTheIdentity() {
        int[] p = {4, 9, -11};
        for (Mirror m : Mirror.values()) {
            int[] q = CreatureMarkers.transform(p[0], p[1], p[2], Rotation.NONE, m);
            for (int i = 0; i < 4; i++) q = CreatureMarkers.transform(q[0], q[1], q[2], Rotation.CLOCKWISE_90, Mirror.NONE);
            assertArrayEquals(CreatureMarkers.transform(p[0], p[1], p[2], Rotation.NONE, m), q);
        }
    }

    @Test
    void parseKeepsTheMarkerObjectForTheSpawnOptions() {
        JsonObject o = JsonParser.parseString("""
                {"template": "avatarbending:water/x", "markers": [
                  {"id": "avatarbending:koi", "x": 1, "y": 2, "z": 3, "count": 3, "circle": true, "circle_radius": 3}]}""")
                .getAsJsonObject();
        CreatureMarkers.Template t = CreatureMarkers.parse(o);
        assertEquals("avatarbending:water/x", t.template());
        CreatureMarkers.Marker m = t.markers().get(0);
        assertEquals(3, m.z());
        assertTrue(m.json().get("circle").getAsBoolean());
        assertEquals(3, m.json().get("circle_radius").getAsInt());
    }

    private static List<Path> files() throws Exception {
        try (Stream<Path> s = Files.list(DIR)) { return s.filter(p -> p.toString().endsWith(".json")).sorted().toList(); }
    }

    /** Entity ids registered in CreatureEntities plus the earth-gear lane's badgermole. */
    private static Set<String> knownIds() throws Exception {
        Set<String> ids = new HashSet<>(Set.of("avatarbending:badgermole"));
        String src = Files.readString(Path.of("src/main/java/com/avatarbending/registry/CreatureEntities.java"));
        Matcher m = Pattern.compile("ENTITIES\\.register\\(\"([a-z_]+)\"").matcher(src);
        while (m.find()) ids.add("avatarbending:" + m.group(1));
        return ids;
    }

    @Test
    void everyMarkerFileHasATemplateAndKnownSpecies() throws Exception {
        Set<String> known = knownIds();
        assertTrue(known.contains("avatarbending:koi") && known.contains("avatarbending:flying_bison"), known.toString());
        assertFalse(files().isEmpty());
        for (Path f : files()) {
            CreatureMarkers.Template t = CreatureMarkers.parse(JsonParser.parseString(Files.readString(f)).getAsJsonObject());
            assertTrue(t.template().startsWith("avatarbending:"), f.toString());
            assertFalse(t.markers().isEmpty(), f.toString());
            for (CreatureMarkers.Marker m : t.markers()) {
                assertTrue(known.contains(m.id()), f + ": unknown species " + m.id());
                assertTrue(m.json().get("count").getAsInt() >= 1, f.toString());
            }
        }
    }

    private static JsonObject file(String name) throws Exception {
        return JsonParser.parseString(Files.readString(DIR.resolve(name))).getAsJsonObject();
    }

    @Test
    void waterKoiAnchorsCircleAndEelHoundsAreSingles() throws Exception {
        CreatureMarkers.Template t = CreatureMarkers.parse(file("water_agna_qela.json"));
        long koi = t.markers().stream().filter(m -> m.id().equals("avatarbending:koi")).count();
        long eel = t.markers().stream().filter(m -> m.id().equals("avatarbending:eel_hound")).count();
        assertEquals(1, koi);
        assertEquals(5, eel);
        JsonObject k = t.markers().stream().filter(m -> m.id().equals("avatarbending:koi")).findFirst().orElseThrow().json();
        assertTrue(k.get("circle").getAsBoolean());
        assertEquals(3, k.get("circle_radius").getAsInt());
        assertEquals(3, k.get("count").getAsInt());
    }

    @Test
    void airCalvesAreBabyBisonAndNothingIsTamedOrSaddled() throws Exception {
        CreatureMarkers.Template t = CreatureMarkers.parse(file("air_summit_temple.json"));
        long calves = t.markers().stream()
                .filter(m -> m.id().equals("avatarbending:flying_bison") && m.json().has("babies")).count();
        long adults = t.markers().stream()
                .filter(m -> m.id().equals("avatarbending:flying_bison") && !m.json().has("babies")).count();
        assertEquals(3, calves);
        assertEquals(1, adults);
        for (Path f : files()) {
            assertFalse(Files.readString(f).contains("saddled"), f + " must not saddle");
            assertFalse(Files.readString(f).contains("tame"), f + " must not tame");
        }
    }
}
