package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterSoundCatalog;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every Water sound event, one per {@link WaterSoundCatalog#all()} id, registered under
 * {@code avatarbending:<cue>}. The sounds themselves are data in {@code assets/avatarbending/sounds.json}
 * (water entries written by {@code build_scripts/water/generate_water_sounds.py}; the audio is under
 * {@code sounds/water/}). Plan A's LunarEvents looks up {@code water.full_moon} by id. This class is the
 * ONLY place water sound events are registered (a duplicate registry name crashes startup).
 */
public final class WaterSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    private static final Map<String, RegistryObject<SoundEvent>> BY_CUE = new LinkedHashMap<>();

    static {
        for (String cue : WaterSoundCatalog.all()) {
            BY_CUE.put(cue, SOUNDS.register(cue,
                    () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(AvatarBending.MODID, cue))));
        }
    }

    public static final RegistryObject<SoundEvent> RELEASE = BY_CUE.get(WaterSoundCatalog.RELEASE);
    public static final RegistryObject<SoundEvent> ICE_FREEZE = BY_CUE.get(WaterSoundCatalog.ICE_FREEZE);
    public static final RegistryObject<SoundEvent> WHIP = BY_CUE.get(WaterSoundCatalog.WHIP);
    public static final RegistryObject<SoundEvent> ICE_BREATH = BY_CUE.get(WaterSoundCatalog.ICE_BREATH);
    public static final RegistryObject<SoundEvent> SPOUT_LOOP = BY_CUE.get(WaterSoundCatalog.SPOUT_LOOP);
    public static final RegistryObject<SoundEvent> HEALING = BY_CUE.get(WaterSoundCatalog.HEALING);
    public static final RegistryObject<SoundEvent> BLOODBENDING = BY_CUE.get(WaterSoundCatalog.BLOODBENDING);
    public static final RegistryObject<SoundEvent> FULL_MOON = BY_CUE.get(WaterSoundCatalog.FULL_MOON);

    private WaterSounds() {}

    /** The registered event of a catalog cue; {@link IllegalArgumentException} for an unknown cue. */
    public static SoundEvent get(String cue) {
        RegistryObject<SoundEvent> event = BY_CUE.get(cue);
        if (event == null) throw new IllegalArgumentException("unknown water sound cue " + cue);
        return event.get();
    }

    public static ResourceLocation id(String cue) {
        return new ResourceLocation(AvatarBending.MODID, cue);
    }

    public static Map<String, RegistryObject<SoundEvent>> all() {
        return Collections.unmodifiableMap(BY_CUE);
    }
}
