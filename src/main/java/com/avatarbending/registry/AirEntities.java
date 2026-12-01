package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.AirballEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Air entities (ruling R-REGISTRIES). The flying bison and winged lemur are deferred (R-BISON). */
public final class AirEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    public static final RegistryObject<EntityType<AirballEntity>> AIRBALL = ENTITIES.register("airball",
            () -> EntityType.Builder.<AirballEntity>of(AirballEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(2).build("airball"));

    private AirEntities() {}
}
