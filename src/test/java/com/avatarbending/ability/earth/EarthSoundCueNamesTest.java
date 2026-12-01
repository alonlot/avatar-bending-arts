package com.avatarbending.ability.earth;

import com.avatarbending.core.earth.EarthSoundNames;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every sound cue the earth code plays is registered (EarthSoundNames, pure). EarthSoundCues only
 * logs a missing name at runtime; this test makes it a build failure. It scans every Java source
 * for EarthSoundCues.play / EarthSoundCues.hero calls: the family argument is familyPath(), a
 * literal, or a FAMILY constant; the cue argument may be a literal or a ternary of literals.
 */
class EarthSoundCueNamesTest {
    private static final Path ROOT = Paths.get("src/main/java");
    private static final Pattern CALL = Pattern.compile("EarthSoundCues\\.(play|hero)\\(");
    private static final Pattern LITERAL = Pattern.compile("\"([a-z_]+)\"");
    private static final Pattern CONSTANT = Pattern.compile("String\\s+FAMILY\\s*=\\s*(?:[A-Za-z_.]+\\s*\\+\\s*)?\"([a-z_]+)\"");

    /** Splits the argument list that starts right after the opening paren, honouring nesting and strings. */
    private static List<String> args(String src, int from) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        boolean str = false;
        StringBuilder cur = new StringBuilder();
        for (int i = from; i < src.length(); i++) {
            char c = src.charAt(i);
            if (str) {
                cur.append(c);
                if (c == '"' && src.charAt(i - 1) != '\\') str = false;
                continue;
            }
            if (c == '"') { str = true; cur.append(c); continue; }
            if (c == '(' || c == '[' || c == '{') depth++;
            if (c == ')' || c == ']' || c == '}') {
                if (depth == 0) { out.add(cur.toString().trim()); return out; }
                depth--;
            }
            if (c == ',' && depth == 0) { out.add(cur.toString().trim()); cur.setLength(0); continue; }
            cur.append(c);
        }
        throw new AssertionError("unbalanced call");
    }

    /** An extra cue (cable_zip...) played from a class named after its family (MetalbendingMetalArmor). */
    private static boolean extraOfFamilyClass(String className, String cue) {
        for (String extra : EarthSoundNames.EXTRA) {
            String[] parts = extra.split("\\.");
            if (!parts[2].equals(cue)) continue;
            StringBuilder camel = new StringBuilder();
            for (String w : parts[1].split("_")) camel.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            if (className.startsWith(camel.toString())) return true;
        }
        return false;
    }

    private static List<String> literals(String expr) {
        List<String> out = new ArrayList<>();
        Matcher m = LITERAL.matcher(expr);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void everyPlayedCueIsRegistered() throws IOException {
        Set<String> all = Set.copyOf(EarthSoundNames.all());
        List<Path> sources;
        try (Stream<Path> files = Files.walk(ROOT)) {
            sources = files.filter(p -> p.toString().endsWith(".java")).toList();
        }
        // FAMILY constants by simple class name (EarthArmorVfx.FAMILY) and per file (bare FAMILY)
        Map<String, String> constants = new HashMap<>();
        for (Path f : sources) {
            Matcher c = CONSTANT.matcher(Files.readString(f, StandardCharsets.UTF_8));
            if (c.find()) constants.put(f.getFileName().toString().replace(".java", ""), c.group(1));
        }
        List<String> bad = new ArrayList<>();
        int calls = 0;
        for (Path f : sources) {
            String name = f.getFileName().toString().replace(".java", "");
            if (name.equals("EarthSoundCues")) continue;
            String src = Files.readString(f, StandardCharsets.UTF_8);
            Matcher m = CALL.matcher(src);
            while (m.find()) {
                calls++;
                List<String> a = args(src, m.end());
                if (m.group(1).equals("hero")) {
                    String cue = a.get(2);
                    List<String> lits = literals(cue);
                    if (lits.isEmpty()) { bad.add(name + ": unresolved hero cue " + cue); continue; }
                    for (String h : lits) if (!EarthSoundNames.HERO.contains(h)) bad.add(name + ": hero " + h);
                    continue;
                }
                String family = a.get(2);
                List<String> cues = literals(a.get(3));
                if (cues.isEmpty()) { bad.add(name + ": unresolved cue " + a.get(3)); continue; }
                if (family.equals("familyPath()")) {
                    for (String cue : cues) {
                        if (!EarthSoundNames.CUES.contains(cue) && !extraOfFamilyClass(name, cue)) {
                            bad.add(name + ": familyPath() + " + cue);
                        }
                    }
                    continue;
                }
                if (family.startsWith("EarthSoundCues.familyOf(")) {
                    // the family is only known at runtime, so only the four standard cues are safe
                    for (String cue : cues) {
                        if (!EarthSoundNames.CUES.contains(cue)) bad.add(name + ": familyOf() + " + cue);
                    }
                    continue;
                }
                String resolved;
                List<String> fl = literals(family);
                if (family.startsWith("\"") && fl.size() == 1) {
                    resolved = fl.get(0);
                } else if (family.equals("FAMILY")) {
                    resolved = constants.get(name);
                } else if (family.endsWith(".FAMILY")) {
                    resolved = constants.get(family.substring(0, family.length() - ".FAMILY".length()));
                } else {
                    resolved = null;
                }
                if (resolved == null) { bad.add(name + ": unresolved family " + family); continue; }
                for (String cue : cues) {
                    if (!all.contains(EarthSoundNames.family(resolved, cue))) bad.add(name + ": " + resolved + "." + cue);
                }
            }
        }
        assertTrue(calls >= 40, "the scan found only " + calls + " calls; the scanner is broken");
        assertTrue(bad.isEmpty(), "cues that are not registered or not understood: " + bad);
    }
}
