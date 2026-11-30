package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.SeismicDucking;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Earth spec 8: every other ambient sound is ducked while the local player's seismic sense is on,
 * so the overlay reads as a different sense rather than a HUD. Forge's {@link PlaySoundEvent} sees
 * each sound as it starts; a ducked one is wrapped in a {@link DuckedSoundInstance} at
 * {@link SeismicDucking#DUCKED_VOLUME}. Bending, UI, voice, the sense's own cues and tickable sounds
 * are left alone ({@link SeismicDucking#ducks}). Client-only, self-contained: no other class is
 * touched.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class SeismicSoundDucker {
    private SeismicSoundDucker() {}

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || sound instanceof DuckedSoundInstance) return;
        boolean ducks = SeismicDucking.ducks(ClientSeismicState.model().active(), sound.getSource().getName(),
                sound instanceof TickableSoundInstance, sound.getLocation().toString());
        if (ducks) event.setSound(new DuckedSoundInstance(sound, SeismicDucking.DUCKED_VOLUME));
    }
}
