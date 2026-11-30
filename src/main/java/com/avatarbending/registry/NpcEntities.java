package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcNation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/** One NPC bender entity type per nation, plus spawn eggs (registered once, ruling P-32). */
public final class NpcEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);

    public static final Map<NpcNation, RegistryObject<EntityType<NpcBenderEntity>>> TYPES = new EnumMap<>(NpcNation.class);

    public static final RegistryObject<EntityType<NpcBenderEntity>> FIRE_NATION_BENDER =
            registerNpc("fire_nation_bender", NpcNation.FIRE_NATION, 0x7a1010, 0xd4a017);
    public static final RegistryObject<EntityType<NpcBenderEntity>> WATER_TRIBE_BENDER =
            registerNpc("water_tribe_bender", NpcNation.WATER_TRIBE, 0x1d3f8a, 0xe8f0ff);
    public static final RegistryObject<EntityType<NpcBenderEntity>> EARTH_KINGDOM_BENDER =
            registerNpc("earth_kingdom_bender", NpcNation.EARTH_KINGDOM, 0x2f5a24, 0xc9a85a);
    public static final RegistryObject<EntityType<NpcBenderEntity>> AIR_NOMAD_BENDER =
            registerNpc("air_nomad_bender", NpcNation.AIR_NOMADS, 0xe8961e, 0xf2d36b);

    // Spawn eggs (literal names so the registry scan in AbilityLangTest sees them).
    public static final RegistryObject<Item> FIRE_NATION_BENDER_SPAWN_EGG = ITEMS.register("fire_nation_bender_spawn_egg",
            () -> new ForgeSpawnEggItem(FIRE_NATION_BENDER, 0x7a1010, 0xd4a017, new Item.Properties()));
    public static final RegistryObject<Item> WATER_TRIBE_BENDER_SPAWN_EGG = ITEMS.register("water_tribe_bender_spawn_egg",
            () -> new ForgeSpawnEggItem(WATER_TRIBE_BENDER, 0x1d3f8a, 0xe8f0ff, new Item.Properties()));
    public static final RegistryObject<Item> EARTH_KINGDOM_BENDER_SPAWN_EGG = ITEMS.register("earth_kingdom_bender_spawn_egg",
            () -> new ForgeSpawnEggItem(EARTH_KINGDOM_BENDER, 0x2f5a24, 0xc9a85a, new Item.Properties()));
    public static final RegistryObject<Item> AIR_NOMAD_BENDER_SPAWN_EGG = ITEMS.register("air_nomad_bender_spawn_egg",
            () -> new ForgeSpawnEggItem(AIR_NOMAD_BENDER, 0xe8961e, 0xf2d36b, new Item.Properties()));

    private NpcEntities() {}

    private static RegistryObject<EntityType<NpcBenderEntity>> registerNpc(String name, NpcNation nation,
                                                                    int eggBase, int eggSpots) {
        RegistryObject<EntityType<NpcBenderEntity>> type = ENTITIES.register(name, () ->
                EntityType.Builder.<NpcBenderEntity>of((t, level) -> new NpcBenderEntity(t, level, nation),
                                MobCategory.CREATURE)
                        .sized(0.6f, 1.8f)
                        .clientTrackingRange(10)
                        .build(name));
        TYPES.put(nation, type);
        return type;
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(NpcEntities::attributes);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        for (var type : TYPES.values()) event.put(type.get(), NpcBenderEntity.createAttributes().build());
    }
}
