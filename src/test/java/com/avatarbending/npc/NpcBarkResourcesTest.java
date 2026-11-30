package com.avatarbending.npc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The bark manifest is the oracle: every line has its OGG and sounds.json entry, every event is registered, and vice versa. */
class NpcBarkResourcesTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/avatarbending");

    @Test
    void manifestSoundsJsonFilesAndRegisteredEventsAgree() throws Exception {
        JsonObject manifest = JsonParser.parseString(Files.readString(Path.of("build_scripts/npc/npc_barks_manifest.json"))).getAsJsonObject();
        JsonObject sounds = JsonParser.parseString(Files.readString(ASSETS.resolve("sounds.json"))).getAsJsonObject();
        JsonObject lang = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"))).getAsJsonObject();
        Set<String> soundRefs = new HashSet<>();
        Set<String> events = new HashSet<>();
        for (String key : sounds.keySet()) {
            if (!key.startsWith("npc.")) continue;
            events.add(key);
            JsonObject entry = sounds.getAsJsonObject(key);
            assertTrue(lang.has(entry.get("subtitle").getAsString()), "no subtitle for " + key);
            entry.getAsJsonArray("sounds").forEach(s -> soundRefs.add(s.isJsonObject()
                    ? s.getAsJsonObject().get("name").getAsString() : s.getAsString()));
        }
        assertEquals(events, NpcBarkCatalog.keys(), "sounds.json npc events vs NpcBarkCatalog");
        var lines = manifest.get("lines");
        Set<String> manifestRefs = new HashSet<>();
        lines.getAsJsonArray().forEach(l -> {
            String id = l.getAsJsonObject().get("id").getAsString();
            manifestRefs.add("avatarbending:npc/" + id);
            assertTrue(Files.isRegularFile(ASSETS.resolve("sounds/npc/" + id + ".ogg")), "missing ogg " + id);
        });
        assertEquals(manifestRefs, soundRefs, "manifest lines vs sounds.json references");
    }
}
