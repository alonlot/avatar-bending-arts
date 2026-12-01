package com.avatarbending.ability.earth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Every earth ability and every earth message key used in code has an English string. */
class EarthLangTest {
    private static final Path LANG = Paths.get("src/main/resources/assets/avatarbending/lang/en_us.json");
    private static final List<Path> SOURCES = List.of(
            Paths.get("src/main/java/com/avatarbending/ability/earth"),
            Paths.get("src/main/java/com/avatarbending/world/earth"),
            Paths.get("src/main/java/com/avatarbending/entity/earth"));

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyAbilityHasANameAndADescription() throws IOException {
        JsonObject lang = lang();
        for (var row : EarthRosterTest.ROSTER) {
            String key = "ability." + row.id().replace(':', '.');
            assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "missing lang key " + key);
            assertTrue(lang.has(key + ".desc") && !lang.get(key + ".desc").getAsString().isBlank(),
                    "missing lang key " + key + ".desc");
        }
    }

    @Test
    void everyEarthMessageInCodeHasAString() throws IOException {
        JsonObject lang = lang();
        Pattern key = Pattern.compile("\"((?:message|death\\.attack)\\.avatarbending\\.[a-z0-9_.]+)\"");
        List<String> missing = new ArrayList<>();
        int found = 0;
        for (Path dir : SOURCES) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    Matcher m = key.matcher(Files.readString(f, StandardCharsets.UTF_8));
                    while (m.find()) {
                        found++;
                        if (!lang.has(m.group(1))) missing.add(m.group(1) + " (" + f.getFileName() + ")");
                    }
                }
            }
        }
        assertTrue(found >= 10, "the scan found only " + found + " keys; the regex is broken");
        assertTrue(missing.isEmpty(), "missing lang keys: " + missing);
    }
}
