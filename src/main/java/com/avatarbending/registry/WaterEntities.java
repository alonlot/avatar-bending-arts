package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.WaterMassConstruct;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every Water Tribe entity type — koi, constructs, tangle mine (Plans B, C, D). */
public final class WaterEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /**
     * {@code avatarbending:water_mass}: #1 Stream the Water's held mass. clientTrackingRange is in
     * CHUNKS: 4 = 64 blocks, as 1D's fire_projectile. Updated every tick so an orbiting mass is smooth.
     */
    public static final RegistryObject<EntityType<WaterMassConstruct>> WATER_MASS =
            ENTITIES.register("water_mass", () -> EntityType.Builder
                    .<WaterMassConstruct>of(WaterMassConstruct::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f).clientTrackingRange(4).updateInterval(1).build("water_mass"));

    private WaterEntities() {}
}
