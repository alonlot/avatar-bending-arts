package com.avatarbending.core.sound;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The air sound cue table (ruling R-SOUND-4B, drift S1): every generated air cue, which ability
 * beats play it, and the vanilla fallback heard while a cue has no generated file yet. Pure.
 *
 * <p>Rows mirror {@code build_scripts/air/generate_air_sounds.py} {@code ABILITY_CUES} (names
 * {@code <family>_<beat>} or a shared name such as {@code air_impact_gust}; the generator's manifest
 * {@code air_sounds_manifest.json} is the test oracle, {@code AirSoundAssetsTest}). Each row is
 * registered as the sound event {@code avatarbending:air.<name>} ({@code registry/AirSounds}) and
 * mapped in {@code sounds.json} to {@code sounds/air/<name>.ogg}. Later tasks add a cue by adding
 * one row here and one entry in the generator: registration is driven by this table.
 *
 * <p>Lookup ({@link #beatCue}): the cues whose row lists the ability for that beat; when several do,
 * the one named after the ability itself ({@code air_blast_kick_release} over the shared
 * {@code air_blast_release}); when none does, the same lookup for the family root; else nothing,
 * and the caller plays {@link #fallback} so no air beat is silent.
 */
public final class AirCueTable {
    public static final String NS = "avatarbending";
    /** Sound event path prefix: {@code avatarbending:air.<name>}. */
    public static final String EVENT_PREFIX = "air.";

    /** An ability beat. {@link #NAMED} cues (the glider's) are played by name only. */
    public enum Beat { WINDUP, RELEASE, IMPACT, LOOP, PULSE, NAMED }

    /** One generated cue: its name, beat and the ability paths (no namespace) that use it. */
    public record Row(String name, Beat beat, List<String> abilities) {
        public Row {
            abilities = List.copyOf(abilities);
        }

        public String eventId() { return NS + ":" + EVENT_PREFIX + name; }

        public boolean loop() { return beat == Beat.LOOP; }
    }

    private static final Beat WINDUP = Beat.WINDUP;
    private static final Beat RELEASE = Beat.RELEASE;
    private static final Beat IMPACT = Beat.IMPACT;
    private static final Beat LOOP = Beat.LOOP;
    private static final Beat PULSE = Beat.PULSE;
    private static final Beat NAMED = Beat.NAMED;

    /** Every air cue, in manifest (name) order. A "start" cue is the RELEASE beat of a channel. */
    public static final List<Row> ROWS = List.of(
            row("air_ball_flight_loop", LOOP, "air_ball", "air_ball_levitate"),
            row("air_ball_form", WINDUP, "air_ball", "air_ball_levitate"),
            row("air_ball_impact", IMPACT, "air_ball"),
            row("air_blades_impact", IMPACT, "air_blades", "air_blades_staff"),
            row("air_blades_release", RELEASE, "air_blades", "air_blades_staff"),
            row("air_blast_kick_release", RELEASE, "air_blast_kick"),
            row("air_blast_push_start", RELEASE, "air_blast_push"),
            row("air_blast_release", RELEASE, "air_blast", "air_blast_kick"),
            row("air_bomb_explosion_release", RELEASE, "air_bomb_explosion"),
            row("air_bomb_impact", IMPACT, "air_bomb", "air_bomb_shockwave"),
            row("air_bomb_windup", WINDUP, "air_bomb", "air_bomb_shockwave", "air_bomb_explosion"),
            row("air_channel_loop", LOOP, "air_blast_push", "breath_of_wind", "air_shield", "yangchen_suffocation"),
            row("air_impact_gust", IMPACT, "air_blast", "air_ball", "air_pull", "air_swipe", "breath_of_wind"),
            row("air_pull_gather_release", RELEASE, "air_pull_gather"),
            row("air_pull_release", RELEASE, "air_pull", "air_pull_augment", "air_pull_gather"),
            row("air_scooter_loop", LOOP, "air_scooter", "air_scooter_passenger", "air_scooter_wheel"),
            row("air_scooter_start", RELEASE, "air_scooter", "air_scooter_passenger", "air_scooter_wheel"),
            row("air_shield_cocoon_release", RELEASE, "air_shield_cocoon"),
            row("air_shield_deflect", IMPACT, "air_shield", "air_shield_cocoon"),
            row("air_shield_raise", RELEASE, "air_shield"),
            row("air_shield_stance_release", RELEASE, "air_shield_stance"),
            row("air_spout_cloud_release", RELEASE, "air_spout_cloud"),
            row("air_spout_loop", LOOP, "air_spout", "air_spout_levitation"),
            row("air_spout_start", RELEASE, "air_spout", "air_spout_levitation"),
            row("air_swipe_redirect_release", RELEASE, "air_swipe_redirect"),
            row("air_swipe_release", RELEASE, "air_swipe"),
            row("air_windup_gather", WINDUP, "air_blast", "air_ball", "air_swipe", "air_pull", "air_bomb", "air_blades"),
            row("aircupressure_impact", IMPACT, "aircupressure", "aircupressure_catch"),
            row("aircupressure_release", RELEASE, "aircupressure"),
            row("breath_of_wind_amplify_release", RELEASE, "breath_of_wind_amplify"),
            row("breath_of_wind_release", RELEASE, "breath_of_wind"),
            row("breath_of_wind_twisting_release", RELEASE, "breath_of_wind_twisting"),
            row("concussive_wake_pulse", PULSE, "concussive_wake", "concussive_wake_wide"),
            row("concussive_wake_release", RELEASE, "concussive_wake", "concussive_wake_wide"),
            row("directed_funnel_loop", LOOP, "directed_funnel", "directed_funnel_aim"),
            row("directed_funnel_returning_release", RELEASE, "directed_funnel_returning"),
            row("glider_flight_loop", LOOP, "glider"),
            row("glider_snap_close", NAMED, "glider"),
            row("glider_snap_open", NAMED, "glider"),
            row("spiritual_projection_loop", LOOP, "spiritual_projection", "spiritual_projection_seek"),
            row("spiritual_projection_release", RELEASE, "spiritual_projection", "spiritual_projection_seek"),
            row("tornado_loop", LOOP, "tornado", "tornado_ride", "tornado_merge"),
            row("tornado_merge_release", RELEASE, "tornado_merge"),
            row("tornado_windup", WINDUP, "tornado", "tornado_ride", "tornado_merge"),
            row("wind_run_loop", LOOP, "wind_run", "wind_run_wall", "wind_run_water"),
            row("wind_run_start", RELEASE, "wind_run", "wind_run_wall", "wind_run_water"),
            row("world_air_door_open", NAMED, "DOOR_OPEN"),
            row("world_airball_goal", NAMED, "AIRBALL_GOAL"),
            row("world_anointing_chimes", NAMED, "ANOINTING"),
            row("world_chimes_ring", NAMED, "CHIMES"),
            row("world_gate_panels_spin_loop", LOOP, "GATE_SPIN"),
            row("world_gates_awakening", NAMED, "AWAKENING"),
            row("world_wind_hallway_loop", LOOP, "WIND_HALLWAY"),
            row("world_zephyr_yard_hum", LOOP, "ZEPHYR_HUM"),
            row("yangchen_suffocation_release", RELEASE, "yangchen_suffocation"));

    /**
     * Cues registered and looked up but with no generated file yet: they play their beat's
     * {@link #fallback} instead of the custom event. Empty while every row has its OGG;
     * {@code AirSoundAssetsTest} fails if a row has neither a file nor a place here, or both.
     */
    public static final Set<String> FALLBACK_ONLY = Set.of();

    public static final String GLIDER_FLIGHT_LOOP = "glider_flight_loop";
    public static final String GLIDER_SNAP_OPEN = "glider_snap_open";
    public static final String GLIDER_SNAP_CLOSE = "glider_snap_close";

    private static final Map<String, Row> BY_NAME = new LinkedHashMap<>();
    static {
        for (Row r : ROWS) {
            if (BY_NAME.put(r.name(), r) != null) throw new IllegalStateException("duplicate air cue " + r.name());
        }
    }

    private AirCueTable() {}

    private static Row row(String name, Beat beat, String... abilities) {
        return new Row(name, beat, List.of(abilities));
    }

    public static List<String> names() {
        return Collections.unmodifiableList(new ArrayList<>(BY_NAME.keySet()));
    }

    public static Optional<Row> row(String name) { return Optional.ofNullable(BY_NAME.get(name)); }

    /**
     * The cue to play for {@code name}: the generated event, or the beat's vanilla fallback while
     * the cue is {@link #FALLBACK_ONLY}. Empty for an unknown name.
     */
    public static Optional<SoundCue> cue(String name) {
        Row r = BY_NAME.get(name);
        if (r == null) return Optional.empty();
        if (FALLBACK_ONLY.contains(name)) return Optional.of(new SoundCue(name, fallback(r.beat()).layers()));
        return Optional.of(new SoundCue(name, List.of(new SoundLayer(r.eventId(), 1f, 1f, 0))));
    }

    /**
     * The cue name for {@code beat} of {@code abilityPath}, falling back to its family root
     * {@code familyPath} (paths, no namespace; a namespaced id is accepted and stripped).
     */
    public static Optional<String> beatCue(String abilityPath, String familyPath, Beat beat) {
        Optional<String> own = candidates(strip(abilityPath), beat);
        if (own.isPresent() || familyPath == null) return own;
        return candidates(strip(familyPath), beat);
    }

    /** Every cue a row lists for {@code path} and {@code beat}, before the own-name preference (tests). */
    public static List<String> listedFor(String path, Beat beat) {
        List<String> out = new ArrayList<>();
        for (Row r : ROWS) if (r.beat() == beat && r.abilities().contains(path)) out.add(r.name());
        return out;
    }

    /** The rows left after the own-name preference; more than one is an ambiguous table (a test fails). */
    public static List<String> preferredFor(String path, Beat beat) {
        List<String> listed = listedFor(path, beat);
        if (listed.size() <= 1) return listed;
        List<String> own = new ArrayList<>();
        for (String n : listed) if (n.startsWith(path + "_")) own.add(n);
        return own.isEmpty() ? listed : own;
    }

    private static Optional<String> candidates(String path, Beat beat) {
        List<String> preferred = preferredFor(path, beat);
        return preferred.isEmpty() ? Optional.empty() : Optional.of(preferred.get(0));
    }

    /**
     * The vanilla stand-in for a beat (no generated cue, or a cue still {@link #FALLBACK_ONLY}):
     * wing-beat and sweep whooshes, so an air technique is never silent.
     */
    public static SoundCue fallback(Beat beat) {
        return switch (beat) {
            case WINDUP -> new SoundCue("fallback_windup", List.of(
                    new SoundLayer("minecraft:entity.phantom.flap", 0.6f, 1.5f, 0)));
            case RELEASE -> new SoundCue("fallback_release", List.of(
                    new SoundLayer("minecraft:entity.ender_dragon.flap", 0.5f, 1.6f, 0),
                    new SoundLayer("minecraft:entity.player.attack.sweep", 0.4f, 1.3f, 0)));
            case IMPACT -> new SoundCue("fallback_impact", List.of(
                    new SoundLayer("minecraft:entity.player.attack.knockback", 0.7f, 1.2f, 0)));
            case LOOP -> new SoundCue("fallback_loop", List.of(
                    new SoundLayer("minecraft:item.elytra.flying", 0.3f, 1.4f, 0)));
            case PULSE, NAMED -> new SoundCue("fallback_pulse", List.of(
                    new SoundLayer("minecraft:entity.phantom.flap", 0.5f, 1.0f, 0)));
        };
    }

    private static String strip(String idOrPath) {
        int colon = idOrPath.indexOf(':');
        return colon < 0 ? idOrPath : idOrPath.substring(colon + 1);
    }
}
