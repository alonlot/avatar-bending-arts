package com.avatarbending.registry;

import com.avatarbending.entity.water.SpiritKoi;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.RegistryObject;

import static com.avatarbending.registry.WaterEntities.ENTITIES;

/**
 * Plan C's (the water world's) entity types, registered on {@link WaterEntities#ENTITIES} so the
 * one DeferredRegister is still registered once (P-32) while other plans append to
 * {@code WaterEntities} in their own lanes (ruling WW-2). Loaded by
 * {@link WaterWorldRegistries#bootstrap()}. Attributes: {@code entity/water/WaterWorldEntityEvents};
 * renderer: {@code client/water/WaterWorldClientSetup} (ruling C-19).
 */
public final class WaterWorldEntities {

    private WaterWorldEntities() {}

    /** Touching this loads the class, which adds every entry below to the DeferredRegister. */
    static void bootstrap() {}

    // ---- Plan C, Task 5: Tui and La (ruling WW-8: this lane's koi; ambient koi are lane-creatures') ----
    public static final RegistryObject<EntityType<SpiritKoi>> SPIRIT_KOI = ENTITIES.register("spirit_koi",
            () -> EntityType.Builder.<SpiritKoi>of(SpiritKoi::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5f, 0.3f).clientTrackingRange(8).build("spirit_koi"));
}
