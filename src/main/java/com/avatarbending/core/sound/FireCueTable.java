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
 * <p>Plan 1E Task 12 (custom audio): 44 generated sound files ({@code avatarbending:fire.<name>}, see
 * {@code build_scripts/fire_sounds_manifest.json}) are the PRIMARY (first) layer of the cue for the beat each
 * was made for, at volume ~1 and pitch 1 (the audio is already shaped; no retune). A vanilla layer stays
 * only where it adds body or keeps two beats from sounding identical; vanilla layers that the custom file
 * now duplicates were removed. Cues that have no generated file (the stream/whip/disc impacts, the world and
 * item cues, the charge hums of abilities without a hold loop...) keep their vanilla layers (Tier 1 retune /
 * Tier 2 layering). The seven manifest loop clips are {@linkplain #LOOP_CLIP_TICKS loop cues}: sustained by
 * {@code sound/LoopingSounds}, never by {@code FireCues.play} alone. Cue names are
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

    /** A generated sound event id: {@code avatarbending:fire.<manifest cue name>} (registered by {@code FireSounds}). */
    private static String fx(String manifestName) {
        return P + "fire." + manifestName;
    }

    private static final Map<String, SoundCue> CUE_MAP = new LinkedHashMap<>();
    private static final Map<String, Integer> LOOP_MAP = new LinkedHashMap<>();
    private static final Map<String, List<String>> ABILITY_MAP = new LinkedHashMap<>();
    private static final Map<String, String> FAMILY_MAP = new LinkedHashMap<>();
    private static final List<String> WORLD_LIST = new ArrayList<>();

    /**
     * The loop cues (a sustained sound the server must re-send): cue name -> the clip length in ticks, which
     * sets the re-emit period ({@code LoopClock}). Exactly the seven manifest cues flagged as loops; a cue
     * absent here is a one-shot, even when its table name ends in {@code .loop} (the per-step air-walk burst,
     * the wall of fire's vanilla pulse).
     */
    public static final Map<String, Integer> LOOP_CLIP_TICKS;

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

    /** Defines a loop cue: as {@link #cue} plus its clip length in ticks (the re-emit period is derived from it). */
    private static void loopCue(String name, int clipTicks, SoundLayer... layers) {
        cue(name, layers);
        LOOP_MAP.put(name, clipTicks);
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
        // ---- Fire Fists: the punch. Custom: the jab release, the fully charged double-palm blast, the
        // key-down charge hold (a loop), and the fireball's impact (shared with the barrage's underlay).
        loopCue("fire_fists.charge", 60,
                l(fx("fire_fists_charge_hold"), 0.9f, 1.0f));   // sustained while the key is held
        cue("fire_fists.cast",
                l(fx("fire_fists_release"), 1.0f, 1.0f));       // the jab (charge below FULL)
        cue("fire_fists.charged_cast",
                l(fx("fire_fists_charged_release"), 1.0f, 1.0f)); // charge >= FireFistsCurve.FULL_CHARGE
        cue("fire_fists.impact",
                l(fx("fireball_impact"), 1.0f, 1.0f));

        // ---- Fire Stream: spec: block.fire.ambient under a low entity.ghast.shoot (kept for the charge hum).
        cue("fire_stream.charge",
                l(LAVA_AMBIENT, 0.35f, 0.9f),
                l(FIRE_AMBIENT, 0.4f, 0.7f));
        cue("fire_stream.cast",
                l(fx("fire_stream_release"), 1.0f, 1.0f));
        loopCue("fire_stream.loop", 60,                         // the jet's roar, for as long as the jet shows
                l(fx("fire_stream_roar"), 0.9f, 1.0f));
        cue("fire_stream.impact",
                l(BURN, 0.5f, 0.8f),
                l(LAVA_POP, 0.3f, 1.2f));
        variant("fire_stream_track", "fire_stream");
        cue("fire_stream_track.cast",                  // the homing stream (its roar is the root's loop)
                l(fx("fire_stream_track_release"), 1.0f, 1.0f));
        cue("fire_stream_track.impact",
                l(BURN, 0.5f, 1.3f),
                l(LAVA_POP, 0.3f, 1.6f));

        variant("fire_stream_pillar", "fire_stream");
        cue("fire_stream_pillar.cast",                 // a column erupting from the ground: the jet's release, deep, over a lava pop
                l(fx("fire_stream_release"), 1.0f, 1.0f),
                l(LAVA_POP, 0.5f, 0.6f));
        cue("fire_stream_pillar.loop",                 // the column standing: a low roar (one shot per second of its life)
                l(LAVA_AMBIENT, 0.7f, 0.7f),
                l(FIRE_AMBIENT, 0.8f, 0.6f));
        cue("fire_stream_pillar.impact",               // the ground rumbling before a column erupts
                l(LAVA_AMBIENT, 0.6f, 0.6f),
                l(BURN, 0.4f, 0.7f));

        // ---- Fireball Barrage: the whole volley sounds once at the cast; each jab adds its own pop.
        cue("fireball_barrage.cast",
                l(fx("fireball_barrage_volley"), 1.0f, 1.0f));
        cue("fireball_barrage.jab",                    // per jab (pitch climbs a little through the volley)
                l(fx("fireball_barrage_jab"), 0.9f, 1.0f));
        cue("fireball_barrage.impact",                 // a dart hit with a quiet fireball body under it
                l(fx("fire_dart_impact"), 1.0f, 1.0f),
                l(fx("fireball_impact"), 0.3f, 1.0f, 1));
        variant("fireball_barrage_scatter", "fireball_barrage");
        cue("fireball_barrage_scatter.cast",           // the scatter: wider and heavier (its jabs pop like the root's)
                l(fx("fireball_barrage_scatter_release"), 1.0f, 1.0f));
        cue("fireball_barrage_scatter.impact",
                l(fx("fire_dart_impact"), 1.0f, 1.0f));

        // ---- Flame Knives: a quick slash; the blowtorch is a held hiss that melts metal; heat by touch.
        cue("flame_knives.cast",
                l(fx("flame_knives_slash"), 1.0f, 1.0f));
        variant("flame_knives_blowtorch", "flame_knives");
        cue("flame_knives_blowtorch.cast",             // the torch lighting (its hiss is the loop below)
                l(FIRECHARGE, 0.5f, 0.7f));
        loopCue("flame_knives_blowtorch.loop", 60,
                l(fx("flame_knives_blowtorch_loop"), 0.9f, 1.0f));
        cue("flame_knives_blowtorch.impact",           // cutting a block (played as a block event)
                l(fx("flame_knives_metal_melt"), 1.0f, 1.0f));
        variant("flame_knives_heat_touch", "flame_knives");
        cue("flame_knives_heat_touch.cast",            // a warm hand on stone
                l(fx("flame_knives_heat_touch"), 1.0f, 1.0f));
        cue("flame_knives_heat_touch.impact",          // the block giving way (played as a block event)
                l(FIRE_EXTINGUISH, 0.5f, 1.4f),
                l(CAMPFIRE, 0.25f, 1.0f, 2));

        // ---- Blazing Ring. Spec: entity.blaze.shoot at 0.7 pitch layered with block.fire.ambient (kept for the sustain).
        cue("blazing_ring.charge",                     // the hold: a slow draw of breath
                l(FIRE_AMBIENT, 0.4f, 0.7f),
                l(LAVA_AMBIENT, 0.3f, 0.9f));
        cue("blazing_ring.cast",
                l(fx("blazing_ring_sweep"), 1.0f, 1.0f));
        cue("blazing_ring.loop",
                l(FIRE_AMBIENT, 0.8f, 0.9f));
        cue("blazing_ring.charged_cast",               // the full hold: the camp ring rising, a deep ceremonial breath
                l(fx("blazing_ring_sun_warrior_release"), 1.0f, 1.0f),
                l(FIRE_AMBIENT, 0.5f, 0.7f));
        variant("blazing_ring_sun_warrior", "blazing_ring");
        cue("blazing_ring_sun_warrior.cast",           // the Sun Warrior circle: a deep ceremonial breath
                l(fx("blazing_ring_sun_warrior_release"), 1.0f, 1.0f));
        cue("blazing_ring_sun_warrior.loop",
                l(FIRE_AMBIENT, 0.6f, 0.8f),
                l(BLAZE_AMBIENT, 0.2f, 0.5f));

        // ===================================================================== ADEPT
        // ---- Fire Whip: the generated crack is the cast; the vanilla lash-end crack stays as the impact beat.
        cue("fire_whip.charge",
                l(FLINT, 0.5f, 0.7f),
                l(FIRE_AMBIENT, 0.3f, 1.0f));
        cue("fire_whip.cast",
                l(fx("fire_whip_crack"), 1.0f, 1.0f));
        cue("fire_whip.impact",                        // the crack of a lash where it lands
                l(BLAZE_SHOOT, 0.6f, 1.7f),
                l(FIRECHARGE, 0.5f, 1.9f),
                l(BOLT_IMPACT, 0.12f, 2.0f));
        variant("fire_whip_barrage", "fire_whip");
        cue("fire_whip_barrage.cast",                  // several lashes
                l(fx("fire_whip_barrage_release"), 1.0f, 1.0f));
        cue("fire_whip_barrage.impact",
                l(BLAZE_SHOOT, 0.8f, 1.4f),
                l(FIRECHARGE, 0.7f, 1.6f),
                l(BOLT_IMPACT, 0.2f, 1.8f),
                l(LAVA_POP, 0.3f, 1.5f, 2));

        // ---- Fire Blade: a clean cut; the disc whirrs in flight (a loop) until it lands.
        cue("fire_blade.cast",
                l(fx("fire_blade_slash"), 1.0f, 1.0f));
        variant("fire_blade_disc", "fire_blade");
        cue("fire_blade_disc.cast",                    // a thrown disc
                l(fx("fire_blade_disc_throw"), 1.0f, 1.0f));
        loopCue("fire_blade_disc.loop", 60,
                l(fx("fire_blade_disc_hum"), 0.9f, 1.0f));
        cue("fire_blade_disc.impact",
                l(BURN, 0.5f, 1.5f),
                l(TRIDENT_HIT, 0.4f, 1.6f));

        // ---- Flame Shield: a held guard that swallows or throws back what hits it. One generated deflect
        // sound serves both beats (shield, wall and sphere); a quiet vanilla layer tells absorb from reflect.
        cue("flame_shield.charge",
                l(FIRE_AMBIENT, 0.5f, 0.8f),
                l(BLAZE_AMBIENT, 0.3f, 0.6f));
        cue("flame_shield.cast",
                l(fx("flame_shield_raise"), 1.0f, 1.0f));
        loopCue("flame_shield.loop", 60,               // the held shield and the sphere (via the family root)
                l(fx("flame_shield_crackle"), 0.8f, 1.0f));
        cue("flame_shield.absorb",
                l(fx("flame_shield_deflect"), 1.0f, 1.0f),
                l(FIRE_EXTINGUISH, 0.25f, 1.4f));      // the swallowed flame's hiss
        cue("flame_shield.reflect",
                l(fx("flame_shield_deflect"), 1.0f, 1.0f),
                l(SWEEP, 0.3f, 1.8f));                 // the throw back
        variant("flame_shield_wall", "flame_shield");
        cue("flame_shield_wall.cast",                  // a wall rising
                l(fx("flame_shield_wall_place"), 1.0f, 1.0f));
        cue("flame_shield_wall.loop",                  // vanilla pulse every 20 ticks (no generated wall loop)
                l(FIRE_AMBIENT, 0.7f, 0.7f));
        variant("flame_shield_sphere", "flame_shield");
        cue("flame_shield_sphere.cast",                // the sphere (its loop is the root's crackle)
                l(fx("flame_shield_sphere_whoosh"), 1.0f, 1.0f));

        // ---- Leg Forms: kicks and flips.
        cue("leg_forms.cast",                          // the somersault
                l(fx("leg_forms_somersault"), 1.0f, 1.0f));
        cue("leg_forms.spiral",                        // the airborne spiral flare kick (no generated file: vanilla)
                l(BLAZE_SHOOT, 1.0f, 1.6f),
                l(FIRE_AMBIENT, 0.7f, 1.2f),
                l(SWEEP, 0.5f, 1.7f, 3));
        variant("leg_forms_dropkick", "leg_forms");
        cue("leg_forms_dropkick.cast",
                l(fx("leg_forms_dropkick"), 1.0f, 1.0f));
        variant("leg_forms_fire_bomb", "leg_forms");
        cue("leg_forms_fire_bomb.cast",                // the slam: a blast, then the flames spreading
                l(fx("leg_forms_fire_bomb"), 1.0f, 1.0f));

        // ---- Flame Charge: a dash that ends in a burst.
        cue("flame_charge.cast",
                l(fx("flame_charge_launch"), 1.0f, 1.0f));
        cue("flame_charge.impact",
                l(fx("flame_charge_impact"), 1.0f, 1.0f));
        variant("flame_charge_recoil", "flame_charge");
        cue("flame_charge_recoil.cast",                // the backward kick-off: sharp and short
                l(fx("flame_charge_recoil"), 1.0f, 1.0f));

        // ===================================================================== MASTER
        // ---- Jet Propulsion: thrust (the loop, shared with the wall run through the family root), and the
        // lighter air-walk step (a one-shot per step, NOT a loop).
        cue("jet_propulsion.charge",
                l(FIRE_AMBIENT, 0.4f, 1.2f),
                l(FIRECHARGE, 0.2f, 1.4f));
        cue("jet_propulsion.cast",                     // liftoff
                l(fx("jet_propulsion_launch"), 1.0f, 1.0f));
        loopCue("jet_propulsion.loop", 60,             // the exhaust, while the jet burns
                l(fx("jet_propulsion_thrust"), 0.8f, 1.0f));
        variant("jet_propulsion_air_walk", "jet_propulsion");
        cue("jet_propulsion_air_walk.cast",
                l(BLAZE_AMBIENT, 0.8f, 1.2f),
                l(FIRE_AMBIENT, 0.4f, 1.5f, 2));
        cue("jet_propulsion_air_walk.loop",            // each step (a one-shot, re-played per step by the construct)
                l(fx("jet_air_walk_step"), 0.9f, 1.0f));
        variant("jet_propulsion_wall_run", "jet_propulsion");
        cue("jet_propulsion_wall_run.cast",            // (its thrust is the root's loop)
                l(fx("jet_wall_run"), 1.0f, 1.0f));

        // ---- Fire Breathing: the inhale is the windup (charge beat), the exhale the cast; wall and smoke follow.
        cue("fire_breathing.charge",
                l(fx("fire_breathing_inhale"), 1.0f, 1.0f));
        cue("fire_breathing.cast",
                l(fx("fire_breathing_exhale"), 1.0f, 1.0f));
        variant("fire_breathing_wall", "fire_breathing");
        cue("fire_breathing_wall.cast",
                l(fx("fire_breathing_wall"), 1.0f, 1.0f));
        cue("fire_breathing_wall.loop",                // the standing wall of flame, every 10 ticks (vanilla pulse)
                l(FIRE_AMBIENT, 0.8f, 0.9f),
                l(LAVA_AMBIENT, 0.3f, 0.7f));
        variant("fire_breathing_smoke", "fire_breathing");
        cue("fire_breathing_smoke.cast",
                l(fx("fire_breathing_smoke"), 1.0f, 1.0f));

        // ---- Lightning: a charge crackle (loop), the release, the bolt's loud vanilla strike where it lands.
        loopCue("lightning.charge", 60,
                l(fx("lightning_charge"), 0.9f, 1.0f));
        cue("lightning.cast",
                l(fx("lightning_strike"), 1.0f, 1.0f));
        cue("lightning.impact",                        // loud on purpose: the headline strike (vanilla thunder)
                l(BOLT_THUNDER, 2.0f, 1.1f),
                l(BOLT_IMPACT, 1.5f, 1.3f));
        variant("lightning_redirect", "lightning");
        cue("lightning_redirect.cast",
                l(fx("lightning_redirect"), 1.0f, 1.0f));
        cue("lightning_redirect.impact",               // the redirected bolt: lower, with the catch's echo
                l(BOLT_THUNDER, 2.0f, 0.9f),
                l(BOLT_IMPACT, 1.5f, 1.1f),
                l(TRIDENT_RETURN, 0.4f, 1.0f, 2));

        // ---- Combustion: a rising whine at key-down (one-shot, 0.8 s), the crack of the release, the fireball boom where it lands.
        cue("combustion.charge",
                l(fx("combustion_charge"), 0.9f, 1.0f));
        cue("combustion.cast",
                l(fx("combustion_release"), 1.0f, 1.0f));
        cue("combustion.impact",
                l(fx("combustion_explosion"), 1.0f, 1.0f),
                l(EXPLODE, 0.9f, 0.7f));                 // the vanilla thump under the generated boom
        variant("combustion_spark", "combustion");
        cue("combustion_spark.charge",                 // the spark's windup is the family's hold, a quieter whine
                l(fx("combustion_charge"), 0.7f, 1.0f));
        cue("combustion_spark.cast",
                l(fx("combustion_release"), 0.8f, 1.0f));
        cue("combustion_spark.impact",                 // the small shot: the same boom, quieter, with a high vanilla pop
                l(fx("combustion_explosion"), 0.8f, 1.0f),
                l(EXPLODE, 0.5f, 1.5f));

        // ===================================================================== WORLD / ITEMS
        worldCue("awakening",                          // the awakening brazier: ignition swelling into light
                l(fx("awakening"), 1.0f, 1.0f));
        worldCue("dancing_dragon.complete",            // the Dancing Dragon performed: the pedestal rises
                l(fx("dancing_dragon_complete"), 1.0f, 1.0f));
        worldCue("ran_shaw.roar",                      // Ran and Shaw rise from their caves and roar
                l(fx("ran_shaw_roar"), 1.0f, 1.0f));
        worldCue("ran_shaw.fire",                      // the dragons' fire envelops the offerer
                l(fx("ran_shaw_rainbow_fire"), 1.0f, 1.0f));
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
        LOOP_CLIP_TICKS = Collections.unmodifiableMap(LOOP_MAP);
        Map<String, List<String>> frozen = new LinkedHashMap<>();
        ABILITY_MAP.forEach((k, v) -> frozen.put(k, List.copyOf(v)));
        ABILITY_CUES = Collections.unmodifiableMap(frozen);
        FAMILY_ROOT = Collections.unmodifiableMap(FAMILY_MAP);
        WORLD_CUES = List.copyOf(WORLD_LIST);
    }

    /** True if {@code cue} is a sustained loop cue (see {@link #LOOP_CLIP_TICKS}). */
    public static boolean isLoopCue(String cue) {
        return cue != null && LOOP_CLIP_TICKS.containsKey(cue);
    }

    /** The loop clip length in ticks of {@code cue}, or 0 if it is not a loop cue. */
    public static int loopClipTicks(String cue) {
        Integer ticks = cue == null ? null : LOOP_CLIP_TICKS.get(cue);
        return ticks == null ? 0 : ticks;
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
