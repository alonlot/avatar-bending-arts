package com.avatarbending.core.sound;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The fire sound cue table (Plan 1E Task 11, free pass): every layer of every cue, and which cues each
 * fire ability owns. Pure data with no Minecraft imports, so it is unit-testable without a game; the
 * server-side player is {@code com.avatarbending.sound.FireCues}. An ability triggers one cue name per
 * beat and the table, not the ability, owns what that sounds like: retuning a move or replacing a layer
 * with generated audio later ({@code avatarbending:fire.<name>}, Task 12) is an edit in this file only.
 *
 * <p>Fire spec section 7 palette: "the low draw of gathering flame, the hard whoomph of ignition, the
 * crack of a lash, the hiss of contact, a guttering loop". Named anchors kept from the spec: Fire Fists is
 * {@code item.firecharge.use} at high pitch; Fire Stream is {@code block.fire.ambient} under a low
 * {@code entity.ghast.shoot}; Blazing Ring is {@code entity.blaze.shoot} at 0.7 pitch over
 * {@code block.fire.ambient}.
 *
 * <p>Every cue is built only from vanilla sounds (Tier 1 retune / Tier 2 layering). Cue names are
 * {@code <ability path>.<beat>} (see {@link Beat}); a handful of extras name a move that is not a beat
 * ({@code leg_forms.spiral}) and the {@link #WORLD_CUES} belong to no ability.
 *
 * <p>Layer notation in the comments is {@code sound @pitch / volume (+delay ticks)}.
 */
public final class FireCueTable {
    private FireCueTable() {}

    public static final String P = "avatarbending:";

    // ---- vanilla sound ids (each checked against vanilla's sounds.json by FireCueTableTest) ----
    private static final String FIRE_AMBIENT = "minecraft:block.fire.ambient";
    private static final String FIRE_EXTINGUISH = "minecraft:block.fire.extinguish";
    private static final String LAVA_AMBIENT = "minecraft:block.lava.ambient";
    private static final String LAVA_POP = "minecraft:block.lava.pop";
    private static final String CAMPFIRE = "minecraft:block.campfire.crackle";
    private static final String FIRECHARGE = "minecraft:item.firecharge.use";
    private static final String FLINT = "minecraft:item.flintandsteel.use";
    private static final String BLAZE_SHOOT = "minecraft:entity.blaze.shoot";
    private static final String BLAZE_AMBIENT = "minecraft:entity.blaze.ambient";
    private static final String GHAST_SHOOT = "minecraft:entity.ghast.shoot";
    private static final String SWEEP = "minecraft:entity.player.attack.sweep";
    private static final String STRONG = "minecraft:entity.player.attack.strong";
    private static final String EXPLODE = "minecraft:entity.generic.explode";
    private static final String BURN = "minecraft:entity.generic.burn";
    private static final String TRIDENT_THUNDER = "minecraft:item.trident.thunder";
    private static final String TRIDENT_RETURN = "minecraft:item.trident.return";
    private static final String TRIDENT_THROW = "minecraft:item.trident.throw";
    private static final String TRIDENT_HIT = "minecraft:item.trident.hit";
    private static final String BOLT_THUNDER = "minecraft:entity.lightning_bolt.thunder";
    private static final String BOLT_IMPACT = "minecraft:entity.lightning_bolt.impact";
    private static final String BEACON_ACTIVATE = "minecraft:block.beacon.activate";
    private static final String BEACON_AMBIENT = "minecraft:block.beacon.ambient";
    private static final String ANCHOR_CHARGE = "minecraft:block.respawn_anchor.charge";
    private static final String ROCKET_LAUNCH = "minecraft:entity.firework_rocket.launch";
    private static final String ANVIL = "minecraft:block.anvil.land";
    private static final String CONDUIT = "minecraft:block.conduit.activate";
    private static final String LEVELUP = "minecraft:entity.player.levelup";

    private static final Map<String, SoundCue> CUE_MAP = new LinkedHashMap<>();
    private static final Map<String, List<String>> ABILITY_MAP = new LinkedHashMap<>();
    private static final Map<String, String> FAMILY_MAP = new LinkedHashMap<>();
    private static final List<String> WORLD_LIST = new ArrayList<>();

    /** Cue name -> its layers. */
    public static final Map<String, SoundCue> CUES;
    /** Every fire ability id (all 30) -> the names of the cues it owns. */
    public static final Map<String, List<String>> ABILITY_CUES;
    /** Variant ability id -> its family root's id, for the beat fallback ({@link #beatCue}). */
    public static final Map<String, String> FAMILY_ROOT;
    /** Cues that belong to no ability: the trial moments, the item cues and the projectile fallback. */
    public static final List<String> WORLD_CUES;

    private static SoundLayer l(String id, float volume, float pitch) {
        return new SoundLayer(id, volume, pitch, 0);
    }

    private static SoundLayer l(String id, float volume, float pitch, int delayTicks) {
        return new SoundLayer(id, volume, pitch, delayTicks);
    }

    /** Defines a cue and files it under the ability whose path prefixes its name. */
    private static void cue(String name, SoundLayer... layers) {
        if (CUE_MAP.put(name, new SoundCue(name, List.of(layers))) != null) {
            throw new IllegalStateException("duplicate cue " + name);
        }
        int dot = name.indexOf('.');
        String abilityId = P + name.substring(0, dot);
        ABILITY_MAP.computeIfAbsent(abilityId, k -> new ArrayList<>()).add(name);
    }

    /** Defines a cue that belongs to no ability. */
    private static void worldCue(String name, SoundLayer... layers) {
        if (CUE_MAP.put(name, new SoundCue(name, List.of(layers))) != null) {
            throw new IllegalStateException("duplicate cue " + name);
        }
        WORLD_LIST.add(name);
    }

    private static void variant(String id, String family) {
        FAMILY_MAP.put(P + id, P + family);
    }

    static {
        // ===================================================================== NOVICE
        // ---- Fire Fists: the punch. Spec: item.firecharge.use at high pitch (release pitch drops with charge).
        cue("fire_fists.charge",
                l(FIRE_AMBIENT, 0.35f, 0.8f),          // low draw of gathering flame
                l(FIRECHARGE, 0.2f, 0.6f));
        cue("fire_fists.cast",
                l(FIRECHARGE, 0.8f, 1.2f),             // the spec's hard whoomph, high
                l(SWEEP, 0.35f, 1.5f));                // the fist's whip through the air
        cue("fire_fists.impact",
                l(BURN, 0.5f, 1.1f),
                l(FIRE_AMBIENT, 0.3f, 1.5f, 2));       // the hiss of contact, a beat after

        // ---- Fire Stream: spec: block.fire.ambient under a low entity.ghast.shoot.
        cue("fire_stream.charge",
                l(LAVA_AMBIENT, 0.35f, 0.9f),
                l(FIRE_AMBIENT, 0.4f, 0.7f));
        cue("fire_stream.cast",
                l(GHAST_SHOOT, 0.9f, 0.7f),            // the low launch
                l(FIRE_AMBIENT, 1.0f, 1.0f),           // the fire it carries
                l(FIRE_AMBIENT, 0.6f, 0.8f, 6));       // a guttering tail
        cue("fire_stream.impact",
                l(BURN, 0.5f, 0.8f),
                l(LAVA_POP, 0.3f, 1.2f));
        variant("fire_stream_track", "fire_stream");
        cue("fire_stream_track.cast",                  // the homing stream: higher, zippier
                l(GHAST_SHOOT, 0.8f, 1.5f),
                l(FIRE_AMBIENT, 0.8f, 1.2f),
                l(BLAZE_SHOOT, 0.3f, 1.8f));
        cue("fire_stream_track.impact",
                l(BURN, 0.5f, 1.3f),
                l(LAVA_POP, 0.3f, 1.6f));

        // ---- Fireball Barrage: rapid jabs (the cast plays once per jab; pitch climbs through a volley).
        cue("fireball_barrage.cast",
                l(FIRECHARGE, 0.6f, 1.3f),
                l(LAVA_POP, 0.25f, 1.7f));
        cue("fireball_barrage.impact",
                l(BURN, 0.4f, 1.4f),
                l(FIRE_AMBIENT, 0.25f, 1.6f, 1));
        variant("fireball_barrage_scatter", "fireball_barrage");
        cue("fireball_barrage_scatter.cast",           // the scatter: wider and heavier
                l(FIRECHARGE, 0.7f, 1.1f),
                l(BLAZE_SHOOT, 0.35f, 1.5f),
                l(LAVA_POP, 0.3f, 1.4f));
        cue("fireball_barrage_scatter.impact",
                l(BURN, 0.35f, 1.7f),
                l(LAVA_POP, 0.2f, 1.9f));

        // ---- Flame Knives: a quick slash with a spark.
        cue("flame_knives.cast",
                l(FIRECHARGE, 0.7f, 1.8f),
                l(SWEEP, 0.5f, 1.4f),
                l(FLINT, 0.25f, 1.6f));
        variant("flame_knives_blowtorch", "flame_knives");
        cue("flame_knives_blowtorch.cast",             // a held torch: a lava hiss under a low flare
                l(LAVA_AMBIENT, 0.6f, 1.5f),
                l(FIRECHARGE, 0.5f, 0.7f),
                l(FIRE_AMBIENT, 0.5f, 1.3f, 8));
        cue("flame_knives_blowtorch.impact",           // cutting a block (played as a block event)
                l(ANVIL, 0.25f, 1.8f),
                l(LAVA_POP, 0.2f, 1.5f));
        variant("flame_knives_heat_touch", "flame_knives");
        cue("flame_knives_heat_touch.cast",            // a warm hand on stone
                l(FIRE_AMBIENT, 0.8f, 1.0f),
                l(CAMPFIRE, 0.4f, 1.3f));
        cue("flame_knives_heat_touch.impact",          // the block giving way (played as a block event)
                l(FIRE_EXTINGUISH, 0.5f, 1.4f),
                l(CAMPFIRE, 0.25f, 1.0f, 2));

        // ---- Blazing Ring. Spec: entity.blaze.shoot at 0.7 pitch layered with block.fire.ambient.
        cue("blazing_ring.cast",
                l(BLAZE_SHOOT, 0.7f, 0.7f),
                l(FIRE_AMBIENT, 0.8f, 0.8f),
                l(FIRE_AMBIENT, 0.5f, 1.0f, 8));       // the ring flaring open
        cue("blazing_ring.loop",
                l(FIRE_AMBIENT, 0.8f, 0.9f));
        variant("blazing_ring_sun_warrior", "blazing_ring");
        cue("blazing_ring_sun_warrior.cast",           // the Sun Warrior circle: a deep ceremonial breath
                l(BLAZE_AMBIENT, 1.0f, 0.6f),
                l(FIRECHARGE, 0.8f, 0.8f),
                l(FIRE_AMBIENT, 0.6f, 1.2f, 10));
        cue("blazing_ring_sun_warrior.loop",
                l(FIRE_AMBIENT, 0.6f, 0.8f),
                l(BLAZE_AMBIENT, 0.2f, 0.5f));

        // ===================================================================== ADEPT
        // ---- Fire Whip: a lash (sweep) and its crack when fully extended (the impact beat).
        cue("fire_whip.charge",
                l(FLINT, 0.5f, 0.7f),
                l(FIRE_AMBIENT, 0.3f, 1.0f));
        cue("fire_whip.cast",
                l(SWEEP, 0.8f, 0.7f),
                l(FIRECHARGE, 0.7f, 0.9f));
        cue("fire_whip.impact",                        // the crack of a lash
                l(BLAZE_SHOOT, 0.6f, 1.7f),
                l(FIRECHARGE, 0.5f, 1.9f),
                l(BOLT_IMPACT, 0.12f, 2.0f));
        variant("fire_whip_barrage", "fire_whip");
        cue("fire_whip_barrage.cast",                  // several lashes: heavy and doubled
                l(SWEEP, 1.0f, 0.6f),
                l(FIRECHARGE, 1.0f, 0.7f),
                l(SWEEP, 0.6f, 0.9f, 3));
        cue("fire_whip_barrage.impact",
                l(BLAZE_SHOOT, 0.8f, 1.4f),
                l(FIRECHARGE, 0.7f, 1.6f),
                l(BOLT_IMPACT, 0.2f, 1.8f),
                l(LAVA_POP, 0.3f, 1.5f, 2));

        // ---- Fire Blade: a clean cut.
        cue("fire_blade.cast",
                l(SWEEP, 0.7f, 1.4f),
                l(FIRECHARGE, 0.5f, 1.7f),
                l(FIRE_AMBIENT, 0.3f, 1.5f, 2));
        variant("fire_blade_disc", "fire_blade");
        cue("fire_blade_disc.cast",                    // a thrown disc: a heavier whirr
                l(SWEEP, 0.8f, 0.9f),
                l(FIRECHARGE, 0.8f, 1.2f),
                l(TRIDENT_THROW, 0.4f, 1.5f));
        cue("fire_blade_disc.impact",
                l(BURN, 0.5f, 1.5f),
                l(TRIDENT_HIT, 0.4f, 1.6f));

        // ---- Flame Shield: a held guard that swallows or throws back what hits it.
        cue("flame_shield.charge",
                l(FIRE_AMBIENT, 0.5f, 0.8f),
                l(BLAZE_AMBIENT, 0.3f, 0.6f));
        cue("flame_shield.cast",
                l(BLAZE_AMBIENT, 0.8f, 0.8f),
                l(FIRE_AMBIENT, 1.0f, 0.9f));
        cue("flame_shield.loop",
                l(FIRE_AMBIENT, 0.7f, 0.9f));
        cue("flame_shield.absorb",
                l(FIRE_EXTINGUISH, 0.5f, 1.4f),
                l(FIRE_AMBIENT, 0.2f, 1.8f));
        cue("flame_shield.reflect",
                l(BURN, 0.5f, 1.3f),
                l(SWEEP, 0.2f, 1.8f));
        variant("flame_shield_wall", "flame_shield");
        cue("flame_shield_wall.cast",                  // a wall rising: deep and wide
                l(FIRE_AMBIENT, 1.2f, 0.7f),
                l(FIRECHARGE, 0.8f, 0.8f));
        cue("flame_shield_wall.loop",
                l(FIRE_AMBIENT, 0.7f, 0.7f));
        variant("flame_shield_sphere", "flame_shield");
        cue("flame_shield_sphere.cast",                // the sphere: a hiss of smoke (its loop is the root's)
                l(FIRE_EXTINGUISH, 1.0f, 0.6f),
                l(BLAZE_AMBIENT, 0.8f, 0.6f));

        // ---- Leg Forms: kicks and flips.
        cue("leg_forms.cast",                          // the somersault
                l(BLAZE_SHOOT, 0.8f, 1.3f),
                l(SWEEP, 0.6f, 1.2f));
        cue("leg_forms.spiral",                        // the airborne spiral flare kick
                l(BLAZE_SHOOT, 1.0f, 1.6f),
                l(FIRE_AMBIENT, 0.7f, 1.2f),
                l(SWEEP, 0.5f, 1.7f, 3));
        variant("leg_forms_dropkick", "leg_forms");
        cue("leg_forms_dropkick.cast",
                l(BLAZE_SHOOT, 0.8f, 0.8f),
                l(STRONG, 0.6f, 0.9f));
        variant("leg_forms_fire_bomb", "leg_forms");
        cue("leg_forms_fire_bomb.cast",                // the slam: a blast, then the flames spreading
                l(EXPLODE, 0.6f, 1.4f),
                l(FIRECHARGE, 0.8f, 0.7f),
                l(LAVA_POP, 0.4f, 1.0f, 4));

        // ---- Flame Charge: a dash that ends in a burst.
        cue("flame_charge.cast",
                l(BLAZE_SHOOT, 1.0f, 0.7f),
                l(FIRECHARGE, 0.6f, 0.9f));
        cue("flame_charge.impact",
                l(FIRECHARGE, 1.0f, 0.8f),
                l(EXPLODE, 0.35f, 1.6f),
                l(LAVA_POP, 0.3f, 0.9f, 3));
        variant("flame_charge_recoil", "flame_charge");
        cue("flame_charge_recoil.cast",                // the backward kick-off: sharp and short
                l(FIRECHARGE, 1.0f, 1.9f),
                l(EXPLODE, 0.4f, 1.5f));

        // ===================================================================== MASTER
        // ---- Jet Propulsion: thrust, a flight loop, and the lighter air-walk and wall-run.
        cue("jet_propulsion.charge",
                l(FIRE_AMBIENT, 0.4f, 1.2f),
                l(FIRECHARGE, 0.2f, 1.4f));
        cue("jet_propulsion.cast",                     // liftoff
                l(BLAZE_SHOOT, 1.0f, 0.5f),
                l(FIRECHARGE, 0.6f, 0.7f),
                l(ROCKET_LAUNCH, 0.5f, 0.9f));
        cue("jet_propulsion.loop",                     // the exhaust, every few ticks
                l(FIRE_AMBIENT, 0.7f, 1.4f));
        variant("jet_propulsion_air_walk", "jet_propulsion");
        cue("jet_propulsion_air_walk.cast",
                l(BLAZE_AMBIENT, 0.8f, 1.2f),
                l(FIRE_AMBIENT, 0.4f, 1.5f, 2));
        cue("jet_propulsion_air_walk.loop",            // each step
                l(FIRECHARGE, 0.4f, 1.7f));
        variant("jet_propulsion_wall_run", "jet_propulsion");
        cue("jet_propulsion_wall_run.cast",
                l(BLAZE_SHOOT, 0.7f, 1.5f),
                l(FIRECHARGE, 0.3f, 1.3f));
        cue("jet_propulsion_wall_run.loop",
                l(FIRE_AMBIENT, 0.5f, 1.6f));

        // ---- Fire Breathing: a dragon's breath; the wall variant a long roar, the smoke a hiss.
        cue("fire_breathing.charge",
                l(BLAZE_AMBIENT, 0.5f, 0.5f),
                l(FIRE_AMBIENT, 0.6f, 0.5f));
        cue("fire_breathing.cast",
                l(GHAST_SHOOT, 1.0f, 0.6f),
                l(FIRE_AMBIENT, 1.0f, 0.8f),
                l(LAVA_AMBIENT, 0.5f, 0.7f, 4));
        variant("fire_breathing_wall", "fire_breathing");
        cue("fire_breathing_wall.cast",
                l(GHAST_SHOOT, 1.2f, 0.5f),            // vanilla floors pitch at 0.5, so the old 0.4 was inaudible
                l(BLAZE_SHOOT, 0.8f, 0.6f));
        cue("fire_breathing_wall.loop",                // the standing wall of flame, every 10 ticks
                l(FIRE_AMBIENT, 0.8f, 0.9f),
                l(LAVA_AMBIENT, 0.3f, 0.7f));
        variant("fire_breathing_smoke", "fire_breathing");
        cue("fire_breathing_smoke.cast",
                l(FIRE_EXTINGUISH, 1.0f, 0.5f),
                l(CAMPFIRE, 0.6f, 0.7f));

        // ---- Lightning: charge hum, the channelled crack, the bolt's strike; the redirect is a catch and a throw.
        cue("lightning.charge",
                l(ANCHOR_CHARGE, 0.4f, 1.5f),
                l(BEACON_AMBIENT, 0.4f, 1.6f));
        cue("lightning.cast",
                l(TRIDENT_THUNDER, 1.0f, 1.5f),
                l(BOLT_IMPACT, 0.6f, 1.7f));
        cue("lightning.impact",                        // loud on purpose: the headline strike
                l(BOLT_THUNDER, 2.0f, 1.1f),
                l(BOLT_IMPACT, 1.5f, 1.3f));
        variant("lightning_redirect", "lightning");
        cue("lightning_redirect.cast",
                l(BEACON_ACTIVATE, 0.7f, 1.8f),
                l(TRIDENT_RETURN, 0.8f, 1.2f));
        cue("lightning_redirect.impact",               // the redirected bolt: lower, with the catch's echo
                l(BOLT_THUNDER, 2.0f, 0.9f),
                l(BOLT_IMPACT, 1.5f, 1.1f),
                l(TRIDENT_RETURN, 0.4f, 1.0f, 2));

        // ===================================================================== WORLD / ITEMS
        worldCue("awakening",                          // the awakening brazier: ignition, then a rising chime
                l(FIRECHARGE, 1.0f, 0.7f),
                l(BEACON_ACTIVATE, 0.5f, 1.1f, 4),
                l(LEVELUP, 0.6f, 0.7f, 8));
        worldCue("dancing_dragon.complete",            // the Dancing Dragon performed: the pedestal rises
                l(BEACON_ACTIVATE, 1.0f, 0.8f),
                l(CONDUIT, 0.6f, 0.7f, 4),
                l(FIRECHARGE, 0.6f, 0.6f, 8));
        worldCue("eternal_flame.feed",                 // feeding the Eternal Flame
                l(FIRECHARGE, 0.6f, 1.6f),
                l(FIRE_AMBIENT, 0.4f, 1.2f),
                l(CAMPFIRE, 0.3f, 1.5f, 3));
        worldCue("stiletto.throw",                     // Mai's stiletto leaving the hand
                l(TRIDENT_THROW, 0.7f, 1.2f),
                l(SWEEP, 0.3f, 1.8f));
        worldCue("fire_projectile.impact",             // the fallback burn for a projectile whose ability has no impact cue
                l(BURN, 0.5f, 1.1f));

        CUES = Collections.unmodifiableMap(CUE_MAP);
        Map<String, List<String>> frozen = new LinkedHashMap<>();
        ABILITY_MAP.forEach((k, v) -> frozen.put(k, List.copyOf(v)));
        ABILITY_CUES = Collections.unmodifiableMap(frozen);
        FAMILY_ROOT = Collections.unmodifiableMap(FAMILY_MAP);
        WORLD_CUES = List.copyOf(WORLD_LIST);
    }

    /** The cue named {@code name}, if the table has it. */
    public static Optional<SoundCue> cue(String name) {
        return Optional.ofNullable(CUES.get(name));
    }

    /**
     * The cue for {@code abilityId}'s {@code beat}: the ability's own {@code <path>.<beat>} cue, else its
     * family root's (a variant without a sustain of its own hums like its root). Empty when neither has the
     * beat or the id is unknown: callers that ask every ability (the key-down charge hook, the shared
     * constructs) treat that as "this ability has no sound for this beat", not an error.
     */
    public static Optional<String> beatCue(String abilityId, Beat beat) {
        String own = beat.cueName(abilityId);
        if (CUES.containsKey(own)) return Optional.of(own);
        String root = FAMILY_ROOT.get(abilityId);
        if (root != null) {
            String inherited = beat.cueName(root);
            if (CUES.containsKey(inherited)) return Optional.of(inherited);
        }
        return Optional.empty();
    }
}
