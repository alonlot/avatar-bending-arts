package com.avatarbending.sound;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.core.sound.FireCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Plays a {@link FireCueTable} cue: every layer of the cue, together, each at its own volume and pitch,
 * delayed layers a bounded number of server ticks later. One cue name per ability beat; the table
 * owns the layers (CONTROLLER_RULES: layering is done in code, never in {@code sounds.json}).
 *
 * <p><b>Server side only.</b> A client {@link Level} plays nothing (the sound packet from the server is
 * the one everybody hears; a client-side play would double it and could never be delayed safely) and
 * logs an error. Callers pass the {@link Level} they already hold.
 *
 * <p>A layer's {@code soundId} is resolved against the sound-event registry at play time, so a custom
 * {@code avatarbending:fire.<name>} layer starts working the moment that event is registered. An unknown
 * cue or an unresolvable layer logs at ERROR (once per cue+layer, every occurrence counted in
 * {@link #failureCount()}), plays nothing for that layer, and never throws.
 */
public final class FireCues {
    private FireCues() {}

    private static final AtomicInteger FAILURES = new AtomicInteger();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    /** How many cue or layer lookups have failed since start-up (every failure counts; only the first of each logs). */
    public static int failureCount() {
        return FAILURES.get();
    }

    // ------------------------------------------------------------------ resolution

    /** The registered sound event for {@code soundId}, or empty if the id is malformed or not registered. */
    public static Optional<SoundEvent> resolve(String soundId) {
        if (!SoundLayer.validId(soundId)) return Optional.empty();
        ResourceLocation id = new ResourceLocation(soundId);
        if (!ForgeRegistries.SOUND_EVENTS.containsKey(id)) return Optional.empty();
        return Optional.ofNullable(ForgeRegistries.SOUND_EVENTS.getValue(id));
    }

    // ------------------------------------------------------------------ play by cue name

    /** The cue at the entity's block (centre), as {@link SoundSource#PLAYERS}. */
    public static void play(Level level, Entity at, String cue) {
        play(level, at, cue, 1f);
    }

    /** As {@link #play(Level, Entity, String)} with every layer's pitch multiplied by {@code pitchScale} (charge-dependent cues). */
    public static void play(Level level, Entity at, String cue, float pitchScale) {
        BlockPos pos = at.blockPosition();
        play(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cue, SoundSource.PLAYERS, pitchScale);
    }

    /** The cue at a block (centre) with an explicit source ({@link SoundSource#BLOCKS} for block events). */
    public static void play(Level level, BlockPos pos, String cue, SoundSource source) {
        play(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cue, source, 1f);
    }

    /** The cue at an exact point, as {@link SoundSource#PLAYERS}. */
    public static void play(Level level, Vec3 at, String cue) {
        play(level, at.x, at.y, at.z, cue, SoundSource.PLAYERS, 1f);
    }

    /** The cue at an exact point with an explicit source. */
    public static void play(Level level, Vec3 at, String cue, SoundSource source) {
        play(level, at.x, at.y, at.z, cue, source, 1f);
    }

    /** The master overload every other one delegates to. */
    public static void play(Level level, double x, double y, double z, String cueName, SoundSource source,
                            float pitchScale) {
        if (!(level instanceof ServerLevel serverLevel)) {
            fail("client:" + cueName, "FireCues.play(\"" + cueName
                    + "\") called on a client level: cues are server-side only");
            return;
        }
        Optional<SoundCue> cue = FireCueTable.cue(cueName);
        if (cue.isEmpty()) {
            fail("cue:" + cueName, "unknown fire sound cue \"" + cueName + "\": nothing played");
            return;
        }
        for (SoundLayer layer : cue.get().layers()) {
            SoundLayer scaled = layer.withPitchScale(pitchScale);
            int delay = scaled.boundedDelay();
            if (delay == 0) {
                playLayer(serverLevel, x, y, z, cueName, scaled, source);
            } else {
                DelayedSounds.schedule(serverLevel, delay,
                        () -> playLayer(serverLevel, x, y, z, cueName, scaled, source));
            }
        }
    }

    // ------------------------------------------------------------------ play attached to an entity

    /**
     * The cue ATTACHED to {@code entity}: every layer is sent with {@code Level#playSound(Player, Entity, ...)}
     * (1.20.1: {@code ServerLevel#playSeededSound(Player, Entity, Holder, SoundSource, float, float, long)}, which
     * sends a {@code ClientboundSoundEntityPacket}), so the client moves the sound with the entity and stops it
     * itself when the entity is removed. For a cue that must stay with something that moves (a jet's thrust, a
     * thrown disc's hum, a held charge). Delayed layers wait in {@link DelayedSounds} like any other and are
     * skipped if the entity has been removed, or has left this level, by the time they are due.
     */
    public static void playAttached(Level level, Entity entity, String cueName, SoundSource source, float pitchScale) {
        if (!(level instanceof ServerLevel serverLevel)) {
            fail("client:" + cueName, "FireCues.playAttached(\"" + cueName
                    + "\") called on a client level: cues are server-side only");
            return;
        }
        Optional<SoundCue> cue = FireCueTable.cue(cueName);
        if (cue.isEmpty()) {
            fail("cue:" + cueName, "unknown fire sound cue \"" + cueName + "\": nothing played");
            return;
        }
        for (SoundLayer layer : cue.get().layers()) {
            SoundLayer scaled = layer.withPitchScale(pitchScale);
            int delay = scaled.boundedDelay();
            if (delay == 0) {
                playLayerAttached(serverLevel, entity, cueName, scaled, source);
            } else {
                DelayedSounds.schedule(serverLevel, delay, () -> {
                    if (entity.isRemoved() || entity.level() != serverLevel) return; // nothing left to attach to
                    playLayerAttached(serverLevel, entity, cueName, scaled, source);
                });
            }
        }
    }

    /** As {@link #playAttached(Level, Entity, String, SoundSource, float)} as {@link SoundSource#PLAYERS} at normal pitch. */
    public static void playAttached(Level level, Entity entity, String cueName) {
        playAttached(level, entity, cueName, SoundSource.PLAYERS, 1f);
    }

    // ------------------------------------------------------------------ play by ability beat

    /**
     * The cue the table names for {@code abilityId}'s {@code beat} (the variant's own, else its family
     * root's), played at the entity. Silent, without an error, when the ability simply has no such
     * beat: callers that fire for every ability (the charge hook, a shared construct) rely on that.
     *
     * @return true if a cue was found and played
     */
    public static boolean playBeat(Level level, Entity at, String abilityId, Beat beat, float pitchScale) {
        Optional<String> cue = FireCueTable.beatCue(abilityId, beat);
        if (cue.isEmpty()) return false;
        play(level, at, cue.get(), pitchScale);
        return true;
    }

    public static boolean playBeat(Level level, Entity at, String abilityId, Beat beat) {
        return playBeat(level, at, abilityId, beat, 1f);
    }

    /** As {@link #playBeat(Level, Entity, String, Beat)} at an exact point. */
    public static boolean playBeat(Level level, Vec3 at, String abilityId, Beat beat) {
        Optional<String> cue = FireCueTable.beatCue(abilityId, beat);
        if (cue.isEmpty()) return false;
        play(level, at, cue.get());
        return true;
    }

    /** As {@link #playBeat(Level, Vec3, String, Beat)}, falling back to {@code fallbackCue} when the ability has no such beat. */
    public static void playBeatOr(Level level, Vec3 at, String abilityId, Beat beat, String fallbackCue) {
        if (!playBeat(level, at, abilityId, beat)) play(level, at, fallbackCue);
    }

    // ------------------------------------------------------------------ internals

    private static void playLayer(ServerLevel level, double x, double y, double z, String cueName,
                                  SoundLayer layer, SoundSource source) {
        Optional<SoundEvent> event = resolve(layer.soundId());
        if (event.isEmpty()) {
            fail("layer:" + cueName + "|" + layer.soundId(), "fire sound cue \"" + cueName + "\": layer sound \""
                    + layer.soundId() + "\" is not a registered sound event: layer skipped");
            return;
        }
        level.playSound(null, x, y, z, event.get(), source, layer.volume(), layer.pitch());
    }

    private static void playLayerAttached(ServerLevel level, Entity entity, String cueName,
                                          SoundLayer layer, SoundSource source) {
        Optional<SoundEvent> event = resolve(layer.soundId());
        if (event.isEmpty()) {
            fail("layer:" + cueName + "|" + layer.soundId(), "fire sound cue \"" + cueName + "\": layer sound \""
                    + layer.soundId() + "\" is not a registered sound event: layer skipped");
            return;
        }
        level.playSound(null, entity, event.get(), source, layer.volume(), layer.pitch());
    }

    private static void fail(String key, String message) {
        FAILURES.incrementAndGet();
        if (REPORTED.add(key)) AvatarBending.LOGGER.error(message);
    }
}
