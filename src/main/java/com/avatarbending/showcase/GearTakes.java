package com.avatarbending.showcase;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Air gear takes for the recorder (an append-only extension of {@link ShowcaseRoster}, like
 * {@link CreatureTakes}). Pure: no Minecraft types.
 *
 * <p>Ability takes stage a bend; gear takes stage the airbender's non-ability gear: the glider
 * staff in flight ({@code glider}), the arrow tattoos and shaved head on a turntable
 * ({@code tattoo}, {@code tattoo_head}) and the metal fans and closed staff held in hand
 * ({@code items}). The caster is an airbender with tattoos and the shaved head style; the director
 * performs the action through the real input path (use item, sneak, look direction, hotbar keys).
 *
 * <p>Targets: {@code air_gear} (every take), {@code air_glider}, {@code air_tattoo} (both tattoo
 * takes), {@code air_items}, or {@code air_gear:<action>}. As a {@link ShowcaseRoster.Take}: family
 * {@code avatarbending:gear_air}, hold kind = the action, profile {@code gear:<action>}. Output:
 * {@code run/showcase/gear_air/primary_<action>/}.
 */
public final class GearTakes {
    public static final String PREFIX = "gear";
    public static final String FAMILY = "avatarbending:gear_air";
    /** Ticks recorded after the scripted performance ends. */
    public static final int TAIL = 30;

    /**
     * One take's definition.
     *
     * @param ticks  length of the scripted performance
     * @param camera rx, uy, fz, lookRx, lookUy, lookFz, vfov in the staged frame (follow mode: the
     *               camera keeps this offset from the caster once it has moved away from the stage)
     * @param startHeight how many blocks above the arena floor the caster is staged (a platform)
     */
    public record Spec(String action, int ticks, double[] camera, int startHeight) {}

    private static final Map<String, Spec> SPECS = new LinkedHashMap<>();

    private static void add(Spec s) { SPECS.put(s.action(), s); }

    static {
        // Glider: from a raised platform in the arena's corner; the camera is on the side the turn
        // leads away from, and follows the flight.
        add(new Spec("glider", 135, new double[]{-6.5, 6.5, -1.5, 0.0, 0.5, 1.0, 56}, 11));
        add(new Spec("tattoo", 140, new double[]{0.0, 1.6, 4.4, 0.0, 1.0, 0.0, 46}, 0));
        add(new Spec("tattoo_head", 140, new double[]{0.0, 1.85, 2.5, 0.0, 1.65, 0.0, 30}, 0));
        add(new Spec("items", 150, new double[]{2.6, 1.5, 2.0, 0.0, 1.1, 0.0, 40}, 0));
    }

    private GearTakes() {}

    public static boolean isGearTarget(String target) {
        String t = target.trim().toLowerCase(Locale.ROOT);
        return t.equals("air_gear") || t.equals("air_glider") || t.equals("air_tattoo") || t.equals("air_items")
                || t.startsWith("air_gear:");
    }

    public static boolean isGearTake(ShowcaseRoster.Take take) {
        return take.profile() != null && take.profile().startsWith(PREFIX + ":");
    }

    public static java.util.Optional<Spec> spec(ShowcaseRoster.Take take) {
        if (!isGearTake(take)) return java.util.Optional.empty();
        return java.util.Optional.ofNullable(SPECS.get(take.profile().substring(PREFIX.length() + 1)));
    }

    public static List<ShowcaseRoster.Take> build(String target) {
        String t = target.trim().toLowerCase(Locale.ROOT);
        List<ShowcaseRoster.Take> out = new ArrayList<>();
        for (Spec s : SPECS.values()) {
            boolean match = t.equals("air_gear")
                    || t.equals("air_gear:" + s.action())
                    || (t.equals("air_glider") && s.action().equals("glider"))
                    || (t.equals("air_tattoo") && s.action().startsWith("tattoo"))
                    || (t.equals("air_items") && s.action().equals("items"));
            if (match) out.add(take(s));
        }
        return out;
    }

    static ShowcaseRoster.Take take(Spec s) {
        return new ShowcaseRoster.Take(FAMILY, FAMILY + "_" + s.action(), AbilityVariant.PRIMARY, s.action(),
                s.ticks(), PREFIX + ":" + s.action(), Element.AIR);
    }
}
