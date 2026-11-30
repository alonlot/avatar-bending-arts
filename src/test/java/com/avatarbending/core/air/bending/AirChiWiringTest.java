package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * R-CHIWIRE (drift E9, form C): BenderCapability's chi tick sends airbenders through
 * {@link AirChiRegen}, in their own branch, never through the flat default. Read from the source
 * because the capability's tick needs a live server player; the GameTest
 * {@code AirChiGameTests4B} proves the behaviour.
 */
class AirChiWiringTest {
    static final Path CAPABILITY = Paths.get("src", "main", "java", "com", "avatarbending", "core", "BenderCapability.java");

    @Test
    void theChiTickHasOneAirBranchCallingAirChiRegen() throws IOException {
        String src = Files.readString(CAPABILITY, StandardCharsets.UTF_8);
        Matcher branch = Pattern.compile("else if \\(state\\.getElement\\(\\) == Element\\.AIR\\) \\{(.*?)\\n\\s*}", Pattern.DOTALL)
                .matcher(src);
        assertTrue(branch.find(), "an `else if (state.getElement() == Element.AIR)` branch in the chi tick");
        assertTrue(branch.group(1).contains("AirChiRegen.tickRegen(player, state.chi())"),
                "the AIR branch calls AirChiRegen.tickRegen: " + branch.group(1));
        assertFalse(branch.find(), "exactly one AIR branch");
        assertEquals(1, count(src, "AirChiRegen.tickRegen"), "air regen is wired once");
    }

    @Test
    void sampledEveryTenTicksAtTheFlatRateTimesTheMultiplier() {
        assertEquals(10, AirChiRegen.SAMPLE_EVERY);
        assertEquals(0.25f, AirChiRegen.BASE_REGEN_PER_TICK);
        assertTrue(AirChiRegen.samples(0) && AirChiRegen.samples(10) && AirChiRegen.samples(20));
        assertFalse(AirChiRegen.samples(1) || AirChiRegen.samples(9) || AirChiRegen.samples(11));
        assertEquals(2.5f, AirChiRegen.lump(), 1e-6f, "one sample pays the ten ticks it covers");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
