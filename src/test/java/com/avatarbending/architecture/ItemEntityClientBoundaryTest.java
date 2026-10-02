package com.avatarbending.architecture;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Plan 1E Task 10 companion to {@link ClientBoundaryTest}. Items and entities may import Minecraft
 * but run on a dedicated server too, so neither the {@code item} nor the {@code entity} package
 * (nor the Fire registries that build them) may reference a client-only type. The stiletto's
 * renderer is registered from {@code client/ClientSetup}, never from these classes. Same byte
 * scan as {@link ClientBoundaryTest}; skipped when nothing is compiled yet.
 */
class ItemEntityClientBoundaryTest {
    private static final Path CLASSES = Paths.get("build", "classes", "java", "main", "com", "avatarbending");
    /** Every client-only package prefix an item/entity/registry class must never mention. */
    private static final List<String> CLIENT_NEEDLES = List.of(
            "com/avatarbending/client",
            "net/minecraft/client",
            "net/minecraftforge/client");

    @Test
    void itemAndEntityPackagesAndFireRegistriesNeverReferenceClientOnlyTypes() throws IOException {
        Assumptions.assumeTrue(Files.isDirectory(CLASSES), "nothing compiled yet");
        List<Path> scanned = new ArrayList<>();
        for (String pkg : List.of("item", "entity")) {
            Path dir = CLASSES.resolve(pkg);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> s = Files.walk(dir)) {
                s.filter(p -> p.toString().endsWith(".class")).forEach(scanned::add);
            }
        }
        for (String name : List.of("FireItems", "FireEntities", "FireBlocks", "FireArmorMaterials")) {
            Path p = CLASSES.resolve("registry").resolve(name + ".class");
            if (Files.isRegularFile(p)) scanned.add(p);
        }
        assertTrue(scanned.stream().anyMatch(p -> p.getFileName().toString().equals("StilettoEntity.class")),
                "the scan must actually include the stiletto entity (nothing compiled under entity/?)");
        assertTrue(scanned.stream().anyMatch(p -> p.getFileName().toString().equals("FireArmorMaterials.class")),
                "the scan must actually include FireArmorMaterials (registry class list drifted?)");

        List<String> violations = new ArrayList<>();
        for (Path classFile : scanned) {
            byte[] bytes = Files.readAllBytes(classFile);
            for (String needle : CLIENT_NEEDLES) {
                if (contains(bytes, needle.getBytes(StandardCharsets.UTF_8))) {
                    violations.add(classFile + " references " + needle);
                }
            }
        }
        if (!violations.isEmpty()) {
            fail("Item/entity code must stay server-safe; client-only references:\n" + String.join("\n", violations));
        }
    }

    /** The scan itself must be able to flag each client prefix, or an empty violation list means nothing. */
    @Test
    void theScanFlagsEveryClientPackagePrefix() {
        for (String needle : List.of("com/avatarbending/client/Foo", "net/minecraft/client/Minecraft",
                "net/minecraftforge/client/event/RenderLevelStageEvent")) {
            byte[] fake = ("Lead" + needle + ";tail").getBytes(StandardCharsets.UTF_8);
            assertTrue(CLIENT_NEEDLES.stream().anyMatch(n -> contains(fake, n.getBytes(StandardCharsets.UTF_8))),
                    "the needle list must flag a class that mentions " + needle);
        }
        byte[] clean = "net/minecraft/world/item/Item".getBytes(StandardCharsets.UTF_8);
        assertTrue(CLIENT_NEEDLES.stream().noneMatch(n -> contains(clean, n.getBytes(StandardCharsets.UTF_8))),
                "a server-safe reference must not be flagged");
    }

    private static boolean contains(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return true;
        }
        return false;
    }
}
