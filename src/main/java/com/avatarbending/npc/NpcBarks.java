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
 * NPC voice barks (spec 1.4). Fire Nation events are registered in {@code FireSounds.NPC_BARKS};
 * the rest here until their element catalogs exist. One sound event {@code npc.<nation>.<voice>.<situation>} per voice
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
        for (String key : NpcBarkCatalog.keys()) {
            // Fire Nation voices live in the fire catalog (FireSounds.NPC_BARKS); the other nations'
            // move into their element catalogs as those land.
            if (key.startsWith("npc.fire.")) continue;
            EVENTS.put(key, SOUNDS.register(key, () ->
                    SoundEvent.createVariableRangeEvent(new ResourceLocation(AvatarBending.MODID, key))));
        }
    }

    private NpcBarks() {}

    public static void register(IEventBus modBus) { SOUNDS.register(modBus); }

    /** Every registered bark event key, for the resource tests. */
    public static java.util.Set<String> keys() { return NpcBarkCatalog.keys(); }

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

    /** The Avatar's shout on entering the Avatar State. */
    @Nullable
    public static SoundEvent avatarStateShout() {
        RegistryObject<SoundEvent> event = EVENTS.get("npc.avatar.state.shout");
        return event != null && event.isPresent() ? event.get() : null;
    }

    @Nullable
    public static SoundEvent soundFor(NpcNation nation, NpcRole role, NpcRank rank, Situation situation) {
        String key = eventKey(nation, role, rank, situation);
        RegistryObject<SoundEvent> event = key.startsWith("npc.fire.")
                ? com.avatarbending.registry.FireSounds.NPC_BARKS.get(key) : EVENTS.get(key);
        return event != null && event.isPresent() ? event.get() : null;
    }
}
