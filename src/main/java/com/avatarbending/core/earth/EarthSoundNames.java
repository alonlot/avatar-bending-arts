package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every earth sound event path under the {@code avatarbending} namespace, named per
 * interfaces.md: {@code earth.<ability_family>.<cue>} and {@code earth.hero.<name>}. Pure: the
 * registry ({@code registry.EarthSounds}), the {@code sounds.json} generator and the JUnit
 * coverage tests all read this one list.
 *
 * <p>Earth spec 8: four cues per ability — windup (the low grind of stone sliding on stone),
 * release (a dry, hard crack), impact (gravel patter and skittering debris), loop (a sustained
 * grinding rumble). Every family has a hold-to-charge input (spec 3), so every family has a
 * meaningful loop — at minimum its charge hold — and all 60 are registered so Plan 3B never meets
 * a missing name.
 */
public final class EarthSoundNames {

    /** The fifteen family paths (interfaces.md; lavabending was added by ruling L-4 once built). */
    public static final List<String> FAMILIES = List.of(
            "earth_fists", "rock_column", "earth_wall", "earth_gauntlet", "earthquake_stomp",
            "slab_shackles", "mire", "earth_wave", "rock_gloves", "dust_cloud", "sand_spout",
            "seismic_sense", "metalbending", "earth_armor", "lavabending");

    public static final List<String> CUES = List.of("windup", "release", "impact", "loop");

    /** Earth spec 8's sub-art voices beyond the standard four: cable zip, cable whip crack,
     *  seismic sense's barely-there ping per detected entity, and lavabending's wet crackle as lava
     *  cools to stone (ruling L-4). */
    public static final List<String> EXTRA = List.of(
            "earth.metalbending.cable_zip",
            "earth.metalbending.cable_crack",
            "earth.seismic_sense.ping",
            "earth.lavabending.cool");

    /** Item, entity, lesson and gate moments owned by Plan 3D. */
    public static final List<String> MOMENTS = List.of(
            "earth.item.large_coin_place",
            "earth.item.large_coin_hurl",
            "earth.item.large_coin_impact",
            "earth.item.war_fan_throw",
            "earth.item.war_fan_catch",
            "earth.item.chains_throw",
            "earth.item.chains_bind",
            "earth.item.wrist_shield_lock",
            "earth.item.bracelet_tremble",
            "earth.item.lockpick",
            "earth.item.jennamite_creep",
            "earth.lesson.coin_lift",
            "earth.lesson.coin_drop",
            "earth.lesson.coin_mastered",
            "earth.badgermole.ambient",
            "earth.badgermole.hurt",
            "earth.badgermole.death",
            "earth.badgermole.sniff",
            "earth.badgermole.pacified",
            "earth.badgermole.stamp");

    /**
     * World cues owned by the earth world lane (Plan 3C + the badgermole trial, rulings W-11/W-15):
     * the earthbent gate, the chute lift pad, the awakening stone and the five-beat cavern trial.
     * Generated once each by generate_earth_sounds.py like the ability cues.
     */
    public static final List<String> WORLD = List.of(
            "earth.world.gate_open",
            "earth.world.gate_close",
            "earth.world.chute_launch",
            "earth.world.awakening",
            "earth.gate.torch_snuff",
            "earth.gate.trial_begin",
            "earth.gate.jing_full",
            "earth.gate.match",
            "earth.gate.trial_fail",
            "earth.gate.trial_complete");

    /** Ruling P-16: the eight ElevenLabs hero cues, each generated exactly once (Task 14). */
    public static final List<String> HERO = List.of(
            "earth_release", "earthquake_thud", "seismic_pulse", "metal_groan_ping",
            "earth_grind_loop", "sand_hiss", "badgermole_rumble", "neutral_jing_gate");

    private EarthSoundNames() {}

    public static String family(String family, String cue) {
        return "earth." + family + "." + cue;
    }

    public static String hero(String name) {
        return "earth.hero." + name;
    }

    /** All 102 paths: 60 family cues, 4 extras, 20 moments, 10 world cues, 8 hero cues, in that order. */
    public static List<String> all() {
        List<String> out = new ArrayList<>();
        for (String f : FAMILIES) {
            for (String c : CUES) out.add(family(f, c));
        }
        out.addAll(EXTRA);
        out.addAll(MOMENTS);
        out.addAll(WORLD);
        for (String h : HERO) out.add(hero(h));
        return Collections.unmodifiableList(out);
    }
}
