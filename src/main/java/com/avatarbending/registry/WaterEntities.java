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

    /** {@code avatarbending:vapor_cloud}: #10's freezing mist and steam screen (particles only). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.VaporCloudConstruct>> VAPOR_CLOUD =
            ENTITIES.register("vapor_cloud", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.VaporCloudConstruct>of(
                            com.avatarbending.entity.water.VaporCloudConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f).clientTrackingRange(4).updateInterval(4).build("vapor_cloud"));

    /** {@code avatarbending:ice_gauntlet}: #5 shift's ice sheath riding the lead hand. Updated every tick. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.IceGauntletConstruct>> ICE_GAUNTLET =
            ENTITIES.register("ice_gauntlet", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.IceGauntletConstruct>of(
                            com.avatarbending.entity.water.IceGauntletConstruct::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(4).updateInterval(1).build("ice_gauntlet"));

    /** {@code avatarbending:water_cloak}: #6's cloak and octopus tendrils riding the bender's back. Updated every tick. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterCloakConstruct>> WATER_CLOAK =
            ENTITIES.register("water_cloak", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterCloakConstruct>of(
                            com.avatarbending.entity.water.WaterCloakConstruct::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f).clientTrackingRange(4).updateInterval(1).build("water_cloak"));

    /** {@code avatarbending:creeping_ice}: #8's creeping ice and ice line, travelling along the ground. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.CreepingIceConstruct>> CREEPING_ICE =
            ENTITIES.register("creeping_ice", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.CreepingIceConstruct>of(
                            com.avatarbending.entity.water.CreepingIceConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.2f).clientTrackingRange(4).updateInterval(1).build("creeping_ice"));

    /** {@code avatarbending:ice_shards}: the pointed ice shards of the iceberg spire and of #8's creeping ice, lock ring and ice-line caps. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.IceShardsConstruct>> ICE_SHARDS =
            ENTITIES.register("ice_shards", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.IceShardsConstruct>of(
                            com.avatarbending.entity.water.IceShardsConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.2f).clientTrackingRange(8).updateInterval(20).build("ice_shards"));

    /** {@code avatarbending:ice_shell}: #8's rendered dome / encasement shell over the real ice blocks. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.IceShellConstruct>> ICE_SHELL =
            ENTITIES.register("ice_shell", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.IceShellConstruct>of(
                            com.avatarbending.entity.water.IceShellConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.2f).clientTrackingRange(8).updateInterval(20).build("ice_shell"));

    /** {@code avatarbending:ice_sled}: #9's ridden sled and the mist-stepping follower. Updated every tick. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.IceSledConstruct>> ICE_SLED =
            ENTITIES.register("ice_sled", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.IceSledConstruct>of(
                            com.avatarbending.entity.water.IceSledConstruct::new, MobCategory.MISC)
                    .sized(1.0f, 0.3f).clientTrackingRange(4).updateInterval(1).build("ice_sled"));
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

    /** #14 Healing's channel: the glow and heal pulses on a body (Plan 2D Task 15). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.HealingConstruct>> HEALING =
            ENTITIES.register("healing_water", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.HealingConstruct>of(
                            com.avatarbending.entity.water.HealingConstruct::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(4).updateInterval(2).build("healing_water"));

    /** #15 Plantbending seize: the vines holding a target (Plan 2D Task 15). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.VineBindConstruct>> VINE_BIND =
            ENTITIES.register("vine_bind", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.VineBindConstruct>of(
                            com.avatarbending.entity.water.VineBindConstruct::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(4).updateInterval(2).build("vine_bind"));

    /** {@code avatarbending:water_snare}: Pakku's snare ring round a target (a hold of Water Rings aimed at a creature). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.WaterSnareConstruct>> WATER_SNARE =
            ENTITIES.register("water_snare", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.WaterSnareConstruct>of(
                            com.avatarbending.entity.water.WaterSnareConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(1).build("water_snare"));

    /** {@code avatarbending:spirit_tendril}: the Ocean Spirit's tendril that drags whoever harmed Tui or La (a world event). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.SpiritTendrilConstruct>> SPIRIT_TENDRIL =
            ENTITIES.register("spirit_tendril", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.SpiritTendrilConstruct>of(
                            com.avatarbending.entity.water.SpiritTendrilConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(1).build("spirit_tendril"));

    /** #15 Plantbending hold L: Huu's vine construct (ruling P-8, iron-golem body drawn about 1.85x, 2.4 x 5.0 blocks). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.HuuVineGolem>> HUU_VINE =
            ENTITIES.register("huu_vine", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.HuuVineGolem>of(
                            com.avatarbending.entity.water.HuuVineGolem::new, MobCategory.MISC)
                    .sized(2.4f, 5.0f).clientTrackingRange(10).build("huu_vine"));

    /** #16 Bloodbending: the grip on one body (Plan 2D Task 16). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.BloodHoldConstruct>> BLOOD_HOLD =
            ENTITIES.register("blood_hold", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.BloodHoldConstruct>of(
                            com.avatarbending.entity.water.BloodHoldConstruct::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(4).updateInterval(1).build("blood_hold"));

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

    /** {@code avatarbending:ice_whip}: #3's frozen whip end, drawn as ice crystals. Updated every tick (it follows the haul). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.water.IceWhipConstruct>> ICE_WHIP =
            ENTITIES.register("ice_whip", () -> EntityType.Builder
                    .<com.avatarbending.entity.water.IceWhipConstruct>of(
                            com.avatarbending.entity.water.IceWhipConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(1).build("ice_whip"));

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
