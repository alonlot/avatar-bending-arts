package com.avatarbending.showcase;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Creature takes for the recorder (creatures lane, an append-only extension of
 * {@link ShowcaseRoster}). Pure: no Minecraft types.
 *
 * <p>A creature take stages one creature on the arena and records it doing one thing: standing
 * ({@code idle}), walking across the frame ({@code move}), flying a circuit ({@code fly}), being
 * ridden by the recorder's player through the real key mappings ({@code ride}), or a special
 * ({@code attack}, {@code calf}, ...). The camera frames the creature, not the player: the director
 * makes it the camera's subject.
 *
 * <p>Targets: {@code creatures} (every take), {@code creature:<species>} (all its takes),
 * {@code creature:<species>:<action>} (one take). As a {@link ShowcaseRoster.Take}: family
 * {@code avatarbending:creature_<species>}, hold kind = the action, hold ticks = the take's length,
 * profile {@code creature:<species>:<action>}. Output lands in
 * {@code run/showcase/creature_<species>/primary_<action>/}.
 */
public final class CreatureTakes {
    public static final String PREFIX = "creature";

    /** One input segment of a ridden take: keys held and the rider's yaw turn rate (deg/tick). */
    public record Segment(int from, int to, Set<String> keys, float yawRate, float pitch) {}

    /**
     * One take's definition.
     *
     * @param ticks   length of the performance (the director then records {@link #TAIL} more ticks)
     * @param camera  rx, uy, fz, lookRx, lookUy, lookFz, vfov in the subject's staged frame
     * @param ridden  true: the player rides the creature and the director plays {@code script}
     */
    public record Spec(String species, String action, int ticks, double[] camera, boolean ridden,
                       List<Segment> script) {}

    /** Ticks recorded after the performance ends. */
    public static final int TAIL = 20;

    private static final Map<String, Spec> SPECS = new LinkedHashMap<>();

    private static void add(Spec s) { SPECS.put(s.species() + ":" + s.action(), s); }

    private static Segment seg(int from, int to, float yawRate, float pitch, String... keys) {
        return new Segment(from, to, Set.of(keys), yawRate, pitch);
    }

    static {
        // ------------------------------------------------ flying bison (spec 3.1)
        double[] bisonSide = {10.0, 6.5, 6.0, 0.0, 1.4, -1.0, 52};
        double[] bisonWide = {17.0, 6.0, 4.0, 0.0, 3.0, 4.0, 60};
        add(new Spec("flying_bison", "idle", 160, bisonSide, false, List.of()));
        add(new Spec("flying_bison", "calf", 140, new double[]{11.0, 4.5, 4.0, -1.5, 1.0, 2.0, 55}, false, List.of()));
        add(new Spec("flying_bison", "move", 140, bisonWide, false, List.of()));
        add(new Spec("flying_bison", "fly", 320, bisonWide, false, List.of()));
        add(new Spec("flying_bison", "attack", 70, new double[]{10.5, 4.0, -3.0, 0.0, 1.2, -4.0, 60}, false, List.of()));
        add(new Spec("flying_bison", "ride", 300, new double[]{12.0, 5.0, -6.0, 0.0, 2.0, 2.0, 58}, true, List.of(
                seg(15, 60, 0f, -20f, "forward", "jump"),
                seg(60, 190, 0.9f, -4f, "forward"),
                seg(190, 240, 0.5f, 10f, "forward", "descend"),
                seg(240, 300, 0f, 0f, "descend"))));

    }

    static {
        // ------------------------------------------------ the nation mounts (spec 3.4, 3.5, 3.7)
        double[] mountSide = {6.0, 3.2, 6.0, 0.0, 1.2, 0.0, 52};
        double[] mountWide = {9.0, 7.5, 3.0, 0.0, 0.5, 3.0, 60};
        double[] mountRide = {7.0, 3.5, -3.0, 0.0, 1.5, 2.0, 56};
        for (String m : new String[]{"ostrich_horse", "polar_bear_dog", "komodo_rhino"}) {
            add(new Spec(m, "idle", 140, m.equals("komodo_rhino") ? new double[]{-6.0, 1.4, 0.5, 0.0, 0.7, 0.8, 48} : mountSide, false, List.of()));
            add(new Spec(m, "move", 120, mountWide, false, List.of()));
            add(new Spec(m, "ride", 200, mountRide, true, List.of(
                    seg(10, 120, 0.6f, 10f, "forward"),
                    seg(120, 132, 0f, 10f, "forward", "jump"),
                    seg(132, 180, -0.6f, 10f, "forward"))));
        }
        add(new Spec("komodo_rhino", "charge", 100, new double[]{8.0, 3.0, 1.5, 0.0, 0.9, 4.5, 62}, true, List.of(
                seg(10, 56, 0f, 10f, "forward", "sprint"))));
    }

    static {
        // ------------------------------------------------ eel hound (spec 3.6): the stage gets a pool
        add(new Spec("eel_hound", "swim", 160, new double[]{7.0, 4.5, 4.0, 0.0, -0.5, 2.0, 56}, false, List.of()));
        add(new Spec("eel_hound", "idle", 120, new double[]{5.5, 2.5, 4.5, 0.0, 0.6, 0.0, 52}, false, List.of()));
        add(new Spec("eel_hound", "ride", 150, new double[]{8.0, 5.0, 2.0, 0.0, 0.0, 4.0, 60}, true, List.of(
                seg(10, 30, 0f, 0f, "forward"),
                seg(30, 34, 0f, 0f, "forward", "jump"),
                seg(34, 60, 0f, 0f),
                seg(60, 90, 6f, 0f, "forward"),
                seg(90, 112, 0f, 20f, "forward", "descend"),
                seg(112, 140, 0f, -15f, "forward"))));
    }

    static {
        // ------------------------------------------------ pond fauna (spec 3.9, 3.10): the stage gets a pool
        add(new Spec("turtle_duck", "swim", 160, new double[]{4.0, 2.4, 3.0, 0.0, -0.6, 0.5, 50}, false, List.of()));
        add(new Spec("turtle_duck", "idle", 120, new double[]{2.6, 1.2, 2.2, 0.0, 0.3, 0.0, 48}, false, List.of()));
        add(new Spec("koi", "swim", 160, new double[]{0.0, 4.4, 0.95, 0.0, -0.6, 1.0, 44}, false, List.of()));
        // ------------------------------------------------ winged lemur (spec 3.2): a small animal, framed close
        add(new Spec("winged_lemur", "idle", 140, new double[]{1.0, 0.55, 1.3, 0.0, 0.3, 0.0, 38}, false, List.of()));
        add(new Spec("winged_lemur", "move", 150, new double[]{2.6, 2.4, 2.6, 0.0, 0.0, 1.0, 52}, false, List.of()));
        add(new Spec("winged_lemur", "fetch", 240, new double[]{1.6, 2.6, 7.0, -0.6, 0.2, 1.5, 56}, false, List.of()));
        // the subject is the player: the lemur rides as shoulder data, not as an entity
        add(new Spec("winged_lemur", "shoulder", 120, new double[]{-1.5, 1.9, 2.4, -0.25, 1.55, 0.0, 40}, false, List.of()));
    }

    static {
        // ------------------------------------------------ wild creatures (spec 3.8, 3.11)
        add(new Spec("armadillo_lion", "idle", 140, new double[]{3.6, 1.9, 4.2, 0.0, 0.7, 0.3, 50}, false, List.of()));
        add(new Spec("armadillo_lion", "roar_roll", 120, new double[]{5.0, 2.8, -7.5, 3.0, 0.7, 2.0, 52}, false, List.of()));
        add(new Spec("armadillo_lion", "move", 160, new double[]{1.0, 2.6, -6.5, 1.5, 0.6, 2.0, 55}, false, List.of()));
        add(new Spec("hog_monkey", "idle", 140, new double[]{2.3, 1.1, 2.5, 0.0, 0.7, 0.0, 47}, false, List.of()));
        add(new Spec("hog_monkey", "move", 120, new double[]{0.0, 1.0, 3.4, -0.5, 0.45, 0.0, 44}, false, List.of()));
        // the owl takes are staged on a post: the stage's spot is the post top
        add(new Spec("cat_owl", "perch", 160, new double[]{1.3, 0.7, 1.9, 0.0, 0.35, 0.0, 40}, false, List.of()));
        add(new Spec("cat_owl", "sleep", 120, new double[]{1.3, 0.7, 1.9, 0.0, 0.35, 0.0, 40}, false, List.of()));
        add(new Spec("cat_owl", "fly", 240, new double[]{-3.0, 1.6, -2.5, 0.0, 1.0, 1.5, 52}, false, List.of()));
        add(new Spec("cat_owl", "wings", 150, new double[]{0.5, 3.3, 1.6, 0.0, 1.45, 0.2, 50}, false, List.of()));
        // the island-sized turtle (frame of the turtle itself, up from its feet): 3/4 front and low, with a pier and a boat with people in front, the head and the whole island in frame
        add(new Spec("lion_turtle", "idle", 200, new double[]{92.0, 26.0, 106.0, 8.0, 38.0, 30.0, 58}, false, List.of()));
    }

    static {
        // ------------------------------------------------ Tui and La (the water lane's spirit koi): the stage gets a pond
        // high and close, looking down on the pond centre
        add(new Spec("spirit_koi", "circle", 220, new double[]{0.0, 9.0, -1.2, 0.0, -0.5, 0.2, 52}, false, List.of()));
    }

    private CreatureTakes() {}

    /** Render distance (chunks) a take needs, or 0 for the recorder's own setting: the Lion Turtle is filmed from far out. */
    public static int renderDistance(Spec spec) { return spec.species().equals("lion_turtle") ? 14 : 0; }

    public static boolean isCreatureTarget(String target) {
        String t = target.trim().toLowerCase(Locale.ROOT);
        return t.equals("creatures") || t.startsWith(PREFIX + ":");
    }

    public static boolean isCreatureTake(ShowcaseRoster.Take take) {
        return take.profile() != null && take.profile().startsWith(PREFIX + ":");
    }

    /** The definition behind a creature take. */
    public static Optional<Spec> spec(ShowcaseRoster.Take take) {
        if (!isCreatureTake(take)) return Optional.empty();
        return Optional.ofNullable(SPECS.get(take.profile().substring(PREFIX.length() + 1)));
    }

    /** Every species with takes, in order. */
    public static List<String> species() {
        List<String> out = new ArrayList<>();
        for (Spec s : SPECS.values()) if (!out.contains(s.species())) out.add(s.species());
        return out;
    }

    public static List<ShowcaseRoster.Take> build(String target) {
        String t = target.trim().toLowerCase(Locale.ROOT);
        List<ShowcaseRoster.Take> out = new ArrayList<>();
        for (Spec s : SPECS.values()) {
            boolean match = t.equals("creatures")
                    || t.equals(PREFIX + ":" + s.species())
                    || t.equals(PREFIX + ":" + s.species() + ":" + s.action());
            if (match) out.add(take(s));
        }
        return out;
    }

    static ShowcaseRoster.Take take(Spec s) {
        String family = "avatarbending:creature_" + s.species();
        return new ShowcaseRoster.Take(family, family + "_" + s.action(), AbilityVariant.PRIMARY, s.action(),
                s.ticks(), PREFIX + ":" + s.species() + ":" + s.action(), Element.NONE);
    }

    /** The keys held at tick {@code t} of a ridden take's performance. */
    public static Set<String> keysAt(Spec s, int t) {
        for (Segment g : s.script()) if (t >= g.from() && t < g.to()) return g.keys();
        return Set.of();
    }

    /** The active script segment at tick {@code t}, if any. */
    public static Optional<Segment> segmentAt(Spec s, int t) {
        for (Segment g : s.script()) if (t >= g.from() && t < g.to()) return Optional.of(g);
        return Optional.empty();
    }
}
