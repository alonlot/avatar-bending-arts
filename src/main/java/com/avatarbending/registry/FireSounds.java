package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The 51 generated fire sound events (44 ability cues, 4 world cues, 3 combustion cues) and the fire kiai shouts (Plan 1E Task 12; the plan's {@code ModSounds}, named per Ruling R12).
 * One event per generated file: {@code avatarbending:fire.<cue>} plays
 * {@code assets/avatarbending/sounds/fire/<cue>.ogg} through {@code sounds.json}. The names are the
 * manifest's ({@code build_scripts/fire_sounds_manifest.json}); {@code FireSoundAssetsTest} keeps this list,
 * the files and {@code sounds.json} in step with it. The cue table ({@code FireCueTable}) plays these through
 * {@code FireCues} by id string; nothing needs the {@code RegistryObject}s, so none are kept.
 *
 * <p>Variable-range events: the volume of a layer sets how far it carries, like vanilla's own effects.
 */
public final class FireSounds {
    private FireSounds() {}

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    /** Manifest cue names; each becomes the event {@code fire.<name>}. Keep in step with the manifest. */
    static final String[] CUE_NAMES = {
            "fire_fists_release", "fire_fists_charge_hold", "fire_fists_charged_release",
            "fireball_impact", "fire_stream_release", "fire_stream_roar",
            "fire_stream_track_release", "fireball_barrage_jab", "fireball_barrage_volley",
            "fire_dart_impact", "fireball_barrage_scatter_release", "flame_knives_slash",
            "flame_knives_blowtorch_loop", "flame_knives_metal_melt", "flame_knives_heat_touch",
            "blazing_ring_sweep", "blazing_ring_sun_warrior_release", "fire_whip_crack",
            "fire_whip_barrage_release", "fire_blade_slash", "fire_blade_disc_throw",
            "fire_blade_disc_hum", "flame_shield_raise", "flame_shield_crackle",
            "flame_shield_deflect", "flame_shield_wall_place", "flame_shield_sphere_whoosh",
            "leg_forms_somersault", "leg_forms_dropkick", "leg_forms_fire_bomb",
            "flame_charge_launch", "flame_charge_impact", "flame_charge_recoil",
            "jet_propulsion_launch", "jet_propulsion_thrust", "jet_air_walk_step",
            "jet_wall_run", "fire_breathing_inhale", "fire_breathing_exhale",
            "fire_breathing_wall", "fire_breathing_smoke", "lightning_charge",
            "lightning_strike", "lightning_redirect",
            // world (lane-fire run 2): the Ran and Shaw rite, the awakening brazier, the Dancing Dragon
            "ran_shaw_roar", "ran_shaw_rainbow_fire", "awakening", "dancing_dragon_complete",
            // combustion (lane-combustion run 3): charge whine, supersonic crack, fireball boom
            "combustion_charge", "combustion_release", "combustion_explosion"
    };

    /** Handles to the Combustion events (registered by the CUE_NAMES loop below; resolved lazily). */
    public static final RegistryObject<SoundEvent> COMBUSTION_CHARGE = handle("combustion_charge");
    public static final RegistryObject<SoundEvent> COMBUSTION_RELEASE = handle("combustion_release");
    public static final RegistryObject<SoundEvent> COMBUSTION_EXPLOSION = handle("combustion_explosion");

    private static RegistryObject<SoundEvent> handle(String cue) {
        return RegistryObject.create(new ResourceLocation(AvatarBending.MODID, "fire." + cue),
                ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);
    }

    /**
     * Kiai shouts (Fish Audio TTS, {@code build_scripts/fire_shouts_manifest.json}); each becomes the event
     * {@code fire_shout.<name>} playing {@code sounds/fire_shouts/<name>.ogg}. {@code FireShoutAssetsTest}
     * keeps this list, the files and {@code sounds.json} in step with that manifest.
     */
    static final String[] SHOUT_NAMES = {
            "lightning_low", "blazing_ring_low", "jet_propulsion_low", "fire_breathing_low"
    };

    static {
        for (String name : SHOUT_NAMES) {
            SOUNDS.register("fire_shout." + name, () -> SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(AvatarBending.MODID, "fire_shout." + name)));
        }
        for (String name : CUE_NAMES) {
            SOUNDS.register("fire." + name, () -> SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(AvatarBending.MODID, "fire." + name)));
        }
    }

    /** One appended line in {@code AvatarBending}'s constructor hooks this onto the mod event bus. */
    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
