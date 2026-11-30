package com.avatarbending.sound.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.registry.WaterSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Plays a Water cue from the server, plus its layers ({@link WaterSoundCatalog#LAYERS}) in the same tick.
 * Server only: {@code playSound(null, ...)} broadcasts to every nearby client, so calling this on the client
 * would double the sound; on the client it does nothing.
 *
 * <p>Ability code (Plan D) plays every beat through here, e.g.
 * {@code WaterSoundPlayer.play(level, x, y, z, WaterSoundCatalog.familyCue("water_whip", "release"), 1f, 1f)},
 * and {@link WaterSoundCatalog#ICE_FREEZE} on every R-press freeze. Unknown cues throw
 * {@link IllegalArgumentException} (a typo fails a test instead of shipping silence).
 */
public final class WaterSoundPlayer {
    /** Layers sit slightly under the primary cue so the primary keeps its identity. */
    public static final float LAYER_VOLUME = 0.8f;

    private WaterSoundPlayer() {}

    public static void play(Level level, double x, double y, double z, String cue, float volume, float pitch) {
        if (level.isClientSide) return;
        level.playSound(null, x, y, z, WaterSounds.get(cue), SoundSource.PLAYERS, volume, pitch);
        for (String layer : WaterSoundCatalog.layersOf(cue)) {
            level.playSound(null, x, y, z, WaterSounds.get(layer), SoundSource.PLAYERS,
                    volume * LAYER_VOLUME, pitch);
        }
    }

    public static void play(Entity at, String cue) {
        play(at.level(), at.getX(), at.getY(), at.getZ(), cue, 1.0f, 1.0f);
    }

    /** {@code play(level, x, y, z, familyCue(root, phase), volume, 1)}. */
    public static void playFamily(Level level, double x, double y, double z, String root, String phase, float volume) {
        play(level, x, y, z, WaterSoundCatalog.familyCue(root, phase), volume, 1.0f);
    }
}
