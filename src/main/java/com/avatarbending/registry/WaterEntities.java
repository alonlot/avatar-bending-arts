package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.BoomerangEntity;
import com.avatarbending.entity.water.FlowerStarEntity;
import com.avatarbending.entity.water.SwampSkiffEntity;
import com.avatarbending.entity.water.TangleMineEntity;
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

    // ---- Plan B Task 6: thrown weapons. updateInterval(1): the boomerang turns every tick and the
    // client must see it; the flower star flies straight like a snowball. Tracking range in chunks.
    public static final RegistryObject<EntityType<BoomerangEntity>> BOOMERANG = ENTITIES.register("boomerang",
            () -> EntityType.Builder.<BoomerangEntity>of(BoomerangEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(1)
                    .build("avatarbending:boomerang"));
    public static final RegistryObject<EntityType<FlowerStarEntity>> FLOWER_STAR = ENTITIES.register("flower_star",
            () -> EntityType.Builder.<FlowerStarEntity>of(FlowerStarEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10)
                    .build("avatarbending:flower_star"));

    // ---- Plan B Task 8: the Foggy Swamp skiff (vanilla boat size and tracking range) ----
    public static final RegistryObject<EntityType<SwampSkiffEntity>> SWAMP_SKIFF = ENTITIES.register("swamp_skiff",
            () -> EntityType.Builder.<SwampSkiffEntity>of(SwampSkiffEntity::new, MobCategory.MISC)
                    .sized(1.375f, 0.5625f).clientTrackingRange(10)
                    .build("avatarbending:swamp_skiff"));

    // ---- Plan B Task 7: Hakoda's tangle mine (floats; updated every 3 ticks, physics also runs client side)
    public static final RegistryObject<EntityType<TangleMineEntity>> TANGLE_MINE = ENTITIES.register("tangle_mine",
            () -> EntityType.Builder.<TangleMineEntity>of(TangleMineEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(3)
                    .build("avatarbending:tangle_mine"));

    private WaterEntities() {}
}
