package com.avatarbending.core.sound;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * One sound inside a {@link SoundCue}: a registry id (a plain {@code "namespace:path"} string, so this
 * class stays free of Minecraft types and unit-testable), its volume and pitch, and how many server
 * ticks after the cue starts it plays.
 *
 * <p>The id is deliberately a string: {@code "minecraft:entity.blaze.shoot"} today, and later a
 * custom {@code "avatarbending:fire.<name>"} event for the cues that get generated audio. The
 * Minecraft-side resolver ({@code com.avatarbending.sound.FireCues}) turns it into a
 * {@code SoundEvent} at play time and logs an error for one that is not registered.
 *
 * <p>Not validated on construction (a bad table entry must fail a test with a readable message, not
 * crash class initialisation): {@link #problems()} lists what is wrong with a layer.
 */
public record SoundLayer(String soundId, float volume, float pitch, int delayTicks) {

    /** Vanilla's audible pitch range; outside it the engine clamps, so the table never asks for it. */
    public static final float MIN_PITCH = 0.5f;
    public static final float MAX_PITCH = 2.0f;
    /** Loudest a single layer may be (vanilla volume above 1.0 only widens the audible range). */
    public static final float MAX_VOLUME = 2.0f;
    /** A delayed layer is scheduled on the server; this bounds the queue's lifetime per layer. */
    public static final int MAX_DELAY_TICKS = 40;

    /** ResourceLocation syntax: namespace {@code [a-z0-9_.-]}, path {@code [a-z0-9_./-]}. */
    private static final Pattern RESOURCE_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    /** True when {@code id} is a syntactically valid {@code namespace:path} resource id. */
    public static boolean validId(String id) {
        return id != null && RESOURCE_ID.matcher(id).matches();
    }

    /** What is wrong with this layer; empty when it is fine to play. */
    public List<String> problems() {
        List<String> out = new ArrayList<>();
        if (!validId(soundId)) out.add("soundId is not a valid namespace:path id: " + soundId);
        if (!(volume > 0f && volume <= MAX_VOLUME)) out.add("volume outside (0, " + MAX_VOLUME + "]: " + volume);
        if (!(pitch >= MIN_PITCH && pitch <= MAX_PITCH)) {
            out.add("pitch outside [" + MIN_PITCH + ", " + MAX_PITCH + "]: " + pitch);
        }
        if (delayTicks < 0 || delayTicks > MAX_DELAY_TICKS) {
            out.add("delayTicks outside [0, " + MAX_DELAY_TICKS + "]: " + delayTicks);
        }
        return out;
    }

    /** This layer with its pitch multiplied by {@code scale} (charge-dependent cues), clamped to the audible range. */
    public SoundLayer withPitchScale(float scale) {
        if (scale == 1f) return this;
        return new SoundLayer(soundId, volume, clampPitch(pitch * scale), delayTicks);
    }

    /** {@code pitch} clamped to [{@link #MIN_PITCH}, {@link #MAX_PITCH}]; NaN becomes 1. */
    public static float clampPitch(float pitch) {
        if (Float.isNaN(pitch)) return 1f;
        return Math.max(MIN_PITCH, Math.min(MAX_PITCH, pitch));
    }

    /** The delay actually used at play time: always inside [0, {@link #MAX_DELAY_TICKS}]. */
    public int boundedDelay() {
        return Math.max(0, Math.min(MAX_DELAY_TICKS, delayTicks));
    }
}
