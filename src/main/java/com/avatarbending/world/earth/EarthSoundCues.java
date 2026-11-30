package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.earth.EarthSoundNames;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plays earth sound events by NAME ({@code earth.<ability_family>.<cue>} and
 * {@code earth.hero.<name>}, the {@link EarthSoundNames} catalog), so abilities never depend on
 * registry field names. Every catalog name goes through {@link EarthSounds#play}, which also plays
 * the cue's Tier 2 vanilla layers (CONTROLLER_RULES: layering is done in code). A name outside the
 * catalog is logged once at ERROR (a silent miss is how a feature ships inert) and falls back to
 * vanilla stone breaking. Earth spec 8: heavy stone grind for windups, dry crack on release,
 * gravel patter on impact.
 */
public final class EarthSoundCues {
    private static final Set<ResourceLocation> REPORTED = ConcurrentHashMap.newKeySet();

    private EarthSoundCues() {}

    public static void play(ServerLevel level, Vec3 at, String family, String cue, float volume, float pitch) {
        emit(level, at, new ResourceLocation(AvatarBending.MODID, EarthSoundNames.family(family, cue)), volume, pitch);
    }

    public static void hero(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        emit(level, at, new ResourceLocation(AvatarBending.MODID, EarthSoundNames.hero(name)), volume, pitch);
    }

    /** The family path of an ability id ("avatarbending:earth_wall_rock_shield" -> "earth_wall"). */
    public static String familyOf(String abilityId) {
        String family = Abilities.REGISTRY.get(abilityId).map(Ability::family).orElse(abilityId);
        int colon = family.indexOf(':');
        return colon >= 0 ? family.substring(colon + 1) : family;
    }

    /** True when {@code id} is in the earth catalog (and therefore registered by {@link EarthSounds}). */
    public static boolean known(ResourceLocation id) {
        return AvatarBending.MODID.equals(id.getNamespace()) && EarthSoundNames.all().contains(id.getPath());
    }

    public static SoundEvent resolve(ResourceLocation id) {
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (event != null) return event;
        if (REPORTED.add(id)) {
            AvatarBending.LOGGER.error("Earth sound event {} is not registered; "
                    + "falling back to minecraft:block.stone.break", id);
        }
        return SoundEvents.STONE_BREAK;
    }

    private static void emit(ServerLevel level, Vec3 at, ResourceLocation id, float volume, float pitch) {
        if (known(id)) {
            EarthSounds.play(level, null, at.x, at.y, at.z, EarthSounds.get(id.getPath()), SoundSource.PLAYERS, volume, pitch);
            return;
        }
        level.playSound(null, at.x, at.y, at.z, resolve(id), SoundSource.PLAYERS, volume, pitch);
    }
}
