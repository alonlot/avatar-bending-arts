package com.avatarbending.core.earth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/** The lavabending master's lesson decision and its placement data. */
class LavabendingLessonTest {
    private static final String MASTER_NAME = "npc.avatarbending.name.master_ostrin_kell";

    // Red if: any of the eight (tier, seismic, metal) combinations other than the full path is taught.
    @Test
    void onlyTheFullPathIsTaught() {
        for (int bits = 0; bits < 8; bits++) {
            boolean master = (bits & 1) != 0, seismic = (bits & 2) != 0, metal = (bits & 4) != 0;
            assertEquals(master && seismic && metal, LavabendingLesson.offered(master, seismic, metal, false),
                    "bits " + bits);
        }
    }

    // Red if: a student who already knows lavabending is offered it again.
    @Test
    void knownIsNeverOfferedAgain() {
        assertEquals(LavabendingLesson.Verdict.ALREADY_KNOWN, LavabendingLesson.verdict(true, true, true, true));
    }

    // Red if: a non-master is told the path is unfinished (or the reverse), or a refusal has no message.
    @Test
    void refusalsAreSpecific() {
        assertEquals(LavabendingLesson.Verdict.NOT_MASTER, LavabendingLesson.verdict(false, true, true, false));
        assertEquals(LavabendingLesson.Verdict.NOT_MASTER, LavabendingLesson.verdict(false, false, false, false));
        assertEquals(LavabendingLesson.Verdict.PATH_UNFINISHED, LavabendingLesson.verdict(true, true, false, false));
        assertEquals(LavabendingLesson.Verdict.PATH_UNFINISHED, LavabendingLesson.verdict(true, false, true, false));
        assertNull(LavabendingLesson.refusalKey(LavabendingLesson.Verdict.TEACH));
        assertNotEquals(LavabendingLesson.refusalKey(LavabendingLesson.Verdict.NOT_MASTER),
                LavabendingLesson.refusalKey(LavabendingLesson.Verdict.PATH_UNFINISHED));
    }

    // Red if: the Earth Rumble marker file places the lavabending master other than exactly once.
    @Test
    void earthRumblePlacesTheMasterExactlyOnce() throws IOException {
        String text = Files.readString(Paths.get("src", "main", "resources", "data", "avatarbending",
                "npc_settlements", "earth_earth_rumble.json"), StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        int n = 0;
        for (JsonElement e : root.getAsJsonArray("points")) {
            JsonObject p = e.getAsJsonObject();
            if (MASTER_NAME.equals(p.get("name").getAsString())) {
                n++;
                assertEquals("MASTER", p.get("rank").getAsString());
            }
        }
        assertEquals(1, n);
    }

    // Red if: the lang file lacks the master's name or either refusal message.
    @Test
    void langKeysExist() throws IOException {
        String text = Files.readString(Paths.get("src", "main", "resources", "assets", "avatarbending",
                "lang", "en_us.json"), StandardCharsets.UTF_8);
        JsonObject lang = JsonParser.parseString(text).getAsJsonObject();
        for (String k : new String[]{MASTER_NAME, LavabendingLesson.NOT_MASTER_KEY, LavabendingLesson.PATH_UNFINISHED_KEY}) {
            assertTrue(lang.has(k), k);
        }
    }
}
