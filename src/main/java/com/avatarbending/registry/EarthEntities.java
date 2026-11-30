package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.RockBindingConstruct;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Earth entity types (interfaces.md). STUB created by Plan 3B Task 1 (ruling P-29), registered on
 * the mod bus in {@code AvatarBending}. Plan 3B appends its construct types here; Plan 3D appends
 * its own (metal war fan, surveyors' chains) and must NOT add a second
 * {@code ENTITIES.register(modBus)} line.
 */
public final class EarthEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /** Plan 3B: earthbent rocks, shields, stone hands, bombs, compression chunks (EarthBlockConstruct). */
    public static final RegistryObject<EntityType<EarthBlockConstruct>> EARTH_BLOCK =
            ENTITIES.register("earth_block", () -> EntityType.Builder
                    .<EarthBlockConstruct>of(EarthBlockConstruct::new, MobCategory.MISC)
                    .sized(0.98f, 0.98f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":earth_block"));

    /** Plan 3B Task 10: the rock of an earth binding - cuffs, the sinking collar, arm slabs (RockBindingConstruct). */
    public static final RegistryObject<EntityType<RockBindingConstruct>> ROCK_BINDING =
            ENTITIES.register("rock_binding", () -> EntityType.Builder
                    .<RockBindingConstruct>of(RockBindingConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":rock_binding"));

    private EarthEntities() {}
}
