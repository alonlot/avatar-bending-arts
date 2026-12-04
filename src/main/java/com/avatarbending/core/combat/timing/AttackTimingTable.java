package com.avatarbending.core.combat.timing;

import com.avatarbending.ability.air.AirClips;
import com.avatarbending.ability.air.AirTuning;
import com.avatarbending.ability.fire.FireTimings;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * One {@link AttackTiming} per ability id (all registered ids, unit-tested against the registry). The values are
 * the CURRENT ones: the windup is the strike delay of the ability's release clip (0 in the source rows means no
 * clip or no delay, so the class default is used and the entry is {@code estimated}); strike and hold are class
 * defaults (the code has no such phases yet); recovery is the cooldown, except ultimates, where it is capped at
 * {@link #ULTIMATE_RECOVERY_CAP} because an ultimate locks the caster for windup + strike + hold + recovery.
 * The element lanes tune entries towards the spec ranges; {@link TimingValidator} lists what still deviates.
 *
 * <p>Classification: the ultimates are listed; HEAVY is a cooldown of 40 ticks or more, or a listed big move;
 * everything else is LIGHT. Only offensive abilities are gated (see {@link AttackTiming#gated()}).
 */
public final class AttackTimingTable {
    private AttackTimingTable() {}

    public static final String NAMESPACE = "avatarbending:";
    public static final int ULTIMATE_RECOVERY_CAP = 40;

    private static final Map<String, AttackTiming> TABLE = build();

    /** The entry of an ability id, empty for an id with no entry (never gated). */
    public static Optional<AttackTiming> get(String abilityId) {
        return Optional.ofNullable(TABLE.get(abilityId));
    }

    /** The entry for a gated ability, empty when the id has none or is not gated. */
    public static Optional<AttackTiming> gatedFor(String abilityId) {
        return get(abilityId).filter(AttackTiming::gated);
    }

    public static Map<String, AttackTiming> all() {
        return TABLE;
    }

    private static void add(Map<String, AttackTiming> m, String path, AttackClass cls, int windup, int cooldown,
                            boolean gated) {
        int recovery = cls == AttackClass.ULTIMATE ? Math.min(cooldown, ULTIMATE_RECOVERY_CAP) : cooldown;
        m.put(NAMESPACE + path, AttackTiming.of(cls, windup, recovery, gated));
    }

    /**
     * An earth entry with explicit beats (fight-feel SPEC 2.3): {@code windup} is the knee raise and stomp (the
     * tell), {@code strike} the rock coming out of the ground (1-2 t, 5 at most), {@code hold} the hover; the rock
     * leaves on tick windup + strike + hold. Cancel point per class as everywhere.
     */
    private static void earth(Map<String, AttackTiming> m, String path, AttackClass cls, int windup, int strike,
                              int hold, int recovery, boolean gated) {
        int cancel = cls == AttackClass.LIGHT ? AttackTiming.LIGHT_CANCEL : windup + strike + hold;
        m.put(NAMESPACE + path, new AttackTiming(windup, strike, hold, recovery, cancel, cls, gated, false));
    }

    /**
     * An air row: the windup is the strike tick of the ability's release clip ({@link AirClips#strikeTicks}) and the
     * recovery is its cooldown ({@link AirTuning}), so the clips and the tuning stay the one source of the numbers.
     */
    private static void air(Map<String, AttackTiming> m, String path, AttackClass cls, boolean gated) {
        String id = NAMESPACE + path;
        add(m, path, cls, AirClips.strikeTicks(id), AirTuning.of(id).cooldown(), gated);
    }

    /**
     * A fire row: the windup is the strike tick of the ability's release clip ({@link FireTimings#strikeTicks}) and
     * the recovery is its cooldown ({@link FireTimings#cooldown}), so the clips, the abilities and the table share
     * one source. A row whose effect starts in the cast tick has no strike delay (0 in FireTimings): its windup is
     * the class default and the entry is marked estimated.
     */
    private static void fire(Map<String, AttackTiming> m, String path, AttackClass cls, boolean gated) {
        String id = NAMESPACE + path;
        add(m, path, cls, FireTimings.strikeTicks(id), FireTimings.cooldown(id), gated);
    }

    private static Map<String, AttackTiming> build() {
        Map<String, AttackTiming> m = new LinkedHashMap<>();
        // add(map, id, class, current windup (0 = unknown), cooldown, gated)
        fire(m, "fire_fists", AttackClass.LIGHT, true);
        fire(m, "fire_stream", AttackClass.LIGHT, true);
        fire(m, "fire_stream_track", AttackClass.HEAVY, true);
        fire(m, "fire_stream_pillar", AttackClass.HEAVY, true);
        fire(m, "flame_knives", AttackClass.LIGHT, true);
        fire(m, "flame_knives_blowtorch", AttackClass.LIGHT, true);
        fire(m, "flame_knives_heat_touch", AttackClass.LIGHT, true);
        fire(m, "fire_blade", AttackClass.LIGHT, true);
        fire(m, "fire_blade_disc", AttackClass.HEAVY, true);
        fire(m, "blazing_ring", AttackClass.HEAVY, true);
        fire(m, "blazing_ring_sun_warrior", AttackClass.HEAVY, true);
        fire(m, "fireball_barrage", AttackClass.LIGHT, true);
        fire(m, "fireball_barrage_scatter", AttackClass.HEAVY, true);
        fire(m, "fire_whip", AttackClass.LIGHT, true);
        fire(m, "fire_whip_barrage", AttackClass.HEAVY, true);
        fire(m, "flame_shield", AttackClass.HEAVY, false);
        fire(m, "flame_shield_wall", AttackClass.HEAVY, false);
        fire(m, "flame_shield_sphere", AttackClass.HEAVY, false);
        fire(m, "leg_forms", AttackClass.LIGHT, true);
        fire(m, "leg_forms_dropkick", AttackClass.LIGHT, true);
        fire(m, "leg_forms_fire_bomb", AttackClass.HEAVY, true);
        fire(m, "flame_charge", AttackClass.HEAVY, true);
        fire(m, "flame_charge_recoil", AttackClass.LIGHT, true);
        fire(m, "jet_propulsion", AttackClass.LIGHT, false);
        fire(m, "jet_propulsion_air_walk", AttackClass.HEAVY, false);
        fire(m, "jet_propulsion_wall_run", AttackClass.HEAVY, false);
        fire(m, "fire_breathing", AttackClass.LIGHT, true);
        fire(m, "fire_breathing_wall", AttackClass.HEAVY, true);
        fire(m, "fire_breathing_smoke", AttackClass.HEAVY, false);
        fire(m, "lightning", AttackClass.ULTIMATE, true);
        fire(m, "lightning_redirect", AttackClass.HEAVY, true);
        add(m, "stream_the_water", AttackClass.LIGHT, 13, 10, true);
        add(m, "stream_the_water_freeze", AttackClass.LIGHT, 11, 10, true);
        add(m, "stream_the_water_return", AttackClass.LIGHT, 15, 10, false);
        add(m, "water_bullet", AttackClass.LIGHT, 11, 16, true);
        add(m, "water_bullet_frozen", AttackClass.LIGHT, 10, 20, true);
        add(m, "water_bullet_snowball", AttackClass.LIGHT, 14, 8, true);
        add(m, "water_whip", AttackClass.LIGHT, 13, 14, true);
        add(m, "water_whip_ice", AttackClass.LIGHT, 10, 30, true);
        add(m, "water_whip_kick", AttackClass.LIGHT, 11, 20, true);
        add(m, "water_shield", AttackClass.LIGHT, 9, 20, false);
        add(m, "water_shield_ice_wall", AttackClass.HEAVY, 14, 60, false);
        add(m, "water_shield_sphere", AttackClass.HEAVY, 20, 80, false);
        add(m, "water_spout", AttackClass.HEAVY, 16, 60, false);
        add(m, "water_spout_drill", AttackClass.HEAVY, 11, 60, false);
        add(m, "water_spout_maelstrom", AttackClass.HEAVY, 16, 120, true);
        add(m, "water_rings", AttackClass.LIGHT, 16, 20, true);
        add(m, "water_rings_razor", AttackClass.HEAVY, 10, 60, true);
        add(m, "water_rings_suspend_rain", AttackClass.HEAVY, 24, 200, false);
        add(m, "ice_claws", AttackClass.LIGHT, 10, 10, true);
        add(m, "ice_claws_darts", AttackClass.LIGHT, 11, 24, true);
        add(m, "ice_claws_gauntlet", AttackClass.HEAVY, 12, 100, true);
        add(m, "ice_breath", AttackClass.LIGHT, 11, 30, true);
        add(m, "ice_breath_steam", AttackClass.HEAVY, 12, 80, true);
        add(m, "ice_breath_condense", AttackClass.HEAVY, 16, 60, false);
        add(m, "water_cloak", AttackClass.HEAVY, 10, 60, false);
        add(m, "water_cloak_octopus", AttackClass.HEAVY, 12, 100, false);
        add(m, "water_cloak_ice_spears", AttackClass.HEAVY, 11, 40, true);
        add(m, "ice_spear", AttackClass.LIGHT, 8, 30, true);
        add(m, "ice_spear_discs", AttackClass.HEAVY, 9, 40, true);
        add(m, "ice_spear_anchor", AttackClass.LIGHT, 10, 20, false);
        add(m, "ice_prison", AttackClass.HEAVY, 10, 40, true);
        add(m, "ice_prison_encase", AttackClass.HEAVY, 24, 120, true);
        add(m, "ice_prison_line", AttackClass.HEAVY, 15, 60, true);
        add(m, "ice_sled", AttackClass.HEAVY, 9, 60, false);
        add(m, "ice_sled_ramp", AttackClass.HEAVY, 14, 60, false);
        add(m, "ice_sled_mist_step", AttackClass.HEAVY, 6, 80, false);
        add(m, "phase_change", AttackClass.LIGHT, 16, 20, false);
        add(m, "phase_change_counter", AttackClass.HEAVY, 23, 40, false);
        add(m, "phase_change_tunnel", AttackClass.HEAVY, 13, 40, false);
        add(m, "healing", AttackClass.HEAVY, 12, 40, false);
        add(m, "healing_ally", AttackClass.HEAVY, 12, 60, false);
        add(m, "healing_cleanse", AttackClass.HEAVY, 23, 80, false);
        add(m, "plantbending", AttackClass.HEAVY, 12, 40, false);
        add(m, "plantbending_drain", AttackClass.HEAVY, 18, 60, false);
        add(m, "plantbending_liquids", AttackClass.LIGHT, 12, 20, false);
        add(m, "bloodbending", AttackClass.ULTIMATE, 4, 180, false);
        add(m, "bloodbending_marionette", AttackClass.ULTIMATE, 3, 190, false);
        earth(m, "earth_fists", AttackClass.LIGHT, 6, 2, 4, 10, true);
        add(m, "earth_fists_earth_smash", AttackClass.HEAVY, 7, 20, true);
        add(m, "mire", AttackClass.HEAVY, 5, 60, false);
        add(m, "mire_thick_mud", AttackClass.HEAVY, 9, 60, false);
        add(m, "mire_mudbending", AttackClass.LIGHT, 12, 30, false);
        add(m, "sand_spout", AttackClass.HEAVY, 8, 60, false);
        add(m, "sand_spout_compaction", AttackClass.HEAVY, 11, 40, false);
        add(m, "sand_spout_sail", AttackClass.HEAVY, 6, 40, false);
        add(m, "earth_wall", AttackClass.HEAVY, 8, 40, false);
        earth(m, "earth_wall_rock_shield", AttackClass.LIGHT, 7, 2, 4, 10, false);
        add(m, "earth_wall_earth_shelter", AttackClass.HEAVY, 8, 100, false);
        add(m, "rock_gloves", AttackClass.HEAVY, 9, 40, true);
        add(m, "rock_gloves_rock_shoes", AttackClass.HEAVY, 0, 180, false);
        add(m, "rock_gloves_magnetization", AttackClass.HEAVY, 0, 190, false);
        add(m, "seismic_sense", AttackClass.LIGHT, 0, 10, false);
        add(m, "seismic_sense_truth_seeing", AttackClass.HEAVY, 0, 40, false);
        add(m, "seismic_sense_cavity_probe", AttackClass.HEAVY, 0, 60, false);
        add(m, "dust_cloud", AttackClass.HEAVY, 5, 60, false);
        add(m, "dust_cloud_summon_the_storm", AttackClass.HEAVY, 0, 200, false);
        add(m, "dust_cloud_dust_stepping", AttackClass.HEAVY, 0, 200, false);
        earth(m, "rock_column", AttackClass.LIGHT, 6, 2, 4, 20, true);
        add(m, "rock_column_ground_shift", AttackClass.HEAVY, 8, 40, true);
        add(m, "earth_wave", AttackClass.HEAVY, 6, 80, true);
        earth(m, "earth_wave_outward_surge", AttackClass.HEAVY, 14, 3, 5, 80, true);
        add(m, "earth_wave_earth_elevator", AttackClass.HEAVY, 8, 60, false);
        add(m, "slab_shackles", AttackClass.HEAVY, 7, 60, true);
        add(m, "slab_shackles_slab_shackles", AttackClass.HEAVY, 11, 80, true);
        add(m, "earthquake_stomp", AttackClass.HEAVY, 10, 40, true);
        earth(m, "earthquake_stomp_earth_bomb", AttackClass.HEAVY, 10, 2, 12, 60, true);
        add(m, "earth_gauntlet", AttackClass.LIGHT, 5, 16, true);
        add(m, "earth_gauntlet_earth_etching", AttackClass.LIGHT, 0, 20, false);
        add(m, "earth_gauntlet_earth_writing", AttackClass.HEAVY, 0, 40, false);
        add(m, "metalbending", AttackClass.LIGHT, 11, 20, true);
        add(m, "metalbending_creeping_metal", AttackClass.HEAVY, 14, 60, false);
        add(m, "metalbending_metal_armor", AttackClass.HEAVY, 12, 200, false);
        add(m, "earth_armor", AttackClass.ULTIMATE, 10, 300, false);
        add(m, "earth_armor_earth_tunneling", AttackClass.HEAVY, 0, 200, false);
        add(m, "earth_armor_meteor_fall", AttackClass.HEAVY, 0, 200, true);
        add(m, "lavabending", AttackClass.HEAVY, 18, 60, true);
        add(m, "lavabending_lava_moat", AttackClass.HEAVY, 20, 200, false);
        add(m, "lavabending_cool_to_stone", AttackClass.HEAVY, 12, 60, false);
        air(m, "air_blast", AttackClass.LIGHT, true);
        air(m, "air_blast_kick", AttackClass.LIGHT, true);
        air(m, "air_blast_push", AttackClass.HEAVY, true);
        air(m, "air_ball", AttackClass.LIGHT, true);
        air(m, "air_ball_levitate", AttackClass.LIGHT, false);
        air(m, "air_shield", AttackClass.HEAVY, false);
        air(m, "air_shield_stance", AttackClass.LIGHT, false);
        air(m, "air_shield_cocoon", AttackClass.HEAVY, false);
        air(m, "air_swipe", AttackClass.LIGHT, true);
        air(m, "air_swipe_redirect", AttackClass.LIGHT, true);
        air(m, "air_pull", AttackClass.LIGHT, false);
        air(m, "air_pull_augment", AttackClass.LIGHT, false);
        air(m, "air_pull_gather", AttackClass.HEAVY, false);
        air(m, "wind_run", AttackClass.LIGHT, false);
        air(m, "wind_run_wall", AttackClass.LIGHT, false);
        air(m, "wind_run_water", AttackClass.LIGHT, false);
        air(m, "aircupressure", AttackClass.LIGHT, false);
        air(m, "aircupressure_catch", AttackClass.LIGHT, false);
        air(m, "air_scooter", AttackClass.HEAVY, false);
        air(m, "air_scooter_passenger", AttackClass.HEAVY, false);
        air(m, "air_scooter_wheel", AttackClass.HEAVY, false);
        air(m, "air_spout", AttackClass.HEAVY, false);
        air(m, "air_spout_levitation", AttackClass.HEAVY, false);
        air(m, "air_spout_cloud", AttackClass.HEAVY, false);
        air(m, "air_blades", AttackClass.LIGHT, true);
        air(m, "air_blades_staff", AttackClass.LIGHT, true);
        air(m, "spiritual_projection", AttackClass.ULTIMATE, false);
        air(m, "spiritual_projection_seek", AttackClass.ULTIMATE, false);
        air(m, "yangchen_suffocation", AttackClass.ULTIMATE, true);
        air(m, "air_bomb", AttackClass.HEAVY, true);
        air(m, "air_bomb_shockwave", AttackClass.HEAVY, true);
        air(m, "air_bomb_explosion", AttackClass.ULTIMATE, true);
        fire(m, "combustion", AttackClass.ULTIMATE, true);
        fire(m, "combustion_spark", AttackClass.LIGHT, true);
        air(m, "breath_of_wind", AttackClass.LIGHT, false);
        air(m, "breath_of_wind_amplify", AttackClass.HEAVY, false);
        air(m, "breath_of_wind_twisting", AttackClass.HEAVY, false);
        air(m, "directed_funnel", AttackClass.HEAVY, true);
        air(m, "directed_funnel_aim", AttackClass.LIGHT, false);
        air(m, "directed_funnel_returning", AttackClass.HEAVY, true);
        air(m, "tornado", AttackClass.HEAVY, true);
        air(m, "tornado_ride", AttackClass.HEAVY, false);
        air(m, "tornado_merge", AttackClass.HEAVY, false);
        air(m, "concussive_wake", AttackClass.HEAVY, true);
        air(m, "concussive_wake_wide", AttackClass.HEAVY, true);
        return Collections.unmodifiableMap(m);
    }
}
