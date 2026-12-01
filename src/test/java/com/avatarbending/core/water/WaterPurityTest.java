package com.avatarbending.core.water;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Plan A purity rule: the pure water classes must never reference net/minecraft or
 * net/minecraftforge, so they stay JUnit-testable. core/water also holds Minecraft-aware classes
 * (WaterProfiles, WaterSourceScanner, WaterChiSampler, LunarEvents, WaterPassiveHandler), so this
 * checks an explicit list, including nested types (Outer$Inner.class). Same byte-scan technique as
 * ClientBoundaryTest; skips when nothing is compiled yet.
 */
class WaterPurityTest {
    private static final List<String> PURE = List.of(
            "WaterPhase", "LunarCalendar", "LunarEclipseSchedule", "LunarWatch", "WaterIds",
            "WaterSourceRules", "WaterChiConditions", "WaterPassives", "WaterProgression",
            "HeldWaterTracker", "PhaseChangeRules", "MeltTimer", "WaterEditRules", "WaterProfile", "MeltQueue",
            "WaterProjectileRules", "WaterStreamRules", "WaterBulletRules", "HeldMassOrbit", "ShieldMath",
            "WaterWhipRules",
            // Plan 2B (drift D-16)
            "SkiffRules", "BetrothalRules", "IceDodgingScoring",
            // Plan 2D Tasks 10-12 (lane-water-s2)
            "ConeMath", "CondensationRules", "WaterCloakRules", "IceSpearRules",
            "IcePrisonRules", "IceSledRules");

    private static final List<byte[]> FORBIDDEN = List.of(
            "net/minecraft".getBytes(StandardCharsets.UTF_8),
            "net/minecraftforge".getBytes(StandardCharsets.UTF_8));

    @Test
    void pureWaterClassesNeverReferenceMinecraftOrForge() throws IOException {
        Path dir = Paths.get("build", "classes", "java", "main", "com", "avatarbending", "core", "water");
        Assumptions.assumeTrue(Files.isDirectory(dir), "nothing compiled yet at " + dir.toAbsolutePath());

        Set<String> seen = new HashSet<>();
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                String name = file.getFileName().toString();
                String outer = name.substring(0, name.length() - ".class".length()).split("\\$")[0];
                if (!PURE.contains(outer)) continue;
                seen.add(outer);
                byte[] bytes = Files.readAllBytes(file);
                for (byte[] needle : FORBIDDEN) {
                    if (indexOf(bytes, needle) >= 0) {
                        violations.add(name + " references " + new String(needle, StandardCharsets.UTF_8));
                    }
                }
            }
        }
        List<String> missing = new ArrayList<>(PURE);
        missing.removeAll(seen);
        if (!missing.isEmpty()) fail("pure water classes not found in " + dir + ": " + missing);
        if (!violations.isEmpty()) fail("pure water classes must not touch Minecraft/Forge:\n"
                + String.join("\n", violations));
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
