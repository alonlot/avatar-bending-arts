package com.avatarbending.client.earth;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

import java.util.concurrent.CompletableFuture;

/**
 * A non-tickable sound played quieter while seismic sense is on (earth spec 8). Everything is
 * delegated, including {@code resolve} (which picks the delegate's {@code Sound}) and Forge's
 * {@code getStream}; only {@link #getVolume} is scaled. A factor outside (0, 1] is ignored, so
 * ducking can never amplify.
 */
public final class DuckedSoundInstance implements SoundInstance {
    private final SoundInstance delegate;
    private final float factor;

    public DuckedSoundInstance(SoundInstance delegate, float factor) {
        this.delegate = delegate;
        this.factor = Float.isFinite(factor) && factor > 0f && factor <= 1f ? factor : 1f;
    }

    public SoundInstance delegate() { return delegate; }

    @Override public ResourceLocation getLocation() { return delegate.getLocation(); }
    @Override public WeighedSoundEvents resolve(SoundManager manager) { return delegate.resolve(manager); }
    @Override public Sound getSound() { return delegate.getSound(); }
    @Override public SoundSource getSource() { return delegate.getSource(); }
    @Override public boolean isLooping() { return delegate.isLooping(); }
    @Override public boolean isRelative() { return delegate.isRelative(); }
    @Override public int getDelay() { return delegate.getDelay(); }
    @Override public float getVolume() { return delegate.getVolume() * factor; }
    @Override public float getPitch() { return delegate.getPitch(); }
    @Override public double getX() { return delegate.getX(); }
    @Override public double getY() { return delegate.getY(); }
    @Override public double getZ() { return delegate.getZ(); }
    @Override public SoundInstance.Attenuation getAttenuation() { return delegate.getAttenuation(); }
    @Override public boolean canStartSilent() { return delegate.canStartSilent(); }
    @Override public boolean canPlaySound() { return delegate.canPlaySound(); }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary library, Sound sound, boolean looping) {
        return delegate.getStream(library, sound, looping);
    }
}
