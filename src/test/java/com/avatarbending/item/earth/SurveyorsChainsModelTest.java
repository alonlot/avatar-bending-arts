package com.avatarbending.item.earth;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The surveyors' chains model must read as a chain (many small links, bent), not a rigid staff. */
class SurveyorsChainsModelTest {
    @Test
    void modelIsManySmallLinksThatBend() throws IOException {
        Path p = Path.of("src/main/resources/assets/avatarbending/models/item/surveyors_chains.json");
        JsonObject base;
        try (Reader r = Files.newBufferedReader(p)) {
            base = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("base");
        }
        JsonArray els = base.getAsJsonArray("elements");
        int rotated = 0;
        double maxLen = 0;
        for (var e : els) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("rotation")) rotated++;
            JsonArray f = o.getAsJsonArray("from"), t = o.getAsJsonArray("to");
            for (int i = 0; i < 2; i++) {
                maxLen = Math.max(maxLen, t.get(i).getAsDouble() - f.get(i).getAsDouble());
            }
        }
        assertTrue(els.size() >= 20, "needs many link elements, got " + els.size());
        assertTrue(rotated >= 8, "links must be turned along a sagging curve, got " + rotated + " rotated");
        assertTrue(maxLen <= 6.0, "no rigid long bar: longest element extent " + maxLen);
    }
}
