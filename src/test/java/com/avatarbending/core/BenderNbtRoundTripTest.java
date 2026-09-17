package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class BenderNbtRoundTripTest {
    @Test
    void stateSurvivesAWriteReadCycle() {
        BenderState original = new BenderState();
        original.awaken(Element.FIRE);
        original.setTier(MasteryTier.ADEPT);
        original.learn("avatarbending:fire_fists", Element.FIRE, MasteryTier.NOVICE);
        original.learn("avatarbending:fire_whip", Element.FIRE, MasteryTier.ADEPT);
        original.equip("avatarbending:fire_whip");
        original.chi().spend(35f);
        original.cooldowns().set("avatarbending:fire_whip", 42);

        Map<String, Object> flat = BenderCodec.write(original);
        BenderState restored = BenderCodec.read(flat);

        assertEquals(Element.FIRE, restored.getElement());
        assertEquals(MasteryTier.ADEPT, restored.getTier());
        assertEquals(original.getLearned(), restored.getLearned());
        assertEquals("avatarbending:fire_whip", restored.getEquipped());
        assertEquals(65f, restored.chi().get(), 0.001f);
        assertEquals(42, restored.cooldowns().remaining("avatarbending:fire_whip"));
    }

    @Test
    void readingAnEmptyMapYieldsAFreshNonBender() {
        BenderState restored = BenderCodec.read(Map.of());
        assertEquals(Element.NONE, restored.getElement());
        assertEquals(MasteryTier.NOVICE, restored.getTier());
        assertTrue(restored.getLearned().isEmpty());
        assertEquals(BenderState.DEFAULT_MAX_CHI, restored.chi().get(), 0.001f);
    }

    @Test
    void partialLegacyMapWithOnlyElementRestoresWithoutThrowing() {
        Map<String, Object> partial = new HashMap<>();
        partial.put(BenderCodec.ELEMENT, "water");

        BenderState restored = assertDoesNotThrow(() -> BenderCodec.read(partial));

        assertEquals(Element.WATER, restored.getElement());
        assertEquals(MasteryTier.NOVICE, restored.getTier());
        assertTrue(restored.getLearned().isEmpty());
        assertEquals("", restored.getEquipped());
        assertEquals(BenderState.DEFAULT_MAX_CHI, restored.chi().getMax(), 0.001f);
        assertEquals(BenderState.DEFAULT_MAX_CHI, restored.chi().get(), 0.001f);
    }

    @Test
    void nonNumericCooldownValuesAreIgnoredRatherThanThrowing() {
        Map<String, Object> cooldowns = new HashMap<>();
        cooldowns.put("avatarbending:fire_fists", "not-a-number");
        cooldowns.put("avatarbending:fire_whip", 12);
        Map<String, Object> in = new HashMap<>();
        in.put(BenderCodec.COOLDOWNS, cooldowns);

        BenderState restored = assertDoesNotThrow(() -> BenderCodec.read(in));

        assertTrue(restored.cooldowns().isReady("avatarbending:fire_fists"));
        assertEquals(12, restored.cooldowns().remaining("avatarbending:fire_whip"));
    }

    @Test
    void chiGreaterThanChiMaxIsClampedOnRestore() {
        Map<String, Object> in = new HashMap<>();
        in.put(BenderCodec.CHI_MAX, 50f);
        in.put(BenderCodec.CHI, 999f);

        BenderState restored = BenderCodec.read(in);

        assertEquals(50f, restored.chi().getMax(), 0.001f);
        assertEquals(50f, restored.chi().get(), 0.001f);
    }

    @Test
    void chiMaxSurvivesARoundTrip() {
        BenderState original = new BenderState();
        original.chi().setMax(250f);
        original.chi().setAbsolute(250f);

        BenderState restored = BenderCodec.read(BenderCodec.write(original));

        assertEquals(250f, restored.chi().getMax(), 0.001f);
        assertEquals(250f, restored.chi().get(), 0.001f);
    }
}
