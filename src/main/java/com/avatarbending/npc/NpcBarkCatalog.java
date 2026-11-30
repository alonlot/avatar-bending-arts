package com.avatarbending.npc;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Every bark sound event key ({@code npc.<nation>.<voice>.<situation>}) that has generated lines
 * (see {@code build_scripts/npc/npc_barks_manifest.json}). Pure, so the resource test can compare it
 * with sounds.json without a game; {@link NpcBarks} registers exactly these.
 */
public final class NpcBarkCatalog {
    private static final Set<String> KEYS = new LinkedHashSet<>();

    static {
        voice("fire", "soldier", "spot", "attack", "hurt", "flee", "victory", "greet");
        voice("fire", "master", "spot", "attack", "hurt", "victory", "greet", "teach", "refuse");
        voice("fire", "sage", "greet", "teach", "refuse");
        voice("water", "warrior", "spot", "attack", "hurt", "greet");
        voice("water", "master", "teach", "refuse");
        voice("earth", "soldier", "spot", "attack", "hurt", "greet");
        voice("earth", "master", "teach", "refuse");
        voice("air", "monk", "spot", "attack", "greet");
        voice("air", "elder", "teach", "refuse");
        voice("avatar", "state", "shout");
    }

    private NpcBarkCatalog() {}

    private static void voice(String nation, String voice, String... situations) {
        for (String s : situations) KEYS.add("npc." + nation + "." + voice + "." + s);
    }

    public static Set<String> keys() { return Collections.unmodifiableSet(KEYS); }
}
