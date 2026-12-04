package com.avatarbending.primitive;

/** Small text helpers for display strings. Pure: no Minecraft types. */
public final class TextCase {
    private TextCase() {}

    /** The text with its first character upper-cased; null and "" give "". Leading spaces are kept. */
    public static String capitalizeFirst(String s) {
        if (s == null || s.isEmpty()) return "";
        int i = 0;
        while (i < s.length() && s.charAt(i) == ' ') i++;
        if (i == s.length()) return s;
        int cp = s.codePointAt(i);
        int up = Character.toUpperCase(cp);
        if (up == cp) return s;
        return s.substring(0, i) + new String(Character.toChars(up)) + s.substring(i + Character.charCount(cp));
    }
}
