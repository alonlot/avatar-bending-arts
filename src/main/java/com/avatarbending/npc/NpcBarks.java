package com.avatarbending.npc;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * NPC voice barks (spec 1.4): one sound event {@code npc.<nation>.<voice>.<situation>} per voice
 * and situation, each listing every generated line variant in {@code sounds.json}. The line files
 * and the manifest that is their test oracle come from {@code build_scripts/npc/generate_npc_barks.py}.
 */
public final class NpcBarks {
    public enum Situation {
        SPOT, ATTACK, HURT, FLEE, VICTORY, GREET, TEACH, REFUSE;

        public String key() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AvatarBending.MODID);

    /** Every (voice, situation) that has generated lines; the key is {@code npc.<nation>.<voice>.<situation>}. */
    private static final Map<String, RegistryObject<SoundEvent>> EVENTS = new LinkedHashMap<>();

    static {
        voice("fire", "soldier", "spot", "attack", "hurt", "flee", "victory", "greet");
        voice("fire", "master", "spot", "attack", "hurt", "victory", "greet", "teach", "refuse");
        voice("fire", "sage", "greet", "teach", "refuse");
        voice("water", "warrior", "spot", "attack", "hurt", "greet");
        voice("water", "master", "teach", "refuse");
        voice("earth", "soldier", "spot", "attack", "hurt", "greet");
        voice("earth", "master", "teach", "refuse");
        voice("air", "monk", "spot", "attack", "greet");
        voice("air", "elder", "teach", "refuse");
    }

    private NpcBarks() {}

    private static void voice(String nation, String voice, String... situations) {
        for (String s : situations) {
            String key = "npc." + nation + "." + voice + "." + s;
            EVENTS.put(key, SOUNDS.register(key, () ->
                    SoundEvent.createVariableRangeEvent(new ResourceLocation(AvatarBending.MODID, key))));
        }
    }

    public static void register(IEventBus modBus) { SOUNDS.register(modBus); }

    /** Every registered bark event key, for the resource tests. */
    public static java.util.Set<String> keys() { return java.util.Collections.unmodifiableSet(EVENTS.keySet()); }

    /** Which voice an NPC speaks with. */
    public static String voiceOf(NpcNation nation, NpcRole role, NpcRank rank) {
        boolean master = rank == NpcRank.MASTER || rank == NpcRank.NAMED_MASTER;
        return switch (nation) {
            case FIRE_NATION -> role == NpcRole.SAGE ? "sage" : master ? "master" : "soldier";
            case WATER_TRIBE -> master ? "master" : "warrior";
            case EARTH_KINGDOM -> master ? "master" : "soldier";
            case AIR_NOMADS -> master || role == NpcRole.SAGE ? "elder" : "monk";
        };
    }

    public static String eventKey(NpcNation nation, NpcRole role, NpcRank rank, Situation situation) {
        return "npc." + nation.key() + "." + voiceOf(nation, role, rank) + "." + situation.key();
    }

    @Nullable
    public static SoundEvent soundFor(NpcNation nation, NpcRole role, NpcRank rank, Situation situation) {
        RegistryObject<SoundEvent> event = EVENTS.get(eventKey(nation, role, rank, situation));
        return event != null && event.isPresent() ? event.get() : null;
    }
}
