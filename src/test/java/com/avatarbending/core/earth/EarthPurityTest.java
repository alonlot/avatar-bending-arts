package com.avatarbending.core.earth;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hard rule 4: core/earth is pure logic with no Minecraft or Forge references. */
class EarthPurityTest {
    @Test
    void coreEarthNeverReferencesMinecraftOrForge() throws IOException {
        Path dir = Paths.get("src", "main", "java", "com", "avatarbending", "core", "earth");
        Assumptions.assumeTrue(Files.isDirectory(dir), "core/earth not created yet");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f);
                if (src.contains("net.minecraft") || src.contains("net.minecraftforge")) {
                    violations.add(f.toString());
                }
            }
        }
        assertTrue(violations.isEmpty(), "core/earth must stay Minecraft-free: " + violations);
    }
}
