package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyDefaultsTest {
    /** Vanilla 1.20.1 defaults: W A S D SPACE LSHIFT LCTRL E Q F T SLASH L P C X Z TAB ESC, F1-F11, 1-9. */
    private static Set<Integer> vanilla() {
        Set<Integer> s = new HashSet<>();
        for (int k : new int[]{87, 65, 83, 68, 32, 340, 341, 69, 81, 70, 84, 47, 76, 80, 67, 88, 90, 258, 256}) s.add(k);
        for (int k = 290; k <= 300; k++) s.add(k);
        for (int k = 49; k <= 57; k++) s.add(k);
        return s;
    }

    @Test
    void newDefaultsCollideWithNothing() {
        Set<Integer> taken = vanilla();
        for (int k : new int[]{BendingKeyDefaults.BEND, BendingKeyDefaults.WHEEL, BendingKeyDefaults.MODIFIER,
                BendingKeyDefaults.MOUNT_DESCEND}) taken.add(k);
        for (int k : new int[]{BendingKeyDefaults.STANCE, BendingKeyDefaults.LOADOUT, BendingKeyDefaults.AVATAR_STATE,
                BendingKeyDefaults.AVATAR_MOVE}) {
            assertFalse(taken.contains(k), "key " + k + " is already a vanilla or mod default");
            taken.add(k);
        }
    }

    @Test
    void noTwoModKeysShareADefault() {
        Set<Integer> seen = new HashSet<>();
        for (int k : BendingKeyDefaults.all()) assertTrue(seen.add(k), "two mod keys default to " + k);
    }

    /** Every KeyMapping in the source takes its default from BendingKeyDefaults (or is unbound), so the checks above cover it. */
    @Test
    void everyKeyMappingUsesTheDefaultsTable() throws Exception {
        Pattern mapping = Pattern.compile("new KeyMapping\\((.{0,300}?)\\);", Pattern.DOTALL);
        int count = 0;
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                Matcher m = mapping.matcher(Files.readString(f));
                while (m.find()) {
                    count++;
                    String args = m.group(1);
                    assertTrue(args.contains("BendingKeyDefaults.") || args.contains("InputConstants.UNKNOWN"),
                            f + ": KeyMapping default not in BendingKeyDefaults: " + args.replaceAll("\\s+", " "));
                }
            }
        }
        assertEquals(BendingKeyDefaults.all().length + 1, count, "KeyMappings found (all() plus unbound Energybend)");
    }
}
