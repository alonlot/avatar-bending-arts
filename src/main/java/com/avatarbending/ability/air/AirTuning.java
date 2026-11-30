package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.avatarbending.ability.AbilityVariant.MODIFIER;
import static com.avatarbending.ability.AbilityVariant.PRIMARY;
import static com.avatarbending.ability.AbilityVariant.SHIFT;
import static com.avatarbending.core.MasteryTier.ADEPT;
import static com.avatarbending.core.MasteryTier.MASTER;
import static com.avatarbending.core.MasteryTier.NOVICE;

/**
 * The whole air roster as data (Plan 4B, ruling R4B-TUNING). Pure. One row per registered ability
 * id: its family (the root it hangs off, Plan 1D amendment 4), input slot, required tier, chi cost
 * per uncharged cast ({@code AbilityCaster} bills {@code chi * (1 + charge)} for charged rows),
 * base cooldown (stretched by spiritual awareness, R-SPIRIT), the per-tick chi drain of a channel
 * (0 for a one-shot), whether the cast uses the hold charge, the English name and the Avatar-wiki
 * technique it implements. Spec: docs/superpowers/specs/2026-09-17-air-nomads-design.md section 2.
 *
 * <p>Every number here is CONSTANT: (the air spec gives none). Tiers follow the spec tables, with
 * R-BRACKET-TIER: the six master-bracket techniques are ADEPT so the master seat can teach them before
 * the anointing; the spec's three "(master)" inputs and Yangchen's technique are MASTER.
 *
 * <p>{@code charged} (drift E1): the engine zeroes the charge of an ability whose
 * {@code usesCharge()} is false, so every row whose body reads the charge (every spec "hold", the
 * R4B-HOLD folds, every charge-scaled range/duration) is charged; only bodies that never read it
 * are not. Concussive Wake is not charged: its power is the laps walked (R4B-LAPS).
 */
public final class AirTuning {
    public static final String NS = "avatarbending:";

    public record Entry(String id, String family, AbilityVariant variant, MasteryTier tier,
                        float chi, int cooldown, float drainPerTick, boolean charged,
                        String name, String canon) {
        /** The id without the namespace, e.g. {@code air_blast_kick}. */
        public String path() { return id.substring(NS.length()); }
    }

    private static final boolean C = true;   // charged: the body reads the hold charge
    private static final boolean T = false;  // tap-only: the body never reads it

    public static final List<Entry> ROSTER = List.of(
            // ---- Novice - common scrolls (spec 2, abilities 1-5) ----
            e("air_blast", "air_blast", PRIMARY, NOVICE, 5f, 8, 0f, C, "Air Blast", "air blast; air punch; thundering gust"),
            e("air_blast_kick", "air_blast", MODIFIER, NOVICE, 6f, 12, 0f, C, "Air Blast: Air Kick", "air kick"),
            e("air_blast_push", "air_blast", SHIFT, NOVICE, 4f, 40, 0.35f, C, "Air Blast: Sustained Push", "air blast (sustained push)"),
            e("air_ball", "air_ball", PRIMARY, NOVICE, 7f, 16, 0f, C, "Air Ball", "air ball; fruit pie launch"),
            e("air_ball_levitate", "air_ball", MODIFIER, NOVICE, 8f, 30, 0f, C, "Air Ball: Levitate", "air ball (levitation); fruit pie launch"),
            e("air_shield", "air_shield", PRIMARY, NOVICE, 8f, 40, 0.1f, C, "Air Shield", "air shield; cushion the forceful fist"),
            e("air_shield_stance", "air_shield", MODIFIER, NOVICE, 6f, 60, 0f, T, "Air Shield: Stunning Stance", "stunning stance"),
            e("air_shield_cocoon", "air_shield", SHIFT, MASTER, 15f, 200, 0f, T, "Air Shield: Air Cocoon", "air cocoon"),
            e("air_swipe", "air_swipe", PRIMARY, NOVICE, 6f, 14, 0f, C, "Air Swipe", "air swipe"),
            e("air_swipe_redirect", "air_swipe", MODIFIER, NOVICE, 7f, 30, 0f, T, "Air Swipe: Redirect", "air swipe (redirecting a projectile)"),
            e("air_pull", "air_pull", PRIMARY, NOVICE, 5f, 12, 0f, C, "Air Pull", "air pull / suction"),
            e("air_pull_augment", "air_pull", MODIFIER, NOVICE, 4f, 20, 0f, T, "Air Pull: Augment", "air manipulation (augmenting thrown objects)"),
            e("air_pull_gather", "air_pull", SHIFT, NOVICE, 6f, 40, 0f, C, "Air Pull: Gather", "air pull / suction (several objects)"),
            // ---- Adept - rare scrolls (spec 2, abilities 6-10) ----
            e("wind_run", "wind_run", PRIMARY, ADEPT, 8f, 10, 0.15f, C, "Wind Run", "enhanced speed / wind run; smooth stride; cannonball"),
            e("wind_run_wall", "wind_run", MODIFIER, ADEPT, 8f, 10, 0.2f, C, "Wind Run: Wall Run", "wind run (vertical surfaces)"),
            e("wind_run_water", "wind_run", SHIFT, MASTER, 12f, 20, 0.3f, C, "Wind Run: Water Run", "wind run (across water)"),
            e("air_bomb", "air_bomb", PRIMARY, ADEPT, 10f, 60, 0f, C, "Air Bomb", "air bomb"),
            e("air_bomb_shockwave", "air_bomb", MODIFIER, ADEPT, 14f, 100, 0f, C, "Air Bomb: Shockwave", "shockwave"),
            e("air_bomb_explosion", "air_bomb", SHIFT, MASTER, 20f, 160, 0f, C, "Air Bomb: Explosion of Air", "explosion of air"),
            e("breath_of_wind", "breath_of_wind", PRIMARY, ADEPT, 6f, 30, 0.25f, C, "Breath of Wind", "breath of wind"),
            e("breath_of_wind_amplify", "breath_of_wind", MODIFIER, ADEPT, 4f, 100, 0f, T, "Breath of Wind: Amplify", "breath of wind (amplifying a whistle or wind chimes)"),
            e("breath_of_wind_twisting", "breath_of_wind", SHIFT, ADEPT, 12f, 120, 0f, C, "Breath of Wind: Twisting Wind", "twisting wind"),
            e("directed_funnel", "directed_funnel", PRIMARY, ADEPT, 10f, 100, 0f, C, "Directed Funnel", "directed funnel"),
            e("directed_funnel_aim", "directed_funnel", MODIFIER, ADEPT, 2f, 10, 0f, T, "Directed Funnel: Aim", "directed funnel (steering the mouth)"),
            e("directed_funnel_returning", "directed_funnel", SHIFT, ADEPT, 14f, 160, 0f, C, "Directed Funnel: Returning Wind", "returning wind"),
            e("aircupressure", "aircupressure", PRIMARY, ADEPT, 6f, 20, 0f, C, "Aircupressure", "aircupressure (Tagah)"),
            e("aircupressure_catch", "aircupressure", MODIFIER, ADEPT, 3f, 30, 0f, T, "Aircupressure: Catch", "aircupressure (catching and redirecting a bullet, the canon counter)"),
            // ---- Master bracket techniques (spec 2, abilities 11-16; ADEPT per R-BRACKET-TIER) ----
            e("air_scooter", "air_scooter", PRIMARY, ADEPT, 10f, 60, 0.2f, C, "Air Scooter", "air scooter"),
            e("air_scooter_passenger", "air_scooter", MODIFIER, ADEPT, 14f, 100, 0.3f, C, "Air Scooter: Passenger", "air scooter (carrying a passenger)"),
            e("air_scooter_wheel", "air_scooter", SHIFT, ADEPT, 16f, 120, 0.35f, C, "Air Scooter: Air Wheel", "air wheel (Tenzin)"),
            e("air_spout", "air_spout", PRIMARY, ADEPT, 12f, 100, 0.3f, C, "Air Spout", "air spout"),
            e("air_spout_levitation", "air_spout", MODIFIER, ADEPT, 12f, 100, 0.3f, C, "Air Spout: Levitation", "levitation (cloud board)"),
            e("air_spout_cloud", "air_spout", SHIFT, ADEPT, 16f, 300, 0f, T, "Air Spout: Cloudbending", "cloudbending / cloud manipulation"),
            e("tornado", "tornado", PRIMARY, ADEPT, 18f, 160, 0f, C, "Tornado", "tornado (ranged); air vortex (held)"),
            e("tornado_ride", "tornado", MODIFIER, ADEPT, 16f, 160, 0.4f, C, "Tornado: Ride", "tornado (riding it, Wulong Forest)"),
            e("tornado_merge", "tornado", SHIFT, ADEPT, 24f, 240, 0f, C, "Tornado: Hurricane", "hurricanes (merged tornado)"),
            e("air_blades", "air_blades", PRIMARY, ADEPT, 9f, 24, 0f, C, "Air Blades", "air blades"),
            e("air_blades_staff", "air_blades", MODIFIER, ADEPT, 10f, 24, 0f, C, "Air Blades: Staff Crescent", "air blades (staff crescent)"),
            e("concussive_wake", "concussive_wake", PRIMARY, ADEPT, 14f, 80, 0f, T, "Concussive Wake", "concussive wake"),
            e("concussive_wake_wide", "concussive_wake", MODIFIER, ADEPT, 14f, 80, 0f, T, "Concussive Wake: Wide Wake", "concussive wake (shorter, wider)"),
            e("spiritual_projection", "spiritual_projection", PRIMARY, ADEPT, 20f, 400, 0.2f, C, "Spiritual Projection", "spiritual projection (Mangal, Jinora)"),
            e("spiritual_projection_seek", "spiritual_projection", MODIFIER, ADEPT, 24f, 400, 0.2f, C, "Spiritual Projection: Seek", "spiritual projection (seeking a bond)"),
            // ---- Spec open item, ruled R-SUFFOCATE: Yangchen's non-lethal version only ----
            e("yangchen_suffocation", "yangchen_suffocation", PRIMARY, MASTER, 25f, 600, 0.4f, C, "Yangchen's Suffocation", "suffocation (Yangchen's non-lethal use)"));

    /**
     * Techniques that are NOT an attack (movement, defence, utility, the spirit): casting them keeps
     * an airbender "passive" (4A AirCombat; Air spec lines 97/102). Every other row can harm or
     * hinder a creature, so its cast calls {@code AirCombat.markAttacked} (via AirTechnique).
     */
    public static final Set<String> NON_OFFENSIVE = Set.of(
            NS + "air_ball_levitate", NS + "air_shield", NS + "air_shield_cocoon", NS + "aircupressure_catch",
            NS + "wind_run", NS + "wind_run_wall", NS + "wind_run_water", NS + "breath_of_wind_amplify",
            NS + "air_scooter", NS + "air_scooter_passenger", NS + "air_scooter_wheel",
            NS + "air_spout", NS + "air_spout_levitation", NS + "air_spout_cloud", NS + "tornado_ride",
            NS + "spiritual_projection", NS + "spiritual_projection_seek");

    /** True when casting {@code id} counts as attacking (ends the passive state). */
    public static boolean offensive(String id) {
        of(id);
        return !NON_OFFENSIVE.contains(id);
    }

    private static final Map<String, Entry> BY_ID = new LinkedHashMap<>();
    static {
        for (Entry e : ROSTER) BY_ID.put(e.id(), e);
    }

    private AirTuning() {}

    public static Entry of(String id) {
        Entry e = BY_ID.get(id);
        if (e == null) throw new IllegalArgumentException("not an air technique: " + id);
        return e;
    }

    /** Family roots in roster (= spec) order. */
    public static List<Entry> roots() {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ROSTER) if (e.variant() == PRIMARY) out.add(e);
        return Collections.unmodifiableList(out);
    }

    private static Entry e(String path, String familyPath, AbilityVariant variant, MasteryTier tier,
                           float chi, int cooldown, float drain, boolean charged, String name, String canon) {
        return new Entry(NS + path, NS + familyPath, variant, tier, chi, cooldown, drain, charged, name, canon);
    }
}
