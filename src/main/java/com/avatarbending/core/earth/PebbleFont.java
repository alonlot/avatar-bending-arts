package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure 3x5 pebble font for <i>earth writing</i> (earth spec #4: "spell a short message in
 * pebbles at range"). Row 0 is the top line of a glyph. Characters outside the table become '?'.
 */
public final class PebbleFont {
    public static final int WIDTH = 3;
    public static final int HEIGHT = 5;
    public static final int SPACING = 1;
    public static final int MAX_CHARS = 12;

    /** Distance between two neighbouring pebble cells, blocks: a letter is about one block wide. */
    public static final double PITCH = 0.32;

    public record Cell(int col, int row) {}

    /**
     * Where a cell lies on the ground, in blocks, relative to the text's anchor: {@code right} along the
     * writer's right hand (centred on the text), {@code forward} away from the writer (the top row, row 0,
     * is the farthest, so the text reads left to right and upright for the writer, and from above).
     */
    public record Offset(double right, double forward) {}

    /** The ground offset of {@code cell} in a text of {@code chars} characters; the top row sits at forward 0. */
    public static Offset offsetOf(Cell cell, int chars) {
        double half = (widthOf(chars) - 1) / 2.0;
        return new Offset((cell.col() - half) * PITCH, -cell.row() * PITCH);
    }

    /** How far the text reaches toward the writer from its anchor, blocks. */
    public static double depth() {
        return (HEIGHT - 1) * PITCH;
    }

    public static int widthOf(int chars) {
        return chars <= 0 ? 0 : chars * (WIDTH + SPACING) - SPACING;
    }

    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    static {
        put('A', ".#.", "#.#", "###", "#.#", "#.#");
        put('B', "##.", "#.#", "##.", "#.#", "##.");
        put('C', ".##", "#..", "#..", "#..", ".##");
        put('D', "##.", "#.#", "#.#", "#.#", "##.");
        put('E', "###", "#..", "##.", "#..", "###");
        put('F', "###", "#..", "##.", "#..", "#..");
        put('G', ".##", "#..", "#.#", "#.#", ".##");
        put('H', "#.#", "#.#", "###", "#.#", "#.#");
        put('I', "###", ".#.", ".#.", ".#.", "###");
        put('J', "..#", "..#", "..#", "#.#", ".#.");
        put('K', "#.#", "#.#", "##.", "#.#", "#.#");
        put('L', "#..", "#..", "#..", "#..", "###");
        put('M', "#.#", "###", "###", "#.#", "#.#");
        put('N', "##.", "#.#", "#.#", "#.#", "#.#");
        put('O', ".#.", "#.#", "#.#", "#.#", ".#.");
        put('P', "##.", "#.#", "##.", "#..", "#..");
        put('Q', ".#.", "#.#", "#.#", "##.", ".##");
        put('R', "##.", "#.#", "##.", "#.#", "#.#");
        put('S', ".##", "#..", ".#.", "..#", "##.");
        put('T', "###", ".#.", ".#.", ".#.", ".#.");
        put('U', "#.#", "#.#", "#.#", "#.#", "###");
        put('V', "#.#", "#.#", "#.#", "#.#", ".#.");
        put('W', "#.#", "#.#", "###", "###", "#.#");
        put('X', "#.#", "#.#", ".#.", "#.#", "#.#");
        put('Y', "#.#", "#.#", ".#.", ".#.", ".#.");
        put('Z', "###", "..#", ".#.", "#..", "###");
        put('0', "###", "#.#", "#.#", "#.#", "###");
        put('1', ".#.", "##.", ".#.", ".#.", "###");
        put('2', "##.", "..#", ".#.", "#..", "###");
        put('3', "##.", "..#", ".#.", "..#", "##.");
        put('4', "#.#", "#.#", "###", "..#", "..#");
        put('5', "###", "#..", "##.", "..#", "##.");
        put('6', ".##", "#..", "###", "#.#", "###");
        put('7', "###", "..#", ".#.", ".#.", ".#.");
        put('8', "###", "#.#", "###", "#.#", "###");
        put('9', "###", "#.#", "###", "..#", "##.");
        put(' ', "...", "...", "...", "...", "...");
        put('!', ".#.", ".#.", ".#.", "...", ".#.");
        put('?', "##.", "..#", ".#.", "...", ".#.");
        put('.', "...", "...", "...", "...", ".#.");
        put('-', "...", "...", "###", "...", "...");
    }

    private PebbleFont() {}

    private static void put(char c, String... rows) {
        GLYPHS.put(c, rows);
    }

    /** Upper-cases, maps unsupported characters to '?', and cuts to {@code maxChars}. */
    public static String sanitize(String raw, int maxChars) {
        if (raw == null) return "";
        String up = raw.toUpperCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < up.length() && sb.length() < Math.max(0, maxChars); i++) {
            char c = up.charAt(i);
            sb.append(GLYPHS.containsKey(c) ? c : '?');
        }
        return sb.toString();
    }

    public static boolean lit(char c, int col, int row) {
        String[] rows = GLYPHS.getOrDefault(Character.toUpperCase(c), GLYPHS.get('?'));
        if (row < 0 || row >= HEIGHT || col < 0 || col >= WIDTH) return false;
        return rows[row].charAt(col) == '#';
    }

    public static int widthOf(String text) {
        int n = text == null ? 0 : text.length();
        return n == 0 ? 0 : n * (WIDTH + SPACING) - SPACING;
    }

    /** Every lit cell of the (already sanitized) text, left to right, top row = 0. */
    public static List<Cell> layout(String text) {
        List<Cell> out = new ArrayList<>();
        if (text == null) return out;
        for (int i = 0; i < text.length(); i++) {
            int x0 = i * (WIDTH + SPACING);
            for (int row = 0; row < HEIGHT; row++) {
                for (int col = 0; col < WIDTH; col++) {
                    if (lit(text.charAt(i), col, row)) out.add(new Cell(x0 + col, row));
                }
            }
        }
        return out;
    }
}
