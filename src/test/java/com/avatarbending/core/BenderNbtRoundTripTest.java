package com.avatarbending.core;

import org.junit.jupiter.api.Test;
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
}
