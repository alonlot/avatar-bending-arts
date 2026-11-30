package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.BoomerangEntity;
import com.avatarbending.entity.water.FlowerStarEntity;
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

    /**
     * {@code avatarbending:water_projectile}: every thrown body of water or ice (#2 bullet, blast,
     * ice slug, snowball; later darts, spears, discs). Tracked 4 chunks, updated every tick.
     */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterProjectileConstruct>> WATER_PROJECTILE =
            ENTITIES.register("water_projectile", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterProjectileConstruct>of(
                            com.avatarbending.entity.water.WaterProjectileConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(1).build("water_projectile"));

    /**
     * {@code avatarbending:water_ward}: water's defensive masses (#4 shield disc and water sphere,
     * #12 rings). Tracked 4 chunks, updated every tick (the disc follows the crosshair).
     */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterWardConstruct>> WATER_WARD =
            ENTITIES.register("water_ward", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterWardConstruct>of(
                            com.avatarbending.entity.water.WaterWardConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).clientTrackingRange(4).updateInterval(1).build("water_ward"));

    /**
     * {@code avatarbending:water_spout}: #11's coiling pillar and maelstrom (kind and height synced).
     * Tracked 4 chunks, updated every tick (it follows the rising bender).
     */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterSpoutConstruct>> WATER_SPOUT =
            ENTITIES.register("water_spout", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterSpoutConstruct>of(
                            com.avatarbending.entity.water.WaterSpoutConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).clientTrackingRange(4).updateInterval(1).build("water_spout"));

    /** {@code avatarbending:suspended_rain}: #12 shift's field of frozen droplets (D7). Tracked 4 chunks. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.SuspendedRainConstruct>> SUSPENDED_RAIN =
            ENTITIES.register("suspended_rain", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.SuspendedRainConstruct>of(
                            com.avatarbending.entity.water.SuspendedRainConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(2).build("suspended_rain"));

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

    private WaterEntities() {}
}
