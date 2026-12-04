package com.avatarbending.core.combat.timing;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Checks timing entries against the class ranges of the spec (section 1.1) and reports every value outside them.
 * It never rejects anything: the report is the list of known deviations the element lanes work through.
 */
public final class TimingValidator {
    private TimingValidator() {}

    /** One value outside its class range. {@code range} is human readable, e.g. {@code 3-10}. */
    public record Deviation(String abilityId, AttackClass attackClass, String field, int value, String range) {
        @Override
        public String toString() {
            return abilityId + " (" + attackClass + ") " + field + "=" + value + " outside " + range;
        }
    }

    private record Range(int min, int max) {
        boolean contains(int v) { return v >= min && v <= max; }
        String text() { return min + "-" + max; }
    }

    private static Range windup(AttackClass c) {
        return switch (c) {
            case LIGHT -> new Range(3, 10);
            case HEAVY -> new Range(10, 32);
            case ULTIMATE -> new Range(18, 60);
        };
    }

    private static Range strike(AttackClass c) {
        return c == AttackClass.LIGHT ? new Range(2, 3) : new Range(2, 4);
    }

    private static Range hold(AttackClass c) {
        return switch (c) {
            case LIGHT -> new Range(4, 6);
            // heavy: 4-6 t, or the earth hover of a thrown rock (SPEC 2.3: 10-22 t)
            case HEAVY -> new Range(4, 22);
            case ULTIMATE -> new Range(6, 10);
        };
    }

    /** Light: gap to the next attack 8-13 t. Heavy: about 40 t (30-50). Ultimate: per ability (any). */
    private static Range recovery(AttackClass c) {
        return switch (c) {
            case LIGHT -> new Range(8, 13);
            case HEAVY -> new Range(30, 50);
            case ULTIMATE -> new Range(0, Integer.MAX_VALUE);
        };
    }

    /** The deviations of one entry (empty when it is inside every range). */
    public static List<Deviation> validate(String id, AttackTiming t) {
        List<Deviation> out = new ArrayList<>();
        AttackClass c = t.attackClass();
        check(out, id, c, "windup", t.windup(), windup(c));
        check(out, id, c, "strike", t.strike(), strike(c));
        check(out, id, c, "hold", t.hold(), hold(c));
        check(out, id, c, "recovery", t.recovery(), recovery(c));
        int expectedCancel = switch (c) {
            case LIGHT -> AttackTiming.LIGHT_CANCEL;
            case HEAVY -> t.windup() + t.strike() + t.hold();
            case ULTIMATE -> t.windup() + t.strike() + t.hold() + t.recovery();
        };
        if (t.cancelAfter() != expectedCancel) {
            out.add(new Deviation(id, c, "cancelAfter", t.cancelAfter(), String.valueOf(expectedCancel)));
        }
        return out;
    }

    /** The deviations of a whole table, in table order. */
    public static List<Deviation> report(Map<String, AttackTiming> table) {
        List<Deviation> out = new ArrayList<>();
        table.forEach((id, t) -> out.addAll(validate(id, t)));
        return out;
    }

    private static void check(List<Deviation> out, String id, AttackClass c, String field, int v, Range r) {
        if (!r.contains(v)) {
            out.add(new Deviation(id, c, field, v, r.max() == Integer.MAX_VALUE ? r.min() + "+" : r.text()));
        }
    }
}
