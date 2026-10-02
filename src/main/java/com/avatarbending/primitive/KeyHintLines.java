package com.avatarbending.primitive;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the lines of the bottom-right key-hint panel for the equipped ability: one line per
 * input that actually exists for the ability's family. Pure: no Minecraft types, so the layout
 * rules are JUnit-testable without a game. The client overlay supplies the real bound key names
 * (so rebinding updates the panel) and the already-translated descriptions, and only draws what
 * this returns.
 *
 * <p>Lines, in order (a line is omitted when its input does nothing for this family):
 * <pre>
 *   [V] tap - what it does
 *   [Hold V] - charged result                (only if the ability uses charge)
 *   [Alt + V] - Variant name: what it does   (only if the family has a MODIFIER variant)
 *   [Shift + V] - Variant name: what it does (only if the family has a SHIFT variant)
 * </pre>
 * A blank description is simply left out (never a raw lang key): {@code [V] tap}.
 */
public final class KeyHintLines {

    public enum Kind { TAP, HOLD, MODIFIER, SHIFT }

    /** One panel row. {@code keys} is the bracketed key label, {@code body} the text after it. */
    public record Line(Kind kind, String keys, String body) {
        /** The whole row as one string, e.g. {@code [V] tap - fireball that flies forward}. */
        public String plain() {
            return body.isEmpty() ? keys : keys + " " + body;
        }
    }

    /** A variant's short display name and its effect description (either may be blank). */
    public record Variant(String name, String effect) {}

    /** The translated names of the three bound keys. */
    public record Keys(String bend, String modifier, String shift) {}

    /** The separator between the key label and its description (an em dash). */
    static final String DASH = "—";

    private KeyHintLines() {}

    /**
     * @param modifier the family's MODIFIER variant, or null when it has none
     * @param shift    the family's SHIFT variant, or null when it has none
     */
    public static List<Line> build(Keys keys, String tapEffect, boolean usesCharge,
                                   String chargedEffect, Variant modifier, Variant shift) {
        List<Line> lines = new ArrayList<>(4);
        String bend = clean(keys.bend());

        String tap = clean(tapEffect);
        lines.add(new Line(Kind.TAP, "[" + bend + "]", tap.isEmpty() ? "tap" : "tap " + DASH + " " + tap));

        if (usesCharge) {
            String charged = clean(chargedEffect);
            lines.add(new Line(Kind.HOLD, "[Hold " + bend + "]", charged.isEmpty() ? "" : DASH + " " + charged));
        }
        if (modifier != null) {
            lines.add(variantLine(Kind.MODIFIER, clean(keys.modifier()), bend, modifier));
        }
        if (shift != null) {
            lines.add(variantLine(Kind.SHIFT, clean(keys.shift()), bend, shift));
        }
        return lines;
    }

    private static Line variantLine(Kind kind, String heldKey, String bend, Variant variant) {
        String name = clean(variant.name());
        String effect = clean(variant.effect());
        String body;
        if (name.isEmpty()) {
            body = effect.isEmpty() ? "" : DASH + " " + effect;
        } else {
            body = DASH + " " + name + (effect.isEmpty() ? "" : ": " + effect);
        }
        return new Line(kind, "[" + heldKey + " + " + bend + "]", body);
    }

    /**
     * A variant's lang name reads {@code "Fire Blade: Whirling Disc"} (family and variant); the
     * panel header already names the family, so only {@code "Whirling Disc"} is shown.
     */
    public static String variantName(String fullName) {
        String name = clean(fullName);
        int colon = name.indexOf(": ");
        return colon >= 0 ? name.substring(colon + 2).strip() : name;
    }

    private static String clean(String s) {
        return s == null ? "" : s.strip();
    }
}
