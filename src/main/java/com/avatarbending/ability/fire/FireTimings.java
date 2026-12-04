package com.avatarbending.ability.fire;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The fire timing numbers of the fight-feel pass (spec 2.1) in one place; the abilities read them from here.
 * The shared timing table of the combat core ({@code AttackTimingTable}) reads {@link #strikeTicks} and
 * {@link #cooldown} of every fire id from here, and each ability's {@code cooldownTicks()} and strike constants read
 * the same numbers, so the clips, the abilities and the table cannot drift.
 * Clip lengths are keyed in the generators (build_scripts/fire_anim/families) and mirrored by these constants.
 */
public final class FireTimings {
    private FireTimings() {}

    /** Fire fist tap: seconds from the release to full extension (3 ticks); the fireball spawns then. */
    public static final float FIRE_FISTS_STRIKE_SECONDS = 0.15f;
    /** Fire fist tap release clip length (was 1.2 s). */
    public static final float FIRE_FISTS_RELEASE_SECONDS = 0.5f;
    /** Charged double-palm blast: seconds from the release to both palms out (4 ticks, was 8). */
    public static final float FIRE_FISTS_CHARGED_STRIKE_SECONDS = 0.2f;
    /** Charged release clip length (was 1.5 s). */
    public static final float FIRE_FISTS_CHARGED_RELEASE_SECONDS = 1.0f;
    /** Fire fist tap speed, blocks per tick (was 1.2): 12 blocks in 8 ticks. */
    public static final double FIRE_FISTS_TAP_SPEED = 1.5;
    /** A full charge flies at this fraction of the tap speed (was 0.6). */
    public static final double FIRE_FISTS_CHARGED_SPEED_FACTOR = 0.8;

    /** Lightning: seconds from the release to the point; the bolt leaves then (4 ticks, was 8). */
    public static final float LIGHTNING_STRIKE_SECONDS = 0.2f;
    /** Fire stream: seconds from the release to full extension; the jet is out then (4 ticks, was 8). */
    public static final float FIRE_STREAM_STRIKE_SECONDS = 0.2f;

    /** Light fire release clips end within this many seconds (whip was 1.6, somersault 1.1). */
    public static final float LIGHT_RELEASE_MAX_SECONDS = 0.95f;

    /** Leg forms root cooldown in ticks: one kick every 13-15 ticks (was 25). */
    public static final int LEG_KICK_COOLDOWN_TICKS = 14;
    /** Grounded kick forward step, initial blocks per tick: about 0.7 block carried. */
    public static final double LEG_KICK_STEP_SPEED = 0.32;

    /** Kick wave and crescent speed, blocks per tick (were 1.2). */
    public static final double SHEET_SPEED = 1.5;
    /** Fire stream tracking missile speed, blocks per tick (was 1.2). */
    public static final double TRACK_SPEED = 1.5;

    // Strike beats (seconds from the release to the blow) of the release clips, one per fire id that has one.
    public static final float FIRE_STREAM_PILLAR_STRIKE_SECONDS = 0.25f;
    public static final float FLAME_KNIVES_STRIKE_SECONDS = 0.1f;
    public static final float FIRE_BLADE_STRIKE_SECONDS = 0.35f;
    public static final float FIRE_BLADE_DISC_STRIKE_SECONDS = 0.35f;
    public static final float BLAZING_RING_STRIKE_SECONDS = 0.45f;
    public static final float BLAZING_RING_SUN_STRIKE_SECONDS = 0.3f;
    /** Flame knives blowtorch: the arm is straight down the beam at 0.1 s (flame_knives_blowtorch_release). */
    public static final float FLAME_KNIVES_BLOWTORCH_STRIKE_SECONDS = 0.1f;
    /** Flame knives heat touch: the palm is pressed on the object at 0.15 s. */
    public static final float FLAME_KNIVES_HEAT_TOUCH_STRIKE_SECONDS = 0.15f;
    /** Flame charge: the crouch opens into the arrow dash pose at 0.1 s; recoil: both palms blast at 0.1 s. */
    public static final float FLAME_CHARGE_STRIKE_SECONDS = 0.1f;
    public static final float FLAME_CHARGE_RECOIL_STRIKE_SECONDS = 0.1f;
    /** Jet propulsion: the take-off spring is out at 0.15 s; the air walk and wall run take their first stride at 0.1 s. */
    public static final float JET_PROPULSION_STRIKE_SECONDS = 0.15f;
    public static final float JET_PROPULSION_AIR_WALK_STRIKE_SECONDS = 0.1f;
    public static final float JET_PROPULSION_WALL_RUN_STRIKE_SECONDS = 0.1f;
    /** Fire breathing (cone, wall of breath, smoke puff): the exhale lunge peaks 2 ticks into the release clip. */
    public static final float FIRE_BREATHING_STRIKE_SECONDS = 0.1f;
    public static final float FIRE_BREATHING_WALL_STRIKE_SECONDS = 0.1f;
    public static final float FIRE_BREATHING_SMOKE_STRIKE_SECONDS = 0.1f;
    /** Fireball barrage scatter: the cock-back before the first fan, in ticks (6). */
    public static final int FIREBALL_SCATTER_STRIKE_TICKS = 6;
    public static final float FIRE_WHIP_STRIKE_SECONDS = 0.4f;
    public static final float FIRE_WHIP_BARRAGE_STRIKE_SECONDS = 0.3f;
    public static final float FLAME_SHIELD_WALL_STRIKE_SECONDS = 0.3f;
    public static final float LEG_FORMS_STRIKE_SECONDS = 0.2f;
    public static final float LEG_FORMS_DROPKICK_STRIKE_SECONDS = 0.15f;
    public static final float LEG_FORMS_FIRE_BOMB_STRIKE_SECONDS = 0.5f;
    /** Combustion and its spark: seconds from the release to the head snap; the blast leaves then. */
    public static final float COMBUSTION_STRIKE_SECONDS = 0.15f;

    /** One fire table row: the windup (strike tick of the release clip, 0 = none) and the cooldown, in ticks. */
    public record Row(int strikeTicks, int cooldown) {
        /** No strike delay in the code (the effect starts in the cast tick): the table falls back to a class default. */
        public boolean estimated() {
            return strikeTicks <= 0;
        }
    }

    private static int ticks(float seconds) {
        return Math.round(seconds * 20f);
    }

    private static final Map<String, Row> ROSTER = roster();

    private static Map<String, Row> roster() {
        Map<String, Row> m = new LinkedHashMap<>();
        // id, strike seconds of the release clip (0: the effect starts in the cast tick), cooldown ticks
        put(m, "fire_fists", FIRE_FISTS_STRIKE_SECONDS, 8);
        put(m, "fire_stream", FIRE_STREAM_STRIKE_SECONDS, 15);
        put(m, "fire_stream_track", FIRE_STREAM_STRIKE_SECONDS, 30);
        put(m, "fire_stream_pillar", FIRE_STREAM_PILLAR_STRIKE_SECONDS, 45);
        put(m, "flame_knives", FLAME_KNIVES_STRIKE_SECONDS, 6);
        put(m, "flame_knives_blowtorch", FLAME_KNIVES_BLOWTORCH_STRIKE_SECONDS, 20);
        put(m, "flame_knives_heat_touch", FLAME_KNIVES_HEAT_TOUCH_STRIKE_SECONDS, 10);
        put(m, "fire_blade", FIRE_BLADE_STRIKE_SECONDS, 15);
        put(m, "fire_blade_disc", FIRE_BLADE_DISC_STRIKE_SECONDS, 35);
        put(m, "blazing_ring", BLAZING_RING_STRIKE_SECONDS, 30);
        put(m, "blazing_ring_sun_warrior", BLAZING_RING_SUN_STRIKE_SECONDS, 60);
        // Still estimated (no strike delay in the code), each for a reason:
        // fireball_barrage: the dart leaves in the cast tick by design; the clip arm reaches full extension 2 ticks later.
        put(m, "fireball_barrage", 0f, 25);
        m.put(PREFIX + "fireball_barrage_scatter", new Row(FIREBALL_SCATTER_STRIKE_TICKS, 35));
        put(m, "fire_whip", FIRE_WHIP_STRIKE_SECONDS, 20);
        put(m, "fire_whip_barrage", FIRE_WHIP_BARRAGE_STRIKE_SECONDS, 45);
        // flame_shield: a held guard that is up from the cast; its clip is a 6 s guard hold with no strike beat.
        put(m, "flame_shield", 0f, 40);
        put(m, "flame_shield_wall", FLAME_SHIELD_WALL_STRIKE_SECONDS, 60);
        // flame_shield_sphere: the clip closes the circle at 0.7 s but the sphere (defence) is up in the cast tick.
        put(m, "flame_shield_sphere", 0f, 100);
        put(m, "leg_forms", LEG_FORMS_STRIKE_SECONDS, LEG_KICK_COOLDOWN_TICKS);
        put(m, "leg_forms_dropkick", LEG_FORMS_DROPKICK_STRIKE_SECONDS, 20);
        put(m, "leg_forms_fire_bomb", LEG_FORMS_FIRE_BOMB_STRIKE_SECONDS, 45);
        put(m, "flame_charge", FLAME_CHARGE_STRIKE_SECONDS, 40);
        put(m, "flame_charge_recoil", FLAME_CHARGE_RECOIL_STRIKE_SECONDS, 30);
        put(m, "jet_propulsion", JET_PROPULSION_STRIKE_SECONDS, 30);
        put(m, "jet_propulsion_air_walk", JET_PROPULSION_AIR_WALK_STRIKE_SECONDS, 60);
        put(m, "jet_propulsion_wall_run", JET_PROPULSION_WALL_RUN_STRIKE_SECONDS, 40);
        put(m, "fire_breathing", FIRE_BREATHING_STRIKE_SECONDS, 30);
        put(m, "fire_breathing_wall", FIRE_BREATHING_WALL_STRIKE_SECONDS, 50);
        put(m, "fire_breathing_smoke", FIRE_BREATHING_SMOKE_STRIKE_SECONDS, 70);
        put(m, "lightning", LIGHTNING_STRIKE_SECONDS, 200);
        // lightning_redirect: a catch window that opens in the cast tick; the arm reaches the catch pose 0.25 s later.
        put(m, "lightning_redirect", 0f, 120);
        put(m, "combustion", COMBUSTION_STRIKE_SECONDS, 160);
        put(m, "combustion_spark", COMBUSTION_STRIKE_SECONDS, 30);
        return Collections.unmodifiableMap(m);
    }

    private static final String PREFIX = "avatarbending:";

    private static void put(Map<String, Row> m, String path, float strikeSeconds, int cooldown) {
        m.put(PREFIX + path, new Row(ticks(strikeSeconds), cooldown));
    }

    /** Every fire id of the table with its row, in table order. */
    public static Map<String, Row> rows() {
        return ROSTER;
    }

    /** The windup of a fire id: the strike tick of its release clip (0: no delay, the effect starts in the cast tick). */
    public static int strikeTicks(String abilityId) {
        return row(abilityId).strikeTicks();
    }

    /** The cooldown of a fire id in ticks. */
    public static int cooldown(String abilityId) {
        return row(abilityId).cooldown();
    }

    /** Whether the windup of a fire id is not a measured clip strike (the table then uses a class default). */
    public static boolean estimated(String abilityId) {
        return row(abilityId).estimated();
    }

    private static Row row(String abilityId) {
        Row r = ROSTER.get(abilityId);
        if (r == null) throw new IllegalArgumentException("no fire timing row for " + abilityId);
        return r;
    }
}
