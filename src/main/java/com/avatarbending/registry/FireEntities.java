package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.StilettoEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Fire Nation entity types (Ruling R12: the plan's "ModEntities"). The renderer is registered in
 * client-only code ({@code client/ClientSetup}), never from here.
 */
public final class FireEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<EntityType<StilettoEntity>> STILETTO = ENTITIES.register(
            "stiletto", () -> EntityType.Builder.<StilettoEntity>of(StilettoEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(AvatarBending.MODID + ":stiletto"));

    private FireEntities() {}
}
