package com.avatarbending.core.air.bending;

import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.core.sound.LoopClock;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ChannelLoopTest {
    static final Path MANIFEST = Paths.get("build_scripts", "air", "air_sounds_manifest.json");

    /** Loop cue name -> measured file length in seconds, from the generator's manifest (the oracle). */
    static Map<String, Double> manifestLoops() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, Double> out = new HashMap<>();
        for (JsonElement e : root.getAsJsonArray("cues")) {
            JsonObject c = e.getAsJsonObject();
            if (!c.get("loop").getAsBoolean()) continue;
            out.put(c.get("name").getAsString(), c.getAsJsonObject("probe").get("actual_seconds").getAsDouble());
        }
        return out;
    }

    @Test
    void everyGeneratedLoopHasItsMeasuredLength() throws IOException {
        Map<String, Double> loops = manifestLoops();
        assertFalse(loops.isEmpty());
        assertEquals(loops.keySet(), ChannelLoop.CLIP_TICKS.keySet(), "one length per generated loop cue");
        loops.forEach((name, seconds) -> assertEquals((int) Math.round(seconds * 20), ChannelLoop.clipTicks(name),
                name + ": the re-play period must follow the file's real length"));
    }

    @Test
    void everyLoopRowOfTheCueTableIsTimed() {
        for (AirCueTable.Row r : AirCueTable.ROWS) {
            if (r.loop()) assertTrue(ChannelLoop.CLIP_TICKS.containsKey(r.name()), r.name());
        }
    }

    @Test
    void anUnknownCueUsesTheFallbackLengthAndThePeriodOverlapsTheClip() {
        assertEquals(ChannelLoop.FALLBACK_CLIP_TICKS, ChannelLoop.clipTicks("fallback_loop"));
        assertEquals(ChannelLoop.FALLBACK_CLIP_TICKS, ChannelLoop.clipTicks(null));
        assertEquals(LoopClock.periodFor(60), ChannelLoop.period("air_channel_loop"));
        assertTrue(ChannelLoop.period("air_channel_loop") < 60, "the next play starts before the last one ends");
    }

    @Test
    void reEmitsEveryPeriodAfterTheStart() {
        int period = 57;
        assertFalse(ChannelLoop.reEmitDue(0, period), "the start already played it");
        assertFalse(ChannelLoop.reEmitDue(56, period));
        assertTrue(ChannelLoop.reEmitDue(57, period));
        assertFalse(ChannelLoop.reEmitDue(58, period));
        assertTrue(ChannelLoop.reEmitDue(114, period));
        assertFalse(ChannelLoop.reEmitDue(10, 0), "a broken period never spams");
    }
}
