package com.avatarbending.npc;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * How an NPC uses each ability id (spec 1.3): the lane-owned table that makes an element's
 * abilities usable by NPCs without touching the element's code (principle 2). An ability id with
 * no row is never cast by an NPC. Ranges are in blocks; {@code windupTicks} is how long the NPC
 * holds the windup clip before casting; {@code charge} is the hold charge it casts with (0 for an
 * ability that ignores charge - the cast path drops it anyway).
 *
 * <p>Adding an element: append its rows in {@link #registerDefaults()} once its abilities are on
 * {@code dev}.
 */
public final class NpcTactics {

    /** What a cast is for; the decision scorer weighs each role by the situation. */
    public enum Role {
        /** Close-range hit. */
        STRIKE,
        /** A projectile or beam at the target. */
        RANGED,
        /** Hits everything around the caster. */
        AREA,
        /** Shields, deflects, masks an escape. */
        DEFENSE,
        /** Zone control (walls of fire, traps). */
        CONTROL,
        /** Heals self or allies. */
        HEAL,
        /** Moves the caster: closes distance to a far target or escapes when hurt (ruling N-2, revised). */
        MOVEMENT,
        /** Only meaningful as a reaction to a specific incoming attack (lightning redirection). */
        REACTION;

        public boolean selectable() { return this != REACTION; }
    }

    public record Row(String abilityId, Role role, float minRange, float maxRange, int windupTicks,
                      float charge) {
        public boolean inBand(double distance) {
            return distance >= minRange - 0.5 && distance <= maxRange + 0.5;
        }
    }

    private static final Map<String, Row> ROWS = new LinkedHashMap<>();

    static { registerDefaults(); }

    private NpcTactics() {}

    public static synchronized void register(Row row) { ROWS.put(row.abilityId(), row); }

    public static synchronized Optional<Row> get(String abilityId) {
        return Optional.ofNullable(ROWS.get(abilityId));
    }

    public static synchronized Map<String, Row> all() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(ROWS));
    }

    private static void row(String id, Role role, float min, float max, int windup, float charge) {
        register(new Row("avatarbending:" + id, role, min, max, windup, charge));
    }

    private static void registerDefaults() {
        // --- Fire (Northern Shaolin): every id registered on dev by FireAbilities ---------------
        row("fire_fists", Role.RANGED, 3, 18, 10, 0.6f);
        row("fire_stream", Role.RANGED, 2, 12, 8, 0.5f);
        row("fire_stream_track", Role.RANGED, 4, 16, 8, 0f);
        row("fireball_barrage", Role.RANGED, 5, 20, 12, 0f);
        row("fireball_barrage_scatter", Role.AREA, 3, 12, 12, 0f);
        row("flame_knives", Role.STRIKE, 0, 3.5f, 4, 0f);
        row("flame_knives_blowtorch", Role.STRIKE, 0, 5, 6, 0f);
        row("flame_knives_heat_touch", Role.STRIKE, 0, 2.5f, 4, 0f);
        row("blazing_ring", Role.AREA, 0, 5, 10, 0f);
        row("blazing_ring_sun_warrior", Role.AREA, 0, 6, 14, 0f);
        row("fire_whip", Role.STRIKE, 2, 8, 8, 0.5f);
        row("fire_whip_barrage", Role.STRIKE, 2, 8, 10, 0f);
        row("fire_blade", Role.STRIKE, 0, 4, 6, 0f);
        row("fire_blade_disc", Role.RANGED, 4, 16, 10, 0f);
        row("flame_shield", Role.DEFENSE, 0, 20, 4, 0f);
        row("flame_shield_wall", Role.DEFENSE, 3, 20, 8, 0f);
        row("flame_shield_sphere", Role.DEFENSE, 0, 20, 8, 0f);
        row("leg_forms", Role.STRIKE, 0, 4, 8, 0f);
        row("leg_forms_fire_bomb", Role.AREA, 0, 5, 14, 0f);
        row("leg_forms_dropkick", Role.MOVEMENT, 0, 6, 8, 0f);
        row("flame_charge", Role.MOVEMENT, 2, 10, 10, 0f);
        row("flame_charge_recoil", Role.MOVEMENT, 0, 4, 6, 0f);
        row("fire_breathing", Role.RANGED, 1, 8, 12, 0f);
        row("fire_breathing_wall", Role.CONTROL, 3, 12, 14, 0f);
        row("fire_breathing_smoke", Role.DEFENSE, 0, 10, 10, 0f);
        row("jet_propulsion", Role.MOVEMENT, 0, 30, 6, 0f);
        row("jet_propulsion_air_walk", Role.MOVEMENT, 0, 30, 6, 0f);
        row("jet_propulsion_wall_run", Role.MOVEMENT, 0, 30, 6, 0f);
        row("lightning", Role.RANGED, 8, 30, 40, 1f);
        row("lightning_redirect", Role.REACTION, 0, 30, 4, 0f);

        // --- Earth (Hung Gar), as lane-earth merges abilities into dev ----------------------------
        // Earth Fists: a held cast gathers rock around the bender and punches it at the aim, which an
        // NPC aiming at its target can use (a tap needs the aim on the ground).
        row("earth_fists", Role.RANGED, 2, 14, 16, 0.7f);
        row("earth_fists_earth_smash", Role.STRIKE, 0, 4, 14, 0f);

        // --- Water (Tai Chi): every id registered on dev by WaterAbilities ------------------------
        // Tai Chi is unhurried: windups are longer than fire's and the NPC drifts in a slow arc
        // (NpcBendGoal.footwork). Water is bent from a real source: a water-skin in the offhand
        // (NpcBenderEntity.ensureWaterSkin) or water blocks within the gate's 8-block scan; the gate
        // itself is never bypassed. Aim is the NPC's look direction, which NpcBendGoal.fire points at
        // the target's chest.
        // Stream the Water only holds a drawn mass in the hand and Water Bullet / Whip already draw
        // their own water, so the three ids are never worth a combat turn: REACTION (never chosen).
        row("stream_the_water", Role.REACTION, 0, 8, 10, 0f);
        row("stream_the_water_freeze", Role.REACTION, 0, 8, 10, 0f);
        row("stream_the_water_return", Role.REACTION, 0, 8, 6, 0f); // only puts water back / fills the skin
        // Water Bullet: a driven jet (L) and a thrown ice slug (R).
        row("water_bullet", Role.RANGED, 3, 18, 10, 0f);
        row("water_bullet_frozen", Role.RANGED, 4, 16, 12, 0f);
        // The snowball needs snow, ice or a cold biome at the caster: not a combat staple.
        row("water_bullet_snowball", Role.REACTION, 2, 14, 6, 0f);
        // Water Whip: the lash reaches 6 (tap) to 10 (hold); the ice whip hauls a target in from 12.
        row("water_whip", Role.STRIKE, 2, 7, 12, 0.3f);
        row("water_whip_ice", Role.RANGED, 4, 11, 14, 0f);
        row("water_whip_kick", Role.STRIKE, 1, 6, 8, 0f);
        // Water Shield: a disc ward, a three-block ice wall and a full sphere; defence only.
        row("water_shield", Role.DEFENSE, 0, 20, 8, 0f);
        row("water_shield_ice_wall", Role.DEFENSE, 3, 20, 12, 0f);
        row("water_shield_sphere", Role.DEFENSE, 0, 20, 10, 0f);
        // Healing: the glove heals the caster, so in combat it is scored as HEAL (chosen when hurt).
        row("healing", Role.HEAL, 0, 30, 14, 0.5f);
        // healing_ally heals whatever is looked at (any non-hostile body, a pig target included), so
        // the combat scorer must never pick it: NpcHealAllyGoal casts it deliberately, aimed at a hurt
        // ally. Cleanse only matters with a debuff to remove, so it is not a combat choice either.
        row("healing_ally", Role.REACTION, 0, 8, 14, 0.5f);
        row("healing_cleanse", Role.REACTION, 0, 8, 8, 0f);
        // Plantbending: seize binds the target with the plants around it (16 blocks along the gaze).
        row("plantbending", Role.CONTROL, 3, 14, 14, 0f);
        // Drain withers nearby plants for water (a refill, no damage) and liquids bends a held
        // potion: neither does anything to an enemy, so never a combat choice.
        row("plantbending_drain", Role.REACTION, 0, 8, 10, 0f);
        row("plantbending_liquids", Role.REACTION, 0, 8, 6, 0f);
        // Bloodbending and bloodbending_marionette deliberately have NO row. Canon: the Water Tribe
        // forbids it (only Hama, a renegade, learned it). An id with no row is never cast by an NPC,
        // and NpcBendGoal.options() and NpcCaster callers only use rows, so an NPC can never cast it.

        // --- Air (Baguazhang): every id registered on dev by AirAbilities with a working body -------
        // Air Nomads are pacifist: NpcDamageRedirect never lets an Air Nomad NPC's bending kill.
        // No movement ids (wind_run, air_scooter, air_spout, ...) are registered yet, so no
        // Role.MOVEMENT rows; add them when AirAbilities registers them.
        row("air_blast", Role.RANGED, 2, 14, 8, 0.5f);
        row("air_blast_kick", Role.STRIKE, 0, 3.5f, 8, 0f);
        row("air_blast_push", Role.CONTROL, 1, 8, 6, 0f);
        row("air_ball", Role.RANGED, 3, 16, 10, 0.4f);
        row("air_ball_levitate", Role.CONTROL, 2, 10, 10, 0f);
        row("air_shield", Role.DEFENSE, 0, 20, 6, 0f);
        row("air_shield_stance", Role.DEFENSE, 0, 4, 6, 0f);
        row("air_shield_cocoon", Role.DEFENSE, 0, 20, 10, 0f);
        row("air_swipe", Role.RANGED, 2, 12, 8, 0.4f);
        row("air_swipe_redirect", Role.REACTION, 0, 12, 6, 0f); // only meaningful against a projectile
        row("air_pull", Role.CONTROL, 3, 14, 8, 0f);
        row("air_pull_augment", Role.REACTION, 0, 12, 6, 0f);   // boosts the caster's own thrown things
        row("air_pull_gather", Role.REACTION, 0, 8, 8, 0f);     // gathers loose items
        row("aircupressure", Role.RANGED, 3, 14, 10, 0.5f);
        row("aircupressure_catch", Role.REACTION, 0, 4, 6, 0f);  // catches rival air bullets
        row("air_blades", Role.RANGED, 3, 16, 10, 0.5f);
        row("air_blades_staff", Role.STRIKE, 0, 5, 8, 0f);
        row("yangchen_suffocation", Role.CONTROL, 2, 10, 16, 0f); // non-lethal hold only
    }
}
