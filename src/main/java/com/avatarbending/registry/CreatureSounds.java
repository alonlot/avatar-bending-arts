package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.CreatureSoundCatalog;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The creature sound catalog (creatures lane; its own catalog by the coordinator's assignment).
 * One event per {@link CreatureSoundCatalog#all()} cue. Audio and {@code sounds.json} entries are
 * written by {@code build_scripts/creatures/generate_creature_sounds.py}.
 */
public final class CreatureSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    private static final Map<String, RegistryObject<SoundEvent>> BY_CUE = new LinkedHashMap<>();

    static {
        for (String cue : CreatureSoundCatalog.all()) {
            BY_CUE.put(cue, SOUNDS.register(cue, () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.tryBuild(AvatarBending.MODID, cue))));
        }
    }

    private CreatureSounds() {}

    /** The registered event of a cue; {@link IllegalArgumentException} for an unknown cue. */
    public static SoundEvent get(String cue) {
        RegistryObject<SoundEvent> event = BY_CUE.get(cue);
        if (event == null) throw new IllegalArgumentException("unknown creature sound cue " + cue);
        return event.get();
    }

    public static Map<String, RegistryObject<SoundEvent>> all() {
        return Collections.unmodifiableMap(BY_CUE);
    }
}
