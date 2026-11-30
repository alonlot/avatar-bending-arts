package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.sound.AirCueTable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Every air sound event (ruling R-SOUND-4B, drift S2; the one air sound registry, ruling P-32):
 * {@code avatarbending:air.<name>} for each row of {@link AirCueTable}, played from
 * {@code assets/avatarbending/sounds/air/<name>.ogg} through {@code sounds.json}. Driven by the
 * table, so a new cue is one table row; lane-air-world's WORLD cues join the same table. Cues are
 * played by id string ({@code sound/AirCues}), so no {@code RegistryObject} is kept.
 * Hooked onto the mod bus by one line in the air block of {@code AvatarBending}.
 */
public final class AirSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    static {
        for (String name : AirCueTable.names()) {
            String path = AirCueTable.EVENT_PREFIX + name;
            SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(AvatarBending.MODID, path)));
        }
    }

    private AirSounds() {}
}
