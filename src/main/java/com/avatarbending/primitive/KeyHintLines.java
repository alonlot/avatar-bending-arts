package com.avatarbending.primitive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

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

    /** Whether a row can be used right now (see {@link #withStatus}). Cooldown outranks missing chi. */
    public enum State { READY, COOLDOWN, NO_CHI }

    /** The text shown for {@link State#NO_CHI}; the overlay draws it in red. */
    public static final String NO_CHI_TEXT = "not enough chi";

    /**
     * One panel row. {@code keys} is the bracketed key label, {@code body} the text after it;
     * {@code state} and {@code cooldownTicks} say whether the row's ability is usable now.
     */
    public record Line(Kind kind, String keys, String body, State state, int cooldownTicks) {
        public Line(Kind kind, String keys, String body) {
            this(kind, keys, body, State.READY, 0);
        }

        /** The whole row as one string, e.g. {@code [V] tap - fireball that flies forward (1.2s)}. */
        public String plain() {
            String base = body.isEmpty() ? keys : keys + " " + body;
            String status = status();
            return status.isEmpty() ? base : base + " " + status;
        }

        /** The trailing status: "(1.2s)" while recharging, "(not enough chi)" when short of chi, else "". */
        public String status() {
            return switch (state) {
                case COOLDOWN -> "(" + RefusalMessages.seconds(cooldownTicks) + ")";
                case NO_CHI -> "(" + NO_CHI_TEXT + ")";
                case READY -> "";
            };
        }

        Line with(State newState, int ticks) {
            return new Line(kind, keys, body, newState, ticks);
        }
    }

    /** The ability a row casts: its id (the cooldown key) and the chi its cast costs at no charge. */
    public record Cast(String abilityId, float chiCost) {}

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

    /**
     * Marks each row with whether its ability is usable right now. {@code casts} says which ability each
     * row kind casts (a kind missing from the map stays READY); a row whose ability has cooldown left is
     * COOLDOWN (with the ticks), else one whose cost exceeds {@code chi} is NO_CHI, else READY. Never
     * changes which rows exist or their text.
     */
    public static List<Line> withStatus(List<Line> lines, Map<Kind, Cast> casts,
                                        ToIntFunction<String> cooldownTicksOf, float chi) {
        List<Line> out = new ArrayList<>(lines.size());
        for (Line line : lines) {
            Cast cast = casts.get(line.kind());
            if (cast == null) {
                out.add(line);
                continue;
            }
            int left = Math.max(0, cooldownTicksOf.applyAsInt(cast.abilityId()));
            if (left > 0) out.add(line.with(State.COOLDOWN, left));
            else if (chi < cast.chiCost()) out.add(line.with(State.NO_CHI, 0));
            else out.add(line.with(State.READY, 0));
        }
        return out;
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
