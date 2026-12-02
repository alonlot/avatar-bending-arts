package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthSoundLayers;
import com.avatarbending.core.earth.EarthSoundNames;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every earth sound event (earth spec 8, master spec 10.1), named by {@link EarthSoundNames}.
 * Plan 3B plays ability cues through {@link #get(String)} + {@link #play}.
 *
 * <p><b>STUB created by Plan 3B Task 1 (ruling P-29)</b> with Plan 3D's exact API (3D plan Task 1
 * Step 6). Plan 3D extends it in place: its named handles ({@code LARGE_COIN_PLACE}, ...), the
 * {@code sounds.json} primaries and the real {@link EarthSoundLayers} table. Until then the events
 * are registered without a {@code sounds.json} entry (a client logs "unknown soundEvent" once per
 * name) and only the stub vanilla layer is heard. Registered on the mod bus in
 * {@code AvatarBending}; 3D must not add a second {@code SOUNDS.register(modBus)} line.
 */
public final class EarthSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    /** Declared first: named handles (Plan 3D) read it during class initialisation. */
    private static final Map<String, RegistryObject<SoundEvent>> BY_NAME = registerAll();

    // Named handles for Plan 3D's item, entity, lesson and gate moments (EarthSoundNames.MOMENTS).
    public static final RegistryObject<SoundEvent> LOCKPICK = get("earth.item.lockpick");
    public static final RegistryObject<SoundEvent> BRACELET_TREMBLE = get("earth.item.bracelet_tremble");
    public static final RegistryObject<SoundEvent> JENNAMITE_CREEP = get("earth.item.jennamite_creep");
    public static final RegistryObject<SoundEvent> COIN_LIFT = get("earth.lesson.coin_lift");
    public static final RegistryObject<SoundEvent> COIN_DROP = get("earth.lesson.coin_drop");
    public static final RegistryObject<SoundEvent> COIN_MASTERED = get("earth.lesson.coin_mastered");
    /** lane-earth's hero cue (metalbending); the lesson plays it when a coin answers. */
    public static final RegistryObject<SoundEvent> METAL_GROAN_PING = hero("metal_groan_ping");
    /** The badgermole's deep rumble as it rises to lead a student along the trial route. */
    public static final RegistryObject<SoundEvent> BADGERMOLE_RUMBLE = hero("badgermole_rumble");
    public static final RegistryObject<SoundEvent> LARGE_COIN_PLACE = get("earth.item.large_coin_place");
    public static final RegistryObject<SoundEvent> LARGE_COIN_HURL = get("earth.item.large_coin_hurl");
    public static final RegistryObject<SoundEvent> LARGE_COIN_IMPACT = get("earth.item.large_coin_impact");
    public static final RegistryObject<SoundEvent> BADGERMOLE_AMBIENT = get("earth.badgermole.ambient");
    public static final RegistryObject<SoundEvent> BADGERMOLE_HURT = get("earth.badgermole.hurt");
    public static final RegistryObject<SoundEvent> BADGERMOLE_DEATH = get("earth.badgermole.death");
    public static final RegistryObject<SoundEvent> BADGERMOLE_SNIFF = get("earth.badgermole.sniff");
    public static final RegistryObject<SoundEvent> BADGERMOLE_PACIFIED = get("earth.badgermole.pacified");
    public static final RegistryObject<SoundEvent> BADGERMOLE_STAMP = get("earth.badgermole.stamp");
    public static final RegistryObject<SoundEvent> WAR_FAN_THROW = get("earth.item.war_fan_throw");
    public static final RegistryObject<SoundEvent> WAR_FAN_CATCH = get("earth.item.war_fan_catch");
    public static final RegistryObject<SoundEvent> CHAINS_THROW = get("earth.item.chains_throw");
    public static final RegistryObject<SoundEvent> CHAINS_BIND = get("earth.item.chains_bind");
    public static final RegistryObject<SoundEvent> WRIST_SHIELD_LOCK = get("earth.item.wrist_shield_lock");

    private EarthSounds() {}

    private static Map<String, RegistryObject<SoundEvent>> registerAll() {
        Map<String, RegistryObject<SoundEvent>> map = new LinkedHashMap<>();
        for (String name : EarthSoundNames.all()) {
            map.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                    new ResourceLocation(AvatarBending.MODID, name))));
        }
        return Collections.unmodifiableMap(map);
    }

    public static RegistryObject<SoundEvent> get(String name) {
        RegistryObject<SoundEvent> sound = BY_NAME.get(name);
        if (sound == null) throw new IllegalArgumentException("Unknown earth sound " + name);
        return sound;
    }

    public static RegistryObject<SoundEvent> cue(String family, String cue) {
        return get(EarthSoundNames.family(family, cue));
    }

    public static RegistryObject<SoundEvent> hero(String name) {
        return get(EarthSoundNames.hero(name));
    }

    public static Collection<RegistryObject<SoundEvent>> all() {
        return BY_NAME.values();
    }

    /**
     * Plays {@code sound} and, at the same instant, every Tier 2 layer declared for it in
     * {@link EarthSoundLayers}. Server side only: the client hears it through the normal sound
     * packets. A layer naming an unknown vanilla event is logged at error level and skipped.
     */
    public static void play(Level level, @Nullable Player except, double x, double y, double z,
                            RegistryObject<SoundEvent> sound, SoundSource source, float volume, float pitch) {
        if (level.isClientSide) return;
        level.playSound(except, x, y, z, sound.get(), source, volume, pitch);
        for (EarthSoundLayers.Layer layer : EarthSoundLayers.of(sound.getId().getPath())) {
            SoundEvent extra = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(layer.event()));
            if (extra == null) {
                AvatarBending.LOGGER.error("Earth sound layer {} of {} is not a registered sound event",
                        layer.event(), sound.getId());
                continue;
            }
            level.playSound(except, x, y, z, extra, source, volume * layer.volume(), pitch * layer.pitch());
        }
    }
}
