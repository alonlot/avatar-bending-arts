package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.BadgermoleEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Earth entity types (interfaces.md). STUB created by Plan 3B Task 1 (ruling P-29), registered on
 * the mod bus in {@code AvatarBending}. Plan 3B appends its construct types here; Plan 3D appends
 * its own (metal war fan, surveyors' chains, badgermole) and must NOT add a second
 * {@code ENTITIES.register(modBus)} line.
 */
public final class EarthEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /** interfaces.md: BADGERMOLE (P-7). About 2.5 blocks long and 1.5 tall; the box is the trunk. */
    public static final RegistryObject<EntityType<BadgermoleEntity>> BADGERMOLE = ENTITIES.register("badgermole",
            () -> EntityType.Builder.<BadgermoleEntity>of(BadgermoleEntity::new, MobCategory.CREATURE)
                    .sized(2.0f, 1.5f).clientTrackingRange(10).build("avatarbending:badgermole"));

    private EarthEntities() {}
}
