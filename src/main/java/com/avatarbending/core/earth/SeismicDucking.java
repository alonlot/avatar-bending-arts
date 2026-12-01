package com.avatarbending.core.earth;

import java.util.Set;

/**
 * Earth spec 8: "with all other ambient sound ducked while [seismic sense] is active, so the
 * overlay reads as a different sense rather than a HUD". Pure rule over a sound's category name
 * ({@code SoundSource.getName()}), whether it is tickable, and its full event id.
 */
public final class SeismicDucking {
    public static final float DUCKED_VOLUME = 0.25f;

    /**
     * Bending (players), UI (master) and voice chat are never ducked. Nor are music and records:
     * the game stops and polls those by INSTANCE identity ({@code SoundManager.stop/isActive} on the
     * instance it started), which a wrapped instance would break (a record that never stops when its
     * jukebox is broken, a second music track over the first).
     */
    private static final Set<String> KEPT_SOURCES = Set.of("players", "master", "voice", "music", "record");

    private SeismicDucking() {}

    public static boolean ducks(boolean senseActive, String sourceName, boolean tickable, String soundId) {
        if (!senseActive || tickable) return false;
        if (sourceName == null || KEPT_SOURCES.contains(sourceName)) return false;
        if (soundId != null && (soundId.startsWith("avatarbending:earth.seismic_sense.")
                || soundId.equals("avatarbending:earth.hero.seismic_pulse"))) return false;
        return true;
    }

    public static float volume(float original, boolean ducked) {
        if (!Float.isFinite(original) || original <= 0f) return 0f;
        return ducked ? original * DUCKED_VOLUME : original;
    }
}
