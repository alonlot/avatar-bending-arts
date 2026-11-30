package com.avatarbending.client.air;

import com.avatarbending.core.air.HeadStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** R-HEAD: hair is removed only by hiding the skin's hat layer, and only for a fully shaved head. */
class AirHeadStyleHooksTest {
    @Test
    void onlyAShavedHeadHidesTheHatLayer() {
        assertTrue(AirHeadStyleHooks.hidesHatLayer(HeadStyle.SHAVED));
        assertFalse(AirHeadStyleHooks.hidesHatLayer(HeadStyle.FOREHEAD), "the back of the hair stays uncut");
        assertFalse(AirHeadStyleHooks.hidesHatLayer(HeadStyle.NONE), "opt-in only");
    }

    @Test
    void tattoosAreDrawnOnlyForATattooedVisiblePlayer() {
        var tattooed = new AirAppearanceCache.Appearance(true, HeadStyle.NONE, false);
        assertTrue(AirAppearanceLayer.drawsTattoo(tattooed, false));
        assertFalse(AirAppearanceLayer.drawsTattoo(tattooed, true), "invisible players show nothing");
        assertFalse(AirAppearanceLayer.drawsTattoo(AirAppearanceCache.Appearance.NONE, false));
        assertFalse(AirAppearanceLayer.drawsTattoo(
                new AirAppearanceCache.Appearance(false, HeadStyle.SHAVED, false), false),
                "a shaved head alone paints nothing (no scalp overlay)");
    }
}
