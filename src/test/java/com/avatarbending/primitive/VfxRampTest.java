package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VfxRampTest {

    /** Fight feel 2.1: four flat tones (core, light, body, dark) then the rim, held in steps. */
    private static void assertTone(VfxRamp ramp, float t, int hex) {
        float[] c = ramp.ramp().sample(t);
        assertEquals(((hex >> 16) & 255) / 255f, c[0], 0.003f, ramp + " r at " + t);
        assertEquals(((hex >> 8) & 255) / 255f, c[1], 0.003f, ramp + " g at " + t);
        assertEquals((hex & 255) / 255f, c[2], 0.003f, ramp + " b at " + t);
    }

    @Test
    void fireIsFourFlatTonesAndADarkRim() {
        assertTrue(VfxRamp.FIRE.flat(), "fire draws flat, not additive white-hot");
        assertTone(VfxRamp.FIRE, 0.15f, 0xfcf7af);
        assertTone(VfxRamp.FIRE, 0.33f, 0xf5d34b);
        assertTone(VfxRamp.FIRE, 0.50f, 0xf8991a);
        assertTone(VfxRamp.FIRE, 0.70f, 0xc14b11);
        assertTone(VfxRamp.FIRE, 0.80f, 0xaf2809);
        assertTone(VfxRamp.FIRE, 0.95f, 0xaf2809);
    }

    @Test
    void blueFireIsFourFlatBlueTones() {
        assertTrue(VfxRamp.BLUE_FIRE.flat());
        assertTone(VfxRamp.BLUE_FIRE, 0.15f, 0xe0f9fc);
        assertTone(VfxRamp.BLUE_FIRE, 0.33f, 0xa4f4fc);
        assertTone(VfxRamp.BLUE_FIRE, 0.50f, 0x59d8f9);
        assertTone(VfxRamp.BLUE_FIRE, 0.70f, 0x5191ba);
        assertTone(VfxRamp.BLUE_FIRE, 0.90f, 0x5191ba);
    }

    @Test
    void theWhipLayersAreFlatPaletteTones() {
        assertTone(VfxRamp.WHIP_BODY, 0.5f, 0xf8991a);
        assertTone(VfxRamp.WHIP_OUTER, 0.5f, 0xc14b11);
        assertTone(VfxRamp.WHIP_LICKS, 0.5f, 0xf5d34b);
        assertTone(VfxRamp.WHIP_CORE, 0.5f, 0xfcf7af);
        assertEquals(24, VfxRamp.WHIP_BODY.wireId());
        assertEquals(27, VfxRamp.WHIP_CORE.wireId());
    }

    @Test
    void otherElementsKeepTheirOldLookAndOnlyFireRampsAreFlat() {
        for (VfxRamp r : VfxRamp.values()) {
            assertEquals(r == VfxRamp.FIRE || r == VfxRamp.BLUE_FIRE || r.name().startsWith("WHIP_"), r.flat(), r + " flat flag");
        }
        assertEquals(List.of(
                new ColorRamp.Stop(0.00f, 1.00f, 0.95f, 0.55f, 0.00f),
                new ColorRamp.Stop(0.10f, 1.00f, 0.85f, 0.12f, 0.95f),
                new ColorRamp.Stop(0.55f, 0.95f, 0.55f, 0.02f, 0.85f),
                new ColorRamp.Stop(1.00f, 0.35f, 0.10f, 0.05f, 0.00f)), VfxRamp.FIRE_GLOW.ramp().stops());
        assertEquals(44, VfxRamp.FIRE_GLOW.wireId());
        assertEquals(45, VfxRamp.BLUE_GLOW.wireId());
    }

    @Test
    void everyRampIsWellFormed() {
        for (VfxRamp ramp : VfxRamp.values()) {
            List<ColorRamp.Stop> stops = ramp.ramp().stops();
            assertTrue(stops.size() >= 2, ramp + " needs at least two stops");
            assertEquals(0f, stops.get(0).t(), ramp + " must start at t=0");
            assertEquals(1f, stops.get(stops.size() - 1).t(), ramp + " must end at t=1");
            for (int i = 0; i < stops.size(); i++) {
                ColorRamp.Stop s = stops.get(i);
                if (i > 0) assertTrue(s.t() > stops.get(i - 1).t(), ramp + " stop t must strictly increase");
                for (float c : new float[] {s.r(), s.g(), s.b(), s.a()}) {
                    assertTrue(c >= 0f && c <= 1f, ramp + " component out of [0,1]: " + s);
                }
            }
            // Additive sprites that do not start and end at alpha 0 visibly pop in/out.
            assertEquals(0f, stops.get(0).a(), ramp + " must fade in from alpha 0");
            assertEquals(0f, stops.get(stops.size() - 1).a(), ramp + " must fade out to alpha 0");
        }
    }

    @Test
    void blueFireSharesFiresAlphaEnvelopeAndIsBlue() {
        List<ColorRamp.Stop> fire = VfxRamp.FIRE.ramp().stops();
        List<ColorRamp.Stop> blue = VfxRamp.BLUE_FIRE.ramp().stops();
        assertEquals(fire.size(), blue.size());
        for (int i = 0; i < fire.size(); i++) {
            assertEquals(fire.get(i).t(), blue.get(i).t(), "same keyframe times");
            assertEquals(fire.get(i).a(), blue.get(i).a(), "same alpha envelope");
            assertTrue(blue.get(i).b() > blue.get(i).r(), "blue fire must be blue-dominant at every stop");
            assertTrue(blue.get(i).b() >= blue.get(i).g(), "blue fire must not read green");
        }
    }

    @Test
    void lightningIsWhiteCyanAndShort() {
        List<ColorRamp.Stop> stops = VfxRamp.LIGHTNING.ramp().stops();
        float[] peak = VfxRamp.LIGHTNING.ramp().sample(stops.get(1).t());
        assertTrue(peak[0] > 0.9f && peak[1] > 0.9f && peak[2] > 0.9f, "peaks white");
        assertTrue(stops.get(1).t() < VfxRamp.FIRE.ramp().stops().get(1).t(),
                "lightning flashes to full brightness sooner than fire");
        float[] late = VfxRamp.LIGHTNING.ramp().sample(0.5f);
        assertTrue(late[1] > late[0] + 0.2f && late[2] > late[0] + 0.2f, "decays toward cyan, never violet");
        assertTrue(late[3] < VfxRamp.FIRE.ramp().sample(0.5f)[3], "short: mostly faded by mid-life");
    }

    @Test
    void combatCoreRampsUseExactlyIds52To55AndAreFlat() {
        assertEquals(52, VfxRamp.CLASH_FLASH.wireId());
        assertEquals(53, VfxRamp.STEAM.wireId());
        assertEquals(54, VfxRamp.DUST_LIGHT.wireId());
        assertEquals(55, VfxRamp.DUST_DARK.wireId());
        assertSame(VfxRamp.DUST_DARK, VfxRamp.byWireId(55));
        float[] white = VfxRamp.CLASH_FLASH.ramp().sample(0.3f);
        assertTrue(white[0] > 0.99f && white[1] > 0.99f && white[2] > 0.99f, "clash flash is white");
        float[] steam = VfxRamp.STEAM.ramp().sample(0.3f);
        assertTrue(steam[0] > 0.8f && Math.abs(steam[0] - steam[2]) < 0.1f, "steam is a flat white-grey");
        float[] light = VfxRamp.DUST_LIGHT.ramp().sample(0.3f);
        float[] dark = VfxRamp.DUST_DARK.ramp().sample(0.3f);
        assertEquals(0xd9 / 255f, light[0], 0.01f);
        assertEquals(0xc4 / 255f, light[1], 0.01f);
        assertEquals(0x9a / 255f, light[2], 0.01f);
        assertEquals(0x8a / 255f, dark[0], 0.01f);
        assertEquals(0x6a / 255f, dark[1], 0.01f);
        assertEquals(0x44 / 255f, dark[2], 0.01f);
        assertTrue(light[0] > dark[0], "the rim is darker than the body");
    }

    @Test
    void wireIdsAreUniqueAndRoundTrip() {
        Set<Integer> seen = new HashSet<>();
        for (VfxRamp ramp : VfxRamp.values()) {
            assertTrue(seen.add(ramp.wireId()), "duplicate wire id " + ramp.wireId());
            assertSame(ramp, VfxRamp.byWireId(ramp.wireId()));
        }
        assertNull(VfxRamp.byWireId(9999));
        assertNull(VfxRamp.byWireId(-1));
    }

    @Test
    void energyOrangeKeepsTheOldWhipColours() {
        float[] body = VfxRamp.ENERGY_ORANGE_BODY.ramp().sample(0.5f);
        float[] core = VfxRamp.ENERGY_ORANGE_CORE.ramp().sample(0.5f);
        assertEquals(1.00f, body[0], 1e-4f);
        assertEquals(0.416f, body[1], 1e-4f);
        assertEquals(0.10f, body[2], 1e-4f);
        assertEquals(0.93f, core[1], 1e-4f);
        assertEquals(32, VfxRamp.ENERGY_ORANGE_BODY.wireId());
        assertEquals(33, VfxRamp.ENERGY_ORANGE_CORE.wireId());
    }

    // Red if: the combustion ramps move off ids 50/51 or lose their canon colours (#f9e144 body, #fef8d1 core).
    @Test
    void combustionRampsKeepTheirIdsAndColours() {
        assertEquals(50, VfxRamp.COMBUSTION_BLAST.wireId());
        assertEquals(51, VfxRamp.COMBUSTION_CORE.wireId());
        float[] blast = VfxRamp.COMBUSTION_BLAST.ramp().sample(0.3f);
        assertEquals(0xf9 / 255f, blast[0], 0.01f);
        assertEquals(0xe1 / 255f, blast[1], 0.01f);
        assertEquals(0x44 / 255f, blast[2], 0.01f);
        float[] core = VfxRamp.COMBUSTION_CORE.ramp().sample(0.3f);
        assertEquals(0xfe / 255f, core[0], 0.01f);
        assertEquals(0xf8 / 255f, core[1], 0.01f);
        assertEquals(0xd1 / 255f, core[2], 0.01f);
    }
}
