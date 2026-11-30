package com.avatarbending.sound;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * The kiai shout a firebender lets out on a signature move (lane-fire; Fish Audio lines, see
 * {@code build_scripts/generate_fire_shouts.py}). Played on {@link SoundSource#VOICE}, so players who do
 * not want voices turn them off with vanilla's Voice/Speech slider. Server side; an ability with no
 * shout, or a shout whose event is not registered, plays nothing.
 */
public final class FireShouts {
    private FireShouts() {}

    /** Ability id -> shout event path. One short line per signature move (the TTS budget is small). */
    public static final Map<String, String> SHOUTS = Map.of(
            "avatarbending:lightning", "fire_shout.lightning_low",
            "avatarbending:blazing_ring", "fire_shout.blazing_ring_low",
            "avatarbending:jet_propulsion", "fire_shout.jet_propulsion_low",
            "avatarbending:fire_breathing", "fire_shout.fire_breathing_low");

    public static final float VOLUME = 1.0f;

    /** Plays {@code abilityId}'s shout from the caster; returns whether a shout was played. */
    public static boolean play(ServerLevel level, Player caster, String abilityId) {
        String path = SHOUTS.get(abilityId);
        if (path == null) return false;
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(AvatarBending.MODID, path));
        if (event == null) return false;
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), event, SoundSource.VOICE, VOLUME,
                0.95f + level.random.nextFloat() * 0.1f);
        return true;
    }
}
