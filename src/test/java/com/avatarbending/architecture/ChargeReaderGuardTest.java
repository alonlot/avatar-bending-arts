package com.avatarbending.architecture;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Guard for the cross-plan charge hazard (Plan 1D final review). {@code Ability.usesCharge()}
 * defaults to FALSE and {@code CastRules.effectiveCharge} then hands every cast a charge of 0, so an
 * ability that READS {@code AbilityContext.charge()} but forgot to override {@code usesCharge()} to
 * true silently runs uncharged forever (water's {@code held(ctx)}, a threshold test, would never
 * be true) - and nothing fails, because the code compiles and the unit tests of the pure maths pass.
 *
 * <p>{@code ChargeUsageTest} pins the abilities that DECLARE the override, but only the ones that
 * were registered when it was written. This test closes the other half: it scans the compiled
 * classes for every class that CALLS {@code AbilityContext.charge()} (a real method reference to
 * {@code com/avatarbending/ability/AbilityContext.charge()}, found by parsing each class file's
 * constant pool - a string match would also hit unrelated {@code charge()} accessors such as
 * {@code CUseAbilityPacket.charge()}) and pins that exact set. A NEW caller, from any plan, fails the
 * build here until its author has made a deliberate decision.
 */
class ChargeReaderGuardTest {

    private static final List<String> SCANNED_PACKAGES = List.of("ability", "entity", "server", "core", "network");

    private static final String OWNER = "com/avatarbending/ability/AbilityContext";
    private static final String METHOD = "charge";

    /**
     * Every class (outer class name, nested classes folded in) that calls {@code AbilityContext.charge()}.
     * All but {@code MovementCast} are charged abilities (each also overrides {@code usesCharge()} to
     * true and is in {@code ChargeUsageTest}); {@code MovementCast} refunds the chi of a charge-billed
     * movement cast. No other infrastructure reads it: {@code AbilityCaster} builds the context from
     * the already-effective charge and never reads it back.
     */
    private static final Set<String> EXPECTED_READERS = Set.of(
            "com/avatarbending/ability/earth/EarthFists",
            "com/avatarbending/ability/earth/Mire",
            "com/avatarbending/ability/earth/SandSpout",
            "com/avatarbending/ability/earth/EarthGauntlet",
            "com/avatarbending/ability/earth/EarthWall",
            "com/avatarbending/ability/earth/RockColumn",
            "com/avatarbending/ability/earth/EarthWave",
            "com/avatarbending/ability/earth/SlabShackles",
            "com/avatarbending/ability/earth/EarthquakeStomp",
            "com/avatarbending/ability/earth/Metalbending",
            "com/avatarbending/ability/earth/Lavabending",
            "com/avatarbending/ability/fire/BlazingRing",
            "com/avatarbending/ability/fire/Combustion",
            "com/avatarbending/ability/fire/FireBreathing",
            "com/avatarbending/ability/fire/FireFists",
            "com/avatarbending/ability/fire/FireStream",
            "com/avatarbending/ability/fire/FireWhip",
            "com/avatarbending/ability/fire/FlameShield",
            "com/avatarbending/ability/fire/JetPropulsion",
            "com/avatarbending/ability/fire/Lightning",
            "com/avatarbending/ability/fire/MovementCast",
            // Base of every water ability; it overrides usesCharge() to true for all its subclasses.
            "com/avatarbending/ability/water/WaterAbility",
            // Plan 2D Tasks 15-16: water families (usesCharge() true through WaterAbility).
            "com/avatarbending/ability/water/Healing",
            "com/avatarbending/ability/water/Plantbending",
            "com/avatarbending/ability/water/Bloodbending",
            // Air (Plan 4B): AirTechnique declares usesCharge() from its AirTuning row's `charged`
            // column (pinned by AirChargeUsageTest); AirCast is the body-facing view of the same cast.
            "com/avatarbending/ability/air/AirCast",
            "com/avatarbending/ability/air/AirTechnique");

    @Test
    void exactlyTheKnownClassesReadTheCastCharge() throws IOException {
        Path classes = Paths.get("build", "classes", "java", "main");
        Path root = classes.resolve(Paths.get("com", "avatarbending"));
        Assumptions.assumeTrue(Files.isDirectory(root), "Skipping: " + root.toAbsolutePath()
                + " does not exist. Run compileJava (or ./gradlew build/test) first.");

        Set<String> found = new TreeSet<>();
        for (String pkg : SCANNED_PACKAGES) {
            Path dir = root.resolve(pkg);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> paths = Files.walk(dir)) {
                for (Path classFile : paths.filter(p -> p.toString().endsWith(".class")).toList()) {
                    String name = internalName(classes, classFile);
                    if (name.equals(OWNER)) continue; // the record itself declares the accessor
                    if (callsChargeAccessor(classFile)) found.add(outer(name));
                }
            }
        }

        Set<String> unknown = new TreeSet<>(found);
        unknown.removeAll(EXPECTED_READERS);
        if (!unknown.isEmpty()) {
            fail("New caller(s) of AbilityContext.charge(): " + unknown + ".\n"
                    + "Ability.usesCharge() defaults to false, and then AbilityCaster gives EVERY cast a charge of 0 - "
                    + "so an ability that reads ctx.charge() without overriding usesCharge() to true is never charged "
                    + "(a hold-threshold test such as water's held(ctx) is then never true). If the new class is an "
                    + "ability: (1) override `public boolean usesCharge() { return true; }` in it (and in any variant "
                    + "that reads the charge), (2) add its id to ChargeUsageTest's expected set, (3) add its class "
                    + "name to EXPECTED_READERS in this test. If it is plain infrastructure, add it to "
                    + "EXPECTED_READERS with a comment saying why it is safe.");
        }
        Set<String> gone = new TreeSet<>(EXPECTED_READERS);
        gone.removeAll(found);
        assertEquals(Set.of(), gone, "these classes no longer call AbilityContext.charge() (or the scan is broken): "
                + "remove them from EXPECTED_READERS - and from ChargeUsageTest if the ability no longer uses charge");
    }

    /** {@code build/classes/java/main/com/x/Y$Z.class} -> {@code com/x/Y$Z}. */
    private static String internalName(Path classesRoot, Path classFile) {
        String rel = classesRoot.relativize(classFile).toString().replace('\\', '/');
        return rel.substring(0, rel.length() - ".class".length());
    }

    private static String outer(String internalName) {
        int dollar = internalName.indexOf('$');
        return dollar < 0 ? internalName : internalName.substring(0, dollar);
    }

    /** True if the class file's constant pool holds a Methodref to {@code AbilityContext.charge}. */
    private static boolean callsChargeAccessor(Path classFile) throws IOException {
        try (InputStream raw = Files.newInputStream(classFile); DataInputStream in = new DataInputStream(raw)) {
            if (in.readInt() != 0xCAFEBABE) throw new IOException("not a class file: " + classFile);
            in.readUnsignedShort();
            in.readUnsignedShort();
            int count = in.readUnsignedShort();
            String[] utf8 = new String[count];
            int[] classNameIndex = new int[count];   // Class        -> name_index
            int[] refClass = new int[count];         // Methodref    -> class_index
            int[] refNameType = new int[count];      // Methodref    -> name_and_type_index
            int[] ntName = new int[count];           // NameAndType  -> name_index
            List<Integer> methodRefs = new ArrayList<>();
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> utf8[i] = in.readUTF();
                    case 3, 4 -> in.readInt();
                    case 5, 6 -> { in.readLong(); i++; }            // long/double take two slots
                    case 7 -> classNameIndex[i] = in.readUnsignedShort();
                    case 8, 16, 19, 20 -> in.readUnsignedShort();   // String, MethodType, Module, Package
                    case 9, 11, 17, 18 -> { in.readUnsignedShort(); in.readUnsignedShort(); } // Field/InterfaceMethod/Dynamic/InvokeDynamic
                    case 10 -> {                                    // Methodref
                        refClass[i] = in.readUnsignedShort();
                        refNameType[i] = in.readUnsignedShort();
                        methodRefs.add(i);
                    }
                    case 12 -> { ntName[i] = in.readUnsignedShort(); in.readUnsignedShort(); }
                    case 15 -> { in.readUnsignedByte(); in.readUnsignedShort(); } // MethodHandle
                    default -> throw new IOException("unknown constant pool tag " + tag + " in " + classFile);
                }
            }
            for (int ref : methodRefs) {
                String owner = utf8[classNameIndex[refClass[ref]]];
                String name = utf8[ntName[refNameType[ref]]];
                if (OWNER.equals(owner) && METHOD.equals(name)) return true;
            }
            return false;
        }
    }
}
