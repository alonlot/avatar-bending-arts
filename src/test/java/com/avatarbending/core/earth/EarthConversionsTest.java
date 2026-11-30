package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EarthConversionsTest {

    @Test
    void earthCompressionFollowsMasterSpec54() {
        assertEquals(Optional.of("minecraft:stone"), EarthConversions.compress("minecraft:gravel"));
        assertEquals(Optional.of("minecraft:deepslate"), EarthConversions.compress("minecraft:stone"));
        assertEquals(Optional.of("minecraft:stone"), EarthConversions.compress("minecraft:cobblestone"));
        assertEquals(Optional.of("minecraft:sandstone"), EarthConversions.compress("minecraft:sand"));
        assertEquals(Optional.of("minecraft:red_sandstone"), EarthConversions.compress("minecraft:red_sand"));
        // Smooth stone is stone: squeezed, it goes dense and dark like stone does.
        assertEquals(Optional.of("minecraft:deepslate"), EarthConversions.compress("minecraft:smooth_stone"));
    }

    @Test
    void deepslateIsAlreadyAsDenseAsItGets() {
        assertEquals(Optional.empty(), EarthConversions.compress("minecraft:deepslate"));
    }

    @Test
    void etchingCarvesStoneFamiliesIntoTheirChiselledOrPolishedForm() {
        assertEquals(Optional.of("minecraft:chiseled_stone_bricks"), EarthConversions.etch("minecraft:stone"));
        assertEquals(Optional.of("minecraft:chiseled_deepslate"), EarthConversions.etch("minecraft:deepslate"));
        assertEquals(Optional.of("minecraft:polished_andesite"), EarthConversions.etch("minecraft:andesite"));
        assertEquals(Optional.of("minecraft:chiseled_sandstone"), EarthConversions.etch("minecraft:sandstone"));
        assertEquals(Optional.empty(), EarthConversions.etch("minecraft:dirt"));
    }

    @Test
    void anEtchedBlockIsRecognisedSoASecondEtchArmsTheGlyph() {
        assertTrue(EarthConversions.isEtched("minecraft:chiseled_stone_bricks"));
        assertTrue(EarthConversions.isEtched("minecraft:polished_granite"));
        assertFalse(EarthConversions.isEtched("minecraft:stone"));
    }

    @Test
    void mireTakesSoilAndSandButNotStone() {
        assertTrue(EarthConversions.mireable("minecraft:sand"));
        assertTrue(EarthConversions.mireable("minecraft:dirt"));
        assertTrue(EarthConversions.mireable("minecraft:grass_block"));
        assertFalse(EarthConversions.mireable("minecraft:stone"));
        assertFalse(EarthConversions.mireable(EarthConversions.QUICKSAND_ID));
    }

    @Test
    void stairsFoldIntoTheirMaterialsSlab() {
        assertEquals(Optional.of("minecraft:stone_brick_slab"), EarthConversions.foldStair("minecraft:stone_brick_stairs"));
        assertEquals(Optional.of("minecraft:cobblestone_slab"), EarthConversions.foldStair("minecraft:cobblestone_stairs"));
        assertEquals(Optional.empty(), EarthConversions.foldStair("minecraft:stone_slab"));
    }
}
