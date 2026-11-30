package com.avatarbending.registry;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins each element scroll's filed tier (ElementScrolls) to the element lane's roster. ElementScrolls
 * needs Forge registries, so its source text is parsed instead of loading the class. Families that
 * exist only in a design spec (not yet in code) are not asserted here.
 */
class ElementScrollTiersTest {
    private static final Path SRC = Path.of("src/main/java/com/avatarbending");
    private static final String BLOODBENDING = "bloodbending";

    private record Filed(String element, String tier) {}

    private static String read(String rel) throws IOException {
        return Files.readString(SRC.resolve(rel));
    }

    private static Map<String, Filed> scrolls() throws IOException {
        Matcher m = Pattern.compile("registerScroll\\(\"scroll_([a-z_]+)\",\\s*Element\\.([A-Z]+),\\s*MasteryTier\\.([A-Z]+)\\)")
                .matcher(read("registry/ElementScrolls.java"));
        Map<String, Filed> out = new LinkedHashMap<>();
        while (m.find()) assertNull(out.put(m.group(1), new Filed(m.group(2), m.group(3))), "duplicate scroll " + m.group(1));
        assertFalse(out.isEmpty(), "no scrolls parsed");
        return out;
    }

    /** air: AirTuning e("id", "family", PRIMARY, TIER, ...). */
    private static Map<String, String> airRoster() throws IOException {
        Matcher m = Pattern.compile("e\\(\"[a-z_]+\",\\s*\"([a-z_]+)\",\\s*PRIMARY,\\s*([A-Z]+),")
                .matcher(read("ability/air/AirTuning.java"));
        Map<String, String> out = new LinkedHashMap<>();
        while (m.find()) out.put(m.group(1), m.group(2));
        assertTrue(out.size() >= 16, "air roster parse found " + out.size());
        return out;
    }

    /** earth: each ability constructor super("id", "family", AbilityVariant.PRIMARY, MasteryTier.X, ...). */
    private static Map<String, String> earthRoster() throws IOException {
        Pattern p = Pattern.compile("super\\(\"[a-z_]+\",\\s*\"([a-z_]+)\",\\s*AbilityVariant\\.PRIMARY,\\s*MasteryTier\\.([A-Z]+)");
        Map<String, String> out = new LinkedHashMap<>();
        try (var files = Files.list(SRC.resolve("ability/earth"))) {
            for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".java"))::iterator) {
                Matcher m = p.matcher(Files.readString(f));
                while (m.find()) out.put(m.group(1), m.group(2));
            }
        }
        assertTrue(out.size() >= 3, "earth roster parse found " + out.size());
        return out;
    }

    /** water: WaterAbilityIds new Family(n, "root", MasteryTier.X, ...). */
    private static Map<String, String> waterRoster() throws IOException {
        Matcher m = Pattern.compile("new Family\\(\\d+,\\s*\"([a-z_]+)\",\\s*MasteryTier\\.([A-Z]+),")
                .matcher(read("core/water/WaterAbilityIds.java"));
        Map<String, String> out = new LinkedHashMap<>();
        while (m.find()) out.put(m.group(1), m.group(2));
        assertEquals(16, out.size(), "water roster parse");
        return out;
    }

    private static void check(String element, Map<String, String> roster) throws IOException {
        Map<String, Filed> scrolls = scrolls();
        for (Map.Entry<String, String> r : roster.entrySet()) {
            if (BLOODBENDING.equals(r.getKey())) {
                assertFalse(scrolls.containsKey(BLOODBENDING), "bloodbending is taught only by Hama's scroll");
                continue;
            }
            Filed f = scrolls.get(r.getKey());
            assertNotNull(f, element + " family root " + r.getKey() + " has no scroll");
            assertEquals(element, f.element(), r.getKey() + " element");
            assertEquals(r.getValue(), f.tier(), r.getKey() + " filed tier vs roster");
        }
        for (Map.Entry<String, Filed> s : scrolls.entrySet()) {
            String roster_tier = roster.get(s.getKey());
            if (roster_tier != null) {
                assertEquals(element, s.getValue().element(), s.getKey() + " element");
                assertEquals(roster_tier, s.getValue().tier(), s.getKey() + " filed tier vs roster");
            }
        }
    }

    @Test void airScrollTiersMatchRoster() throws IOException { check("AIR", airRoster()); }
    @Test void earthScrollTiersMatchRoster() throws IOException { check("EARTH", earthRoster()); }
    @Test void waterScrollTiersMatchRoster() throws IOException { check("WATER", waterRoster()); }

    @Test void noBloodbendingScroll() throws IOException {
        assertFalse(scrolls().containsKey(BLOODBENDING));
    }
}
