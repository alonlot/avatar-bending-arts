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

    // ---- cooldown / chi status (withStatus) ----

    private static final Variant DISC = new Variant("Whirling Disc", "spinning disc");
    private static final Variant SPHERE = new Variant("Disappearing Fire", "fire sphere");

    private static List<Line> allLines() {
        return KeyHintLines.build(DEFAULT, "tap fx", true, "charged fx", DISC, SPHERE);
    }

    private static java.util.Map<Kind, KeyHintLines.Cast> casts() {
        var m = new java.util.EnumMap<Kind, KeyHintLines.Cast>(Kind.class);
        m.put(Kind.TAP, new KeyHintLines.Cast("fire_blade", 10f));
        m.put(Kind.HOLD, new KeyHintLines.Cast("fire_blade", 10f));
        m.put(Kind.MODIFIER, new KeyHintLines.Cast("fire_blade_disc", 25f));
        m.put(Kind.SHIFT, new KeyHintLines.Cast("fire_blade_sphere", 40f));
        return m;
    }

    @Test
    void everythingReadyWhenNothingCoolsDownAndChiIsPlentiful() {
        List<Line> out = KeyHintLines.withStatus(allLines(), casts(), id -> 0, 100f);
        for (Line line : out) {
            assertEquals(KeyHintLines.State.READY, line.state(), line.keys());
            assertEquals("", line.status());
        }
        assertEquals(allLines().stream().map(Line::plain).toList(), out.stream().map(Line::plain).toList(),
                "a ready row reads exactly as before");
    }

    @Test
    void aRowWhoseAbilityIsOnCooldownShowsTheSecondsLeft() {
        List<Line> out = KeyHintLines.withStatus(allLines(), casts(),
                id -> id.equals("fire_blade_disc") ? 24 : 0, 100f);
        Line modifier = out.get(2);
        assertEquals(Kind.MODIFIER, modifier.kind());
        assertEquals(KeyHintLines.State.COOLDOWN, modifier.state());
        assertEquals(24, modifier.cooldownTicks());
        assertEquals("(1.2s)", modifier.status());
        assertEquals("[Left Alt + V] " + D + " Whirling Disc: spinning disc (1.2s)", modifier.plain());
        // the other rows are untouched: a cooldown is per ability id, not per panel
        assertEquals(KeyHintLines.State.READY, out.get(0).state());
        assertEquals(KeyHintLines.State.READY, out.get(1).state());
        assertEquals(KeyHintLines.State.READY, out.get(3).state());
    }

    @Test
    void theRootsCooldownGreysTheTapAndHoldRowsTogether() {
        List<Line> out = KeyHintLines.withStatus(allLines(), casts(),
                id -> id.equals("fire_blade") ? 100 : 0, 100f);
        assertEquals(KeyHintLines.State.COOLDOWN, out.get(0).state());
        assertEquals(KeyHintLines.State.COOLDOWN, out.get(1).state());
        assertEquals("(5.0s)", out.get(0).status());
        assertEquals(KeyHintLines.State.READY, out.get(2).state());
    }

    @Test
    void aRowCostingMoreThanTheChiYouHaveIsNoChi() {
        List<Line> out = KeyHintLines.withStatus(allLines(), casts(), id -> 0, 30f);
        assertEquals(KeyHintLines.State.READY, out.get(0).state()); // costs 10
        assertEquals(KeyHintLines.State.READY, out.get(2).state()); // costs 25
        Line shift = out.get(3);                                    // costs 40
        assertEquals(KeyHintLines.State.NO_CHI, shift.state());
        assertEquals("(not enough chi)", shift.status());
        assertEquals("[Left Shift + V] " + D + " Disappearing Fire: fire sphere (not enough chi)", shift.plain());
    }

    @Test
    void exactlyEnoughChiIsStillReady() {
        List<Line> out = KeyHintLines.withStatus(allLines(), casts(), id -> 0, 40f);
        assertEquals(KeyHintLines.State.READY, out.get(3).state());
        assertEquals(KeyHintLines.State.NO_CHI,
                KeyHintLines.withStatus(allLines(), casts(), id -> 0, 39.99f).get(3).state());
    }

    @Test
    void cooldownOutranksMissingChi() {
        List<Line> out = KeyHintLines.withStatus(allLines(), casts(), id -> 20, 0f);
        for (Line line : out) assertEquals(KeyHintLines.State.COOLDOWN, line.state(), line.keys());
    }

    @Test
    void aKindWithNoCastStaysReadyAndNeverCrashes() {
        var only = new java.util.EnumMap<Kind, KeyHintLines.Cast>(Kind.class);
        only.put(Kind.TAP, new KeyHintLines.Cast("fire_blade", 10f));
        List<Line> out = KeyHintLines.withStatus(allLines(), only, id -> 20, 0f);
        assertEquals(KeyHintLines.State.COOLDOWN, out.get(0).state());
        assertEquals(KeyHintLines.State.READY, out.get(1).state());
        assertEquals(allLines().size(), out.size());
    }
}
