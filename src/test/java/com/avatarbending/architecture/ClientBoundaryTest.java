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

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Enforces Plan 1B's Amendment 1 (master spec 5.2; review finding R-7): nothing under
 * {@code com.avatarbending.ability}, {@code com.avatarbending.core} or
 * {@code com.avatarbending.primitive} may reference a client-only type. Those packages run on a
 * dedicated server; a reference from any of them to {@code com.avatarbending.client.*} or
 * {@code net.minecraft.client.*} is a guaranteed {@code NoClassDefFoundError} /
 * {@code ClassNotFoundError} the first time a player casts on a dedicated server. A draft of
 * {@code FireFists} has already violated this once (see that class's javadoc for the incident);
 * until this test, the boundary was upheld only by grep and vigilance.
 *
 * <p>Reads the raw bytes of every compiled {@code .class} file under those three packages and
 * scans for the forbidden strings directly, byte-for-byte - no bytecode-parsing library needed,
 * and it does not matter whether the reference is a field type, a method signature, an inner
 * class, a method handle, or anything else that lands as a UTF-8 constant-pool entry: if the
 * class file's bytes contain the string, something in that class reaches for a client-only type.
 *
 * <p>Skips (does not fail) when {@code build/classes/java/main/com/avatarbending} does not exist,
 * e.g. on a clean checkout before {@code compileJava} has ever run - this check has nothing to
 * inspect yet, and reporting a failure in that state would be a false one, unrelated to the
 * boundary it exists to guard. Run at least {@code compileJava} (which {@code ./gradlew build}
 * and {@code ./gradlew test} both already do) before this test can do its job.
 */
class ClientBoundaryTest {

    private static final byte[] FORBIDDEN_CLIENT_PACKAGE =
            "com/avatarbending/client".getBytes(StandardCharsets.UTF_8);
    private static final byte[] FORBIDDEN_MC_CLIENT_PACKAGE =
            "net/minecraft/client".getBytes(StandardCharsets.UTF_8);

    private static final List<String> SCANNED_PACKAGES = List.of("ability", "core", "primitive", "vfx", "entity", "registry");

    @Test
    void serverPackagesNeverReferenceClientOnlyTypes() throws IOException {
        Path avatarBendingClasses =
                Paths.get("build", "classes", "java", "main", "com", "avatarbending");

        Assumptions.assumeTrue(Files.isDirectory(avatarBendingClasses),
                "Skipping boundary check: " + avatarBendingClasses.toAbsolutePath()
                        + " does not exist. Run compileJava (or ./gradlew build/test) first so "
                        + "there is something compiled to inspect.");

        List<String> violations = new ArrayList<>();

        for (String pkg : SCANNED_PACKAGES) {
            Path dir = avatarBendingClasses.resolve(pkg);
            if (!Files.isDirectory(dir)) continue; // nothing compiled under this package (yet)

            try (Stream<Path> paths = Files.walk(dir)) {
                for (Path classFile : paths.filter(p -> p.toString().endsWith(".class")).toList()) {
                    byte[] bytes = Files.readAllBytes(classFile);
                    if (containsBytes(bytes, FORBIDDEN_CLIENT_PACKAGE)) {
                        violations.add(classFile + " references com/avatarbending/client");
                    }
                    if (containsBytes(bytes, FORBIDDEN_MC_CLIENT_PACKAGE)) {
                        violations.add(classFile + " references net/minecraft/client");
                    }
                }
            }
        }

        if (!violations.isEmpty()) {
            fail("Amendment 1 violation - server-run code must never reach a client-only type "
                    + "(see the VfxSpec seam: VfxSpec/VfxEmitter/ServerVfxEmitter let an ability "
                    + "describe an effect without touching a renderer):\n"
                    + String.join("\n", violations));
        }
    }

    /** Naive byte-sequence search - the class files here are small and this test runs once. */
    private static boolean containsBytes(byte[] haystack, byte[] needle) {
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
