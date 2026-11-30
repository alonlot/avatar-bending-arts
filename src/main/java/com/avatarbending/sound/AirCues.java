package com.avatarbending.sound;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plays an {@link AirCueTable} cue on the server (drift S1; built like {@link FireCues}, reusing
 * {@link SoundLayer} and {@link DelayedSounds}). A client level plays nothing. An unresolvable
 * layer logs once and is skipped; nothing here throws.
 */
public final class AirCues {
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private AirCues() {}

    /** Plays the cue named {@code name} at a point; false for an unknown name or a client level. */
    public static boolean play(Level level, Vec3 at, String name, SoundSource source) {
        Optional<SoundCue> cue = AirCueTable.cue(name);
        if (cue.isEmpty()) {
            report("cue:" + name, "unknown air sound cue \"" + name + "\": nothing played");
            return false;
        }
        return play(level, at, cue.get(), source);
    }

    /** Plays every layer of {@code cue} at a point (delayed layers later); false on a client level. */
    public static boolean play(Level level, Vec3 at, SoundCue cue, SoundSource source) {
        if (!(level instanceof ServerLevel server)) return false;
        for (SoundLayer layer : cue.layers()) {
            int delay = layer.boundedDelay();
            if (delay == 0) playLayer(server, at, cue.name(), layer, source);
            else DelayedSounds.schedule(server, delay, () -> playLayer(server, at, cue.name(), layer, source));
        }
        return true;
    }

    /** The cue named {@code name} attached to {@code entity} (moves with it). False if unknown or client side. */
    public static boolean playAttached(Level level, Entity entity, String name, SoundSource source) {
        if (!(level instanceof ServerLevel server)) return false;
        Optional<SoundCue> cue = AirCueTable.cue(name);
        if (cue.isEmpty()) {
            report("cue:" + name, "unknown air sound cue \"" + name + "\": nothing played");
            return false;
        }
        for (SoundLayer layer : cue.get().layers()) {
            Optional<SoundEvent> event = resolve(name, layer);
            event.ifPresent(e -> server.playSound(null, entity, e, source, layer.volume(), layer.pitch()));
        }
        return true;
    }

    private static void playLayer(ServerLevel level, Vec3 at, String cueName, SoundLayer layer, SoundSource source) {
        resolve(cueName, layer).ifPresent(e ->
                level.playSound(null, at.x, at.y, at.z, e, source, layer.volume(), layer.pitch()));
    }

    private static Optional<SoundEvent> resolve(String cueName, SoundLayer layer) {
        Optional<SoundEvent> event = FireCues.resolve(layer.soundId());
        if (event.isEmpty()) {
            report("layer:" + cueName + "|" + layer.soundId(), "air sound cue \"" + cueName + "\": layer \""
                    + layer.soundId() + "\" is not a registered sound event: skipped");
        }
        return event;
    }

    private static void report(String key, String message) {
        if (REPORTED.add(key)) AvatarBending.LOGGER.error(message);
    }
}
