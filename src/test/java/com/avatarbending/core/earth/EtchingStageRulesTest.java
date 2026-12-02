package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EtchingStageRulesTest {
    @Test
    void aSigilOrGlyphLeftOnTheStageIsWiped() {
        assertTrue(EtchingStageRules.leftover("minecraft:chiseled_stone_bricks"));
        assertTrue(EtchingStageRules.leftover("minecraft:chiseled_deepslate"));
        assertTrue(EtchingStageRules.leftover(EarthConversions.GLYPH_ID));
    }

    @Test
    void plainStageBlocksAreKept() {
        assertFalse(EtchingStageRules.leftover("minecraft:smooth_stone"));
        assertFalse(EtchingStageRules.leftover("minecraft:stone"));
        assertFalse(EtchingStageRules.leftover("minecraft:air"));
        assertFalse(EtchingStageRules.leftover(null));
    }

    @Test
    void theStagedStoneCarvesIntoASigilWhenEtched() {
        assertTrue(EarthConversions.etch("minecraft:smooth_stone").isPresent(), "the bare stone takes a sigil");
        assertTrue(EtchingStageRules.leftover(EarthConversions.etch("minecraft:smooth_stone").get()));
    }
}
