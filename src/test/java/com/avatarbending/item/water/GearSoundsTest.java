package com.avatarbending.item.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The gear lane's play-by-id constants are exactly the catalog's item/culture extension ids. */
class GearSoundsTest {
    @Test
    void gearCueIdsAreTheCatalogsItemAndCultureIds() {
        assertEquals(WaterSoundCatalog.ITEM_AND_CULTURE, GearSounds.ALL);
    }
}
