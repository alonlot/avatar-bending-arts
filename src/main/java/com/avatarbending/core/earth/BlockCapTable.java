package com.avatarbending.core.earth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-ability displaced-block caps (earth spec 2.2, master spec 5.4 "per-ability block caps,
 * configurable"). Entries are "path=cap"; the path may carry the "avatarbending:" prefix.
 */
public final class BlockCapTable {
    public static final int MAX_CAP = 4096;
    private static final String PREFIX = "avatarbending:";

    private final Map<String, Integer> caps;

    private BlockCapTable(Map<String, Integer> caps) {
        this.caps = caps;
    }

    public static BlockCapTable parse(List<? extends String> entries) {
        Map<String, Integer> caps = new HashMap<>();
        if (entries != null) {
            for (String e : entries) {
                Object[] parsed = parseEntry(e);
                if (parsed != null) caps.put((String) parsed[0], (Integer) parsed[1]);
            }
        }
        return new BlockCapTable(caps);
    }

    /** Used as the ForgeConfigSpec list-element validator. */
    public static boolean isValidEntry(Object entry) {
        return entry instanceof String s && parseEntry(s) != null;
    }

    public int capFor(String abilityPath, int dflt) {
        return caps.getOrDefault(strip(abilityPath), dflt);
    }

    private static Object[] parseEntry(String entry) {
        if (entry == null) return null;
        int eq = entry.indexOf('=');
        if (eq <= 0 || eq == entry.length() - 1) return null;
        String path = strip(entry.substring(0, eq).trim());
        if (!path.matches("[a-z0-9_./-]+")) return null;
        int cap;
        try {
            cap = Integer.parseInt(entry.substring(eq + 1).trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (cap < 0) return null;
        return new Object[]{path, Math.min(cap, MAX_CAP)};
    }

    private static String strip(String path) {
        return path.startsWith(PREFIX) ? path.substring(PREFIX.length()) : path;
    }
}
