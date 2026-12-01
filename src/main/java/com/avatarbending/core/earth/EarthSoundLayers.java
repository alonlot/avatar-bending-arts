package com.avatarbending.core.earth;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tier 2 composites (master spec 10.1): extra vanilla sound events played at the same instant as
 * a cue's own primary, with their own volume and pitch multipliers. Played by
 * {@code registry.EarthSounds.play}. CONTROLLER_RULES: layering is done in code, never by a
 * {@code sounds.json} list (a list is a random choice).
 *
 * <p><b>STUB created by Plan 3B Task 1 (ruling P-29).</b> Plan 3D owns this class: it replaces
 * {@link #STUB_BY_CUE} with its per-cue layer table and adds the {@code sounds.json} primaries.
 * Until then no earth cue has a {@code sounds.json} primary, so every name gets one vanilla
 * stone/gravel layer chosen by its cue suffix, which keeps the abilities audible.
 */
public final class EarthSoundLayers {

    public record Layer(String event, float volume, float pitch) {}

    /** Stub layers by cue suffix (earth spec 8: grind windup, dry crack release, gravel impact,
     *  rumbling loop). Anything else (hero, extra, moment names) gets {@link #STUB_DEFAULT}. */
    private static final Map<String, Layer> STUB_BY_CUE = Map.of(
            "windup", new Layer("minecraft:block.stone.place", 0.8f, 0.6f),
            "release", new Layer("minecraft:block.stone.break", 1.0f, 0.8f),
            "impact", new Layer("minecraft:block.gravel.break", 0.9f, 0.9f),
            "loop", new Layer("minecraft:block.gravel.step", 0.6f, 0.6f));
    private static final Layer STUB_DEFAULT = new Layer("minecraft:block.stone.break", 1.0f, 0.7f);

    private EarthSoundLayers() {}

    public static List<Layer> of(String name) {
        // The equipment lane's item, lesson and badgermole cues (MOMENTS) have their own generated
        // primaries (ruling G-4): a stone-break stub layer under a coin's ting or a fan's clack is wrong.
        if (EarthSoundNames.MOMENTS.contains(name)) return List.of();
        int dot = name.lastIndexOf('.');
        String cue = dot >= 0 ? name.substring(dot + 1) : name;
        return List.of(STUB_BY_CUE.getOrDefault(cue, STUB_DEFAULT));
    }

    public static Map<String, List<Layer>> all() {
        Map<String, List<Layer>> out = new LinkedHashMap<>();
        for (String name : EarthSoundNames.all()) out.put(name, of(name));
        return out;
    }
}
