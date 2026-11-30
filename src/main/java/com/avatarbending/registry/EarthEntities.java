package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.SandSpoutConstruct;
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

    /** Plan 3B Sand Spout (#11): the whirling sand column, ridden or lifting (SandSpoutConstruct). */
    public static final RegistryObject<EntityType<SandSpoutConstruct>> SAND_SPOUT =
            ENTITIES.register("sand_spout", () -> EntityType.Builder
                    .<SandSpoutConstruct>of(SandSpoutConstruct::new, MobCategory.MISC)
                    .sized(0.9f, 0.9f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":sand_spout"));

    private EarthEntities() {}
}
