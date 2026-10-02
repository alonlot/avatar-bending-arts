package com.avatarbending.primitive;

import com.avatarbending.primitive.KeyHintLines.Keys;
import com.avatarbending.primitive.KeyHintLines.Kind;
import com.avatarbending.primitive.KeyHintLines.Line;
import com.avatarbending.primitive.KeyHintLines.Variant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class KeyHintLinesTest {
    private static final Keys DEFAULT = new Keys("V", "Left Alt", "Left Shift");
    private static final String D = KeyHintLines.DASH;

    private static List<Kind> kinds(List<Line> lines) {
        return lines.stream().map(Line::kind).toList();
    }

    @Test
    void tapOnlyFamilyHasOneLine() {
        List<Line> lines = KeyHintLines.build(DEFAULT, "burning slash", false, "", null, null);
        assertEquals(List.of(Kind.TAP), kinds(lines));
        assertEquals("[V] tap " + D + " burning slash", lines.get(0).plain());
    }

    @Test
    void holdLineOnlyWhenTheAbilityUsesCharge() {
        assertEquals(List.of(Kind.TAP),
                kinds(KeyHintLines.build(DEFAULT, "a", false, "charged text", null, null)));
        List<Line> charged = KeyHintLines.build(DEFAULT, "a", true, "bigger fireball", null, null);
        assertEquals(List.of(Kind.TAP, Kind.HOLD), kinds(charged));
        assertEquals("[Hold V] " + D + " bigger fireball", charged.get(1).plain());
    }

    @Test
    void modifierAndShiftLinesOnlyWhenTheFamilyHasThatVariant() {
        Variant disc = new Variant("Whirling Disc", "spinning disc");
        Variant sphere = new Variant("Disappearing Fire", "fire sphere");
        assertEquals(List.of(Kind.TAP, Kind.MODIFIER),
                kinds(KeyHintLines.build(DEFAULT, "a", false, "", disc, null)));
        assertEquals(List.of(Kind.TAP, Kind.SHIFT),
                kinds(KeyHintLines.build(DEFAULT, "a", false, "", null, sphere)));
        List<Line> all = KeyHintLines.build(DEFAULT, "a", true, "b", disc, sphere);
        assertEquals(List.of(Kind.TAP, Kind.HOLD, Kind.MODIFIER, Kind.SHIFT), kinds(all));
        assertEquals("[Left Alt + V] " + D + " Whirling Disc: spinning disc", all.get(2).plain());
        assertEquals("[Left Shift + V] " + D + " Disappearing Fire: fire sphere", all.get(3).plain());
    }

    @Test
    void usesTheBoundKeyNamesNotHardCodedOnes() {
        Keys rebound = new Keys("G", "Right Control", "Z");
        List<Line> lines = KeyHintLines.build(rebound, "x", true, "y",
                new Variant("M", "m"), new Variant("S", "s"));
        assertEquals("[G]", lines.get(0).keys());
        assertEquals("[Hold G]", lines.get(1).keys());
        assertEquals("[Right Control + G]", lines.get(2).keys());
        assertEquals("[Z + G]", lines.get(3).keys());
        for (Line line : lines) {
            assertFalse(line.keys().contains("V"), line.keys());
            assertFalse(line.keys().contains("Alt"), line.keys());
        }
    }

    @Test
    void blankDescriptionsAreLeftOutNeverARawKey() {
        List<Line> lines = KeyHintLines.build(DEFAULT, null, true, "  ",
                new Variant("Blow", null), new Variant("", ""));
        assertEquals("[V] tap", lines.get(0).plain());
        assertEquals("[Hold V]", lines.get(1).plain());
        assertEquals("[Left Alt + V] " + D + " Blow", lines.get(2).plain());
        assertEquals("[Left Shift + V]", lines.get(3).plain());
    }

    @Test
    void variantNameDropsTheFamilyPrefix() {
        assertEquals("Whirling Disc", KeyHintLines.variantName("Fire Blade: Whirling Disc"));
        assertEquals("Wall of Flames", KeyHintLines.variantName("Flame Shield: Wall of Flames"));
        assertEquals("Plain", KeyHintLines.variantName("Plain"));
        assertEquals("", KeyHintLines.variantName(null));
        assertEquals("B", KeyHintLines.variantName(" A: B "));
    }
}
