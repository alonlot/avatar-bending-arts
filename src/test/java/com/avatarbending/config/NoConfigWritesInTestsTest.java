package com.avatarbending.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guard: no GameTest or JUnit test writes a water config value with {@code ForgeConfigSpec.ConfigValue.set}.
 * {@code set} saves the server toml, and Forge's asynchronous file watcher then reloads it while other
 * tests run, so a value one test set (bloodbending disabled) leaked into others and failed them at
 * random. Tests use the in-memory override ({@link WaterConfig#overrideBloodbendingEnabled}) instead.
 */
class NoConfigWritesInTestsTest {
    private static final Pattern CONFIG_SET = Pattern.compile("WaterConfig\\s*\\.\\s*[A-Z_]+\\s*\\.\\s*set\\s*\\(");

    @Test
    void noTestWritesTheWaterConfigFile() throws IOException {
        List<String> offenders = new ArrayList<>();
        for (Path root : List.of(Path.of("src/main/java/com/avatarbending/gametest"), Path.of("src/test/java"))) {
            assertTrue(Files.isDirectory(root), "setup: " + root + " must exist (run from the project root)");
            try (Stream<Path> files = Files.walk(root)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    if (f.getFileName().toString().equals("NoConfigWritesInTestsTest.java")) continue;
                    String src = Files.readString(f, StandardCharsets.UTF_8);
                    if (CONFIG_SET.matcher(src).find()) offenders.add(f.toString());
                }
            }
        }
        assertEquals(List.of(), offenders,
                "tests must not call WaterConfig.<VALUE>.set(...); use WaterConfig.overrideBloodbendingEnabled");
    }

    @Test
    void thePatternCatchesTheOldCall() {
        assertTrue(CONFIG_SET.matcher("WaterConfig.BLOODBENDING_ENABLED.set(false);").find());
    }
}
