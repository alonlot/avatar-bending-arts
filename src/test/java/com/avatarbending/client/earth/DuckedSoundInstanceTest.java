package com.avatarbending.client.earth;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DuckedSoundInstanceTest {

    private static SoundInstance fake(float volume) {
        return new SoundInstance() {
            public ResourceLocation getLocation() { return new ResourceLocation("minecraft", "ambient.cave"); }
            public WeighedSoundEvents resolve(SoundManager manager) { return null; }
            public Sound getSound() { return null; }
            public SoundSource getSource() { return SoundSource.AMBIENT; }
            public boolean isLooping() { return true; }
            public boolean isRelative() { return false; }
            public int getDelay() { return 7; }
            public float getVolume() { return volume; }
            public float getPitch() { return 0.9f; }
            public double getX() { return 1; }
            public double getY() { return 2; }
            public double getZ() { return 3; }
            public SoundInstance.Attenuation getAttenuation() { return SoundInstance.Attenuation.LINEAR; }
        };
    }

    @Test
    void volumeIsScaledEverythingElsePassesThrough() {
        SoundInstance inner = fake(0.8f);
        DuckedSoundInstance d = new DuckedSoundInstance(inner, 0.25f);
        assertEquals(0.2f, d.getVolume(), 1e-6);
        assertEquals(inner.getLocation(), d.getLocation());
        assertEquals(SoundSource.AMBIENT, d.getSource());
        assertTrue(d.isLooping());
        assertEquals(7, d.getDelay());
        assertEquals(0.9f, d.getPitch(), 1e-6);
        assertEquals(3.0, d.getZ(), 1e-9);
        assertEquals(SoundInstance.Attenuation.LINEAR, d.getAttenuation());
        assertSame(inner, d.delegate());
    }

    @Test
    void aBadFactorNeverAmplifies() {
        assertEquals(0.8f, new DuckedSoundInstance(fake(0.8f), Float.NaN).getVolume(), 1e-6);
        assertEquals(0.8f, new DuckedSoundInstance(fake(0.8f), 4f).getVolume(), 1e-6);
    }
}
