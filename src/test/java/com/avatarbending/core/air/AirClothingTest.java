package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static com.avatarbending.core.air.AirClothing.*;
import static org.junit.jupiter.api.Assertions.*;

class AirClothingTest {

    @Test
    void nunsRobesAreTheMonksStatLine() {
        assertEquals(fullSet(Garment.MONK_ROBES), fullSet(Garment.NUN_ROBES), "line 373");
        assertEquals(Garment.MONK_ROBES.pieces(), Garment.NUN_ROBES.pieces());
        assertNotEquals(Garment.MONK_ROBES.textureName(), Garment.NUN_ROBES.textureName(), "a second model");
    }

    @Test
    void ceremonialAndPilgrimClothesGiveNothing() {
        assertEquals(Bonus.NONE, fullSet(Garment.ANOINTING_ROBE));
        assertEquals(Bonus.NONE, fullSet(Garment.PILGRIM_WRAP));
    }

    @Test
    void youngGarbIsMovementAndMonkIsSpirit() {
        Bonus garb = fullSet(Garment.YOUNG_GARB);
        Bonus monk = fullSet(Garment.MONK_ROBES);
        assertTrue(garb.speed() > 0f && garb.jumpBoost() > 0f && garb.gliderDrainFactor() < 1f);
        assertEquals(0f, garb.attachmentResistance());
        assertTrue(monk.chiRegen() > 0f && monk.attachmentResistance() > 0f);
        assertEquals(0f, monk.speed());
    }

    @Test
    void partialSetsScaleLinearlyAndClamp() {
        Bonus one = bonus(Garment.YOUNG_GARB, 1);
        Bonus full = fullSet(Garment.YOUNG_GARB);
        assertEquals(full.speed() / 3f, one.speed(), 1e-6f);
        assertEquals(1f - (1f - full.gliderDrainFactor()) / 3f, one.gliderDrainFactor(), 1e-6f);
        assertEquals(Bonus.NONE, bonus(Garment.YOUNG_GARB, 0));
        assertEquals(full, bonus(Garment.YOUNG_GARB, 99));
    }

    @Test
    void mixedGarmentsCombine() {
        Map<Garment, Integer> worn = new EnumMap<>(Garment.class);
        worn.put(Garment.YOUNG_GARB, 1);
        worn.put(Garment.MONK_ROBES, 1);
        Bonus b = combine(worn);
        assertEquals(bonus(Garment.YOUNG_GARB, 1).speed(), b.speed(), 1e-6f);
        assertEquals(bonus(Garment.MONK_ROBES, 1).attachmentResistance(), b.attachmentResistance(), 1e-6f);
        assertEquals(Bonus.NONE, combine(Map.of()));
    }
}
