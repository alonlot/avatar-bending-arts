package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;

/**
 * Plays the {@code avatarbending:water.*} sound events Plan B registered in {@code WaterSounds}
 * (every one a generated sound, see {@code core/water/WaterSoundCatalog}). Looked up by id, not by
 * {@code WaterSounds} field, so this compiles independently of Plan B's field names; a cue Plan B
 * did not register falls back to the retuned vanilla event named here and is logged ONCE at error
 * level (CONTROLLER_RULES: silent degradation is how features ship inert). Spec section 7: water
 * swells (draw, release surge), ice is its own palette (the freeze crackle on every R press).
 */
public final class WaterSoundCues {
    /** The seven ability hero cues of ruling P-9 (full_moon belongs to Plan A's LunarEvents). */
    static final Set<String> HERO = Set.of("water.release", "water.ice_freeze", "water.whip",
            "water.ice_breath", "water.spout_loop", "water.healing", "water.bloodbending");

    public enum Cue {
        DRAW("water.draw", SoundEvents.BUCKET_FILL, 0.8f),
        RELEASE("water.release", SoundEvents.PLAYER_SPLASH, 1.0f),
        IMPACT("water.impact", SoundEvents.PLAYER_SPLASH, 1.4f),
        ICE_FREEZE("water.ice_freeze", SoundEvents.GLASS_PLACE, 1.6f),
        ICE_SHATTER("water.ice_shatter", SoundEvents.GLASS_BREAK, 1.2f),
        CREEPING_ICE("water.creeping_ice", SoundEvents.POWDER_SNOW_STEP, 1.5f),
        WHIP("water.whip", SoundEvents.BOAT_PADDLE_WATER, 1.3f),
        ICE_BREATH("water.ice_breath", SoundEvents.PLAYER_HURT_FREEZE, 0.7f),
        SPOUT_LOOP("water.spout_loop", SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 0.8f),
        SLED("water.sled", SoundEvents.HONEY_BLOCK_SLIDE, 1.4f),
        STEAM("water.steam", SoundEvents.FIRE_EXTINGUISH, 0.8f),
        PLANT("water.plant", SoundEvents.VINE_BREAK, 0.8f),
        HEALING("water.healing", SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f),
        BLOODBENDING("water.bloodbending", SoundEvents.WARDEN_HEARTBEAT, 0.8f);

        public final String path;
        final SoundEvent fallback;
        final float fallbackPitch;

        Cue(String path, SoundEvent fallback, float fallbackPitch) {
            this.path = path;
            this.fallback = fallback;
            this.fallbackPitch = fallbackPitch;
        }

        public ResourceLocation id() { return new ResourceLocation(AvatarBending.MODID, path); }

        public boolean hero() { return HERO.contains(path); }
    }

    private static final Set<ResourceLocation> LOGGED = new HashSet<>();

    private WaterSoundCues() {}

    /**
     * The registered sound event with this id, or {@code fallback} when none is registered (no
     * logging). The one registry lookup every cue in this class goes through.
     */
    public static SoundEvent resolveOr(ResourceLocation id, SoundEvent fallback) {
        if (ForgeRegistries.SOUND_EVENTS.containsKey(id)) {
            SoundEvent registered = ForgeRegistries.SOUND_EVENTS.getValue(id);
            if (registered != null) return registered;
        }
        return fallback;
    }

    public static SoundEvent resolve(Cue cue) {
        return resolve(cue.id(), cue.fallback);
    }

    /**
     * The registered sound event {@code id}, or {@code fallback} when nothing is registered under
     * it (logged once per id). Public so the fallback path stays testable once every real cue is
     * registered.
     */
    public static SoundEvent resolve(ResourceLocation id, SoundEvent fallback) {
        SoundEvent event = resolveOr(id, null);
        if (event != null) return event;
        synchronized (LOGGED) {
            if (LOGGED.add(id)) {
                AvatarBending.LOGGER.error("Water sound event {} is not registered (Plan B WaterSounds); "
                        + "falling back to {}", id, fallback.getLocation());
            }
        }
        return fallback;
    }

    /** The cue's vanilla fallback event (what {@link #resolve} returns while the cue is unregistered). */
    public static SoundEvent fallbackOf(Cue cue) { return cue.fallback; }

    /** The generic cue a family beat falls back to when {@code water.<root>.<phase>} is not registered. */
    public static Cue phaseFallback(String phase) {
        return switch (phase) {
            case "windup" -> Cue.DRAW;
            case "release" -> Cue.RELEASE;
            case "impact" -> Cue.IMPACT;
            case "loop" -> Cue.SPOUT_LOOP;
            default -> throw new IllegalArgumentException("unknown sound phase " + phase);
        };
    }

    /**
     * Plays the family beat {@code avatarbending:water.<root>.<phase>} (phases windup, release, impact,
     * loop). When that event is not registered, plays the generic cue for the phase instead
     * ({@link #phaseFallback}: windup DRAW, release RELEASE, impact IMPACT, loop SPOUT_LOOP).
     */
    public static void playFamily(ServerLevel level, Vec3 at, String root, String phase, float volume) {
        Cue generic = phaseFallback(phase);
        SoundEvent event = resolveOr(new ResourceLocation(AvatarBending.MODID, "water." + root + "." + phase), null);
        if (event == null) {
            play(level, at, generic, volume);
            return;
        }
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, 1f);
    }

    public static void play(ServerLevel level, Vec3 at, Cue cue, float volume) {
        SoundEvent event = resolve(cue);
        float pitch = event == cue.fallback ? cue.fallbackPitch : 1f;
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
    }
}
