package com.avatarbending.core;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * The ability bar: five slots per element holding family root ids ("" = empty), the active slot,
 * the element whose bar is showing, and the last select sequence number the server processed.
 * Pure (no Minecraft types); persisted by {@link BenderCodec} under {@link BenderCodec#LOADOUT}.
 */
public final class AbilityLoadout {
    public static final int SLOTS = 5;

    private final Map<Element, String[]> slots = new EnumMap<>(Element.class);
    private final Set<Element> custom = EnumSet.noneOf(Element.class);
    private int activeSlot;
    private Element barElement = Element.NONE;
    private int ackSeq;

    public AbilityLoadout() {}

    private String[] row(Element e) {
        return slots.computeIfAbsent(e, k -> emptyRow());
    }

    private static String[] emptyRow() {
        String[] r = new String[SLOTS];
        java.util.Arrays.fill(r, "");
        return r;
    }

    public static boolean validSlot(int slot) { return slot >= 0 && slot < SLOTS; }

    public String get(Element element, int slot) {
        if (element == null || !element.isBender() || !validSlot(slot)) return "";
        String[] r = slots.get(element);
        return r == null ? "" : r[slot];
    }

    /** Writes {@code id} into the slot; an id already in another slot of that element moves (the other becomes ""). */
    public void set(Element element, int slot, String id) {
        if (element == null || !element.isBender() || !validSlot(slot)) return;
        String v = id == null ? "" : id;
        String[] r = row(element);
        if (!v.isEmpty()) {
            for (int i = 0; i < SLOTS; i++) if (i != slot && r[i].equals(v)) r[i] = "";
        }
        r[slot] = v;
    }

    /** Exchanges the contents of two slots of one element. */
    public void swap(Element element, int a, int b) {
        if (element == null || !element.isBender() || !validSlot(a) || !validSlot(b) || a == b) return;
        String[] r = row(element);
        String t = r[a];
        r[a] = r[b];
        r[b] = t;
    }

    public void clear(Element element, int slot) { set(element, slot, ""); }

    public int indexOf(Element element, String id) {
        if (element == null || id == null || id.isEmpty()) return -1;
        String[] r = slots.get(element);
        if (r == null) return -1;
        for (int i = 0; i < SLOTS; i++) if (r[i].equals(id)) return i;
        return -1;
    }

    public boolean isEmpty(Element element) {
        String[] r = slots.get(element);
        if (r == null) return true;
        for (String s : r) if (!s.isEmpty()) return false;
        return true;
    }

    /** The id in the active slot of {@code element}, "" when empty. */
    public String activeId(Element element) { return get(element, activeSlot); }

    public int activeSlot() { return activeSlot; }
    public void setActiveSlot(int slot) { if (validSlot(slot)) activeSlot = slot; }

    /** The explicitly chosen bar element; NONE until set. */
    public Element barElement() { return barElement; }
    public void setBarElement(Element e) { barElement = e == null ? Element.NONE : e; }

    public int ackSeq() { return ackSeq; }
    public void setAckSeq(int seq) { ackSeq = seq; }

    /** True once the player arranged this element's bar by hand: defaults then stop refilling it. */
    public boolean isCustom(Element e) { return custom.contains(e); }
    public void markCustom(Element e) { if (e != null && e.isBender()) custom.add(e); }

    public void reset() {
        slots.clear();
        custom.clear();
        activeSlot = 0;
        barElement = Element.NONE;
        ackSeq = 0;
    }

    public void copyFrom(AbilityLoadout o) {
        reset();
        o.slots.forEach((e, r) -> slots.put(e, r.clone()));
        custom.addAll(o.custom);
        activeSlot = o.activeSlot;
        barElement = o.barElement;
        ackSeq = o.ackSeq;
    }

    public boolean isDefault() {
        if (activeSlot != 0 || barElement != Element.NONE || ackSeq != 0 || !custom.isEmpty()) return false;
        for (Element e : slots.keySet()) if (!isEmpty(e)) return false;
        return true;
    }

    // Persistence: slots per element as one comma-joined string (ids never contain a comma).

    public Map<String, Object> write() {
        Map<String, Object> out = new HashMap<>();
        Map<String, Object> s = new HashMap<>();
        for (Element e : Element.values()) {
            if (!e.isBender() || isEmpty(e)) continue;
            s.put(e.getSerializedName(), String.join(",", slots.get(e)));
        }
        out.put("slots", s);
        out.put("active", activeSlot);
        out.put("bar", barElement.getSerializedName());
        out.put("ack", ackSeq);
        StringBuilder c = new StringBuilder();
        for (Element e : custom) { if (c.length() > 0) c.append(','); c.append(e.getSerializedName()); }
        out.put("custom", c.toString());
        return out;
    }

    /** Tolerant of anything: junk fields fall back to defaults. */
    public void read(Map<?, ?> in) {
        reset();
        if (in == null) return;
        if (in.get("slots") instanceof Map<?, ?> s) {
            for (Map.Entry<?, ?> en : s.entrySet()) {
                Element e = Element.byName(String.valueOf(en.getKey()));
                if (!e.isBender() || !(en.getValue() instanceof String str)) continue;
                String[] parts = str.split(",", -1);
                String[] r = row(e);
                for (int i = 0; i < SLOTS && i < parts.length; i++) {
                    String p = parts[i].trim();
                    if (!p.isEmpty() && indexOf(e, p) < 0) r[i] = p; // never load a duplicate
                }
            }
        }
        if (in.get("active") instanceof Number n && validSlot(n.intValue())) activeSlot = n.intValue();
        if (in.get("bar") instanceof String b) barElement = Element.byName(b);
        if (in.get("ack") instanceof Number n) ackSeq = n.intValue();
        if (in.get("custom") instanceof String c) {
            for (String p : c.split(",")) {
                Element e = Element.byName(p.trim());
                if (e.isBender()) custom.add(e);
            }
        }
    }
}
