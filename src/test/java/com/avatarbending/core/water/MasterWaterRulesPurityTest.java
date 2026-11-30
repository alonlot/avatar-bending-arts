package com.avatarbending.core.water;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** The purity rule (same byte scan as {@code WaterPurityTest}) for the master-tier rules classes. */
class MasterWaterRulesPurityTest {
    private static final List<String> PURE = List.of("HealingRules", "PlantbendingRules", "BloodbendingRules");

    @Test
    void masterRulesNeverReferenceMinecraftOrForge() throws IOException {
        Path dir = Paths.get("build", "classes", "java", "main", "com", "avatarbending", "core", "water");
        Assumptions.assumeTrue(Files.isDirectory(dir), "nothing compiled yet");
        for (String name : PURE) {
            String bytes = new String(Files.readAllBytes(dir.resolve(name + ".class")), StandardCharsets.ISO_8859_1);
            assertFalse(bytes.contains("net/minecraft"), name + " references Minecraft");
        }
    }
}
