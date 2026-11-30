package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every Water sound cue id (water spec section 7; shared id table
 * {@code docs/superpowers/sdd/water-gear/sound-ids.md}). Pure: no Minecraft types, so the catalog is
 * unit tested. Ids are paths under the {@code avatarbending} namespace ({@code avatarbending:water.release}).
 *
 * <p>Water cues swell rather than strike (the gathering draw, the sloshing held mass, the low pressurized
 * surge, the wet slap, the rolling stream loop); ice is the separate signature palette (the crystalline
 * freeze that stops then groans, the dry shatter, the travelling tick of creeping ice, the sled's
 * scraping hiss). Every ability cue here is a generated sound
 * ({@code build_scripts/water/generate_water_sounds.py}, manifest
 * {@code build_scripts/water_sounds_manifest.json}); a family beat that IS a hero sound plays the hero
 * ({@link #HERO_REFERENCES}).
 */
public final class WaterSoundCatalog {
    private WaterSoundCatalog() {}

    /** The 16 ability family roots of the Phase 2 architecture contract, in contract order. */
    public static final List<String> FAMILIES = List.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws",
            "water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
            "water_spout", "water_rings", "phase_change", "healing", "plantbending",
            "bloodbending");

    public static final List<String> PHASES = List.of("windup", "release", "impact", "loop");

    // --- the eight hero cues (ruling P-9) ---------------------------------------------------
    /** The element's signature release: a low pressurized surge. */
    public static final String RELEASE = "water.release";
    /** Every R-press freeze: a fast rising crystalline crackle that stops, then a low groan. */
    public static final String ICE_FREEZE = "water.ice_freeze";
    /** Water Whip: a rising draw into a sharp liquid crack. */
    public static final String WHIP = "water.whip";
    /** Ice Breath: inhale, held silence, soft hissing exhale, frost crackle. */
    public static final String ICE_BREATH = "water.ice_breath";
    /** Water Spout: deep rotating rumble with a hollow core, a seamless loop. */
    public static final String SPOUT_LOOP = "water.spout_loop";
    /** Healing: the one non-percussive cue, a soft sustained chime with a watery shimmer. */
    public static final String HEALING = "water.healing";
    /** Bloodbending: a low wet pulse at heartbeat tempo, a seamless loop. */
    public static final String BLOODBENDING = "water.bloodbending";
    /** The full moon rising (played by Plan A's LunarEvents). */
    public static final String FULL_MOON = "water.full_moon";

    public static final List<String> HERO = List.of(RELEASE, ICE_FREEZE, WHIP, ICE_BREATH,
            SPOUT_LOOP, HEALING, BLOODBENDING, FULL_MOON);

    // --- shared ability palette (ids as WaterSoundCues.Cue plays them) ----------------------
    public static final String DRAW = "water.draw";
    /** Loop. */
    public static final String HOLD_SLOSH = "water.hold_slosh";
    public static final String IMPACT = "water.impact";
    /** Loop. */
    public static final String STREAM_LOOP = "water.stream_loop";
    public static final String ICE_SHATTER = "water.ice_shatter";
    public static final String ICE_GROAN = "water.ice_groan";
    public static final String CREEPING_ICE = "water.creeping_ice";
    /** Loop: the ice sled's scraping hiss. */
    public static final String SLED = "water.sled";
    public static final String STEAM = "water.steam";
    public static final String PLANT = "water.plant";
    public static final String PLANT_WITHER = "water.plant_wither";
    public static final String FROST_SPREAD = "water.frost_spread";

    public static final List<String> PALETTE = List.of(DRAW, HOLD_SLOSH, IMPACT, STREAM_LOOP,
            ICE_SHATTER, ICE_GROAN, CREEPING_ICE, SLED, STEAM, PLANT, PLANT_WITHER, FROST_SPREAD);

    // ======================================================================================
    // EXTENSION POINT (lane-water-gear): item and culture cue ids (water spec sections 5 and 6)
    // are appended to this list by the gear lane, which also generates and registers their audio.
    // Ids must start with "water.item." or "water.ice_dodging."; all() includes them, so
    // WaterSounds registers them with no further change.
    // ======================================================================================
    public static final List<String> ITEM_AND_CULTURE = List.of(
            "water.item.water_skin_fill",
            "water.item.spring_draw",
            "water.item.vial_revive",
            "water.item.battle_club_disarm",
            "water.item.jaw_blade_sense",
            "water.item.boomerang_throw",
            "water.item.boomerang_catch",
            "water.item.flower_star_throw",
            "water.item.flower_star_shatter",
            "water.item.tangle_mine_arm",
            "water.item.tangle_mine_burst",
            "water.item.pump_spray",
            "water.item.wolf_shield_thrust",
            "water.item.betrothal_carve",
            "water.item.betrothal_bond",
            "water.item.betrothal_partner_fell",
            "water.item.skiff_paddle",
            "water.ice_dodging.start",
            "water.ice_dodging.collision",
            "water.ice_dodging.finish",
            "water.ice_dodging.mark");

    /** Family beats that play a hero sound (sounds.json references the hero event). */
    public static final Map<String, String> HERO_REFERENCES;

    static {
        Map<String, String> refs = new LinkedHashMap<>();
        refs.put("water.water_whip.release", WHIP);
        refs.put("water.water_spout.loop", SPOUT_LOOP);
        refs.put("water.healing.release", HEALING);
        refs.put("water.bloodbending.loop", BLOODBENDING);
        HERO_REFERENCES = Collections.unmodifiableMap(refs);
    }

    /** Ability cues whose clip is a seamless loop (generated with the loop option). */
    public static final List<String> LOOPS;

    static {
        List<String> loops = new ArrayList<>(List.of(SPOUT_LOOP, BLOODBENDING, HOLD_SLOSH, STREAM_LOOP, SLED));
        for (String root : FAMILIES) loops.add("water." + root + ".loop");
        LOOPS = Collections.unmodifiableList(loops);
    }

    /**
     * Layering: cues that {@code WaterSoundPlayer} fires together with their primary cue in the same tick
     * (sounds.json alternatives are picked one at a time, never layered). Only where a second generated
     * sound adds something the primary does not carry.
     */
    public static final Map<String, List<String>> LAYERS = Map.of(
            // Ice Prison seals: the freeze crackle, then the structural groan of a whole dome of ice.
            "water.ice_prison.release", List.of(ICE_GROAN),
            // Pakku's counter is three phases in one exchange: the flash freeze with a hiss of steam.
            "water.phase_change.release", List.of(STEAM));

    public static String familyCue(String root, String phase) {
        if (!FAMILIES.contains(root)) throw new IllegalArgumentException("unknown water family " + root);
        if (!PHASES.contains(phase)) throw new IllegalArgumentException("unknown sound phase " + phase);
        return "water." + root + "." + phase;
    }

    public static List<String> familyCues() {
        List<String> out = new ArrayList<>(FAMILIES.size() * PHASES.size());
        for (String root : FAMILIES) {
            for (String phase : PHASES) out.add("water." + root + "." + phase);
        }
        return Collections.unmodifiableList(out);
    }

    /** The ability cues this lane generates or references: hero, palette, family. */
    public static List<String> abilityCues() {
        List<String> out = new ArrayList<>(HERO);
        out.addAll(PALETTE);
        out.addAll(familyCues());
        return Collections.unmodifiableList(out);
    }

    /** Hero, then palette, then family, then item/culture cues: the registration order. */
    public static List<String> all() {
        List<String> out = new ArrayList<>(abilityCues());
        out.addAll(ITEM_AND_CULTURE);
        return Collections.unmodifiableList(out);
    }

    public static List<String> layersOf(String cue) {
        return LAYERS.getOrDefault(cue, List.of());
    }

    public static boolean isLoop(String cue) {
        return LOOPS.contains(cue);
    }

    /**
     * The OGG name under {@code sounds/water/} for a generated ability cue:
     * {@code water.ice_spear.impact -> ice_spear_impact}, {@code water.spout_loop -> spout_loop}.
     */
    public static String fileName(String cue) {
        if (!all().contains(cue)) throw new IllegalArgumentException("not a water cue: " + cue);
        if (HERO_REFERENCES.containsKey(cue)) {
            throw new IllegalArgumentException(cue + " plays the hero " + HERO_REFERENCES.get(cue) + ", it has no file");
        }
        return cue.substring("water.".length()).replace('.', '_');
    }

    /** {@code water.spout_loop -> spout_loop}: the OGG name of a hero cue. */
    public static String heroFileName(String heroCue) {
        if (!HERO.contains(heroCue)) throw new IllegalArgumentException("not a hero cue: " + heroCue);
        return fileName(heroCue);
    }
}
