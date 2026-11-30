package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Every water sound event, ids {@code avatarbending:water.<name>} (Plan B registers them, master
 * spec 10.1 vanilla-first). Plan A's LunarEvents looks up {@code water.full_moon} by id so it
 * compiles before Plan B exists.
 */
public final class WaterSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    private WaterSounds() {}
}
