package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.DustCloudConstruct;
import com.avatarbending.entity.earth.DustStepConstruct;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.entity.earth.SandSpoutConstruct;
import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.avatarbending.entity.earth.LavaColumnConstruct;
import com.avatarbending.entity.earth.LavaDiscConstruct;
import com.avatarbending.entity.earth.LavaMoatConstruct;
import com.avatarbending.entity.earth.LessonCoinEntity;
import com.avatarbending.entity.earth.BadgermoleEntity;
import com.avatarbending.entity.earth.MetalWarFanEntity;
import com.avatarbending.entity.earth.SurveyorsChainsEntity;
import com.avatarbending.entity.earth.RockBindingConstruct;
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

    /** Plan 3B: earthbent rocks, shields, stone hands, bombs, compression chunks (EarthBlockConstruct). */
    public static final RegistryObject<EntityType<EarthBlockConstruct>> EARTH_BLOCK =
            ENTITIES.register("earth_block", () -> EntityType.Builder
                    .<EarthBlockConstruct>of(EarthBlockConstruct::new, MobCategory.MISC)
                    .sized(0.98f, 0.98f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":earth_block"));
    /** interfaces.md: BADGERMOLE (P-7). Giant: about 4 blocks long and 2.4 tall (ruling G-11); the box is the trunk. */
    public static final RegistryObject<EntityType<BadgermoleEntity>> BADGERMOLE = ENTITIES.register("badgermole",
            () -> EntityType.Builder.<BadgermoleEntity>of(BadgermoleEntity::new, MobCategory.CREATURE)
                    .sized(3.2f, 2.4f).clientTrackingRange(10).build("avatarbending:badgermole"));

    /** Plan 3B Task 14: a raised dust cloud (drawn only by its dust particles). */
    public static final RegistryObject<EntityType<DustCloudConstruct>> DUST_CLOUD =
            ENTITIES.register("dust_cloud", () -> EntityType.Builder
                    .<DustCloudConstruct>of(DustCloudConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(20)
                    .build(AvatarBending.MODID + ":dust_cloud"));

    /** Plan 3B Task 14: a thin dust-stepping pillar (drawn from its base up to the bender's foot). */
    public static final RegistryObject<EntityType<DustStepConstruct>> DUST_STEP =
            ENTITIES.register("dust_step", () -> EntityType.Builder
                    .<DustStepConstruct>of(DustStepConstruct::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(20)
                    .build(AvatarBending.MODID + ":dust_step"));

    /** Plan 3B Task 12: the ridden earth wave, the outward surge and the earth elevator (EarthWaveConstruct). */
    public static final RegistryObject<EntityType<EarthWaveConstruct>> EARTH_WAVE =
            ENTITIES.register("earth_wave", () -> EntityType.Builder
                    .<EarthWaveConstruct>of(EarthWaveConstruct::new, MobCategory.MISC)
                    .sized(1.4f, 0.8f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":earth_wave"));
    /** Plan 3B Task 10: the rock of an earth binding - cuffs, the sinking collar, arm slabs (RockBindingConstruct). */
    public static final RegistryObject<EntityType<RockBindingConstruct>> ROCK_BINDING =
            ENTITIES.register("rock_binding", () -> EntityType.Builder
                    .<RockBindingConstruct>of(RockBindingConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":rock_binding"));

    /** Plan 3B Sand Spout (#11): the whirling sand column, ridden or lifting (SandSpoutConstruct). */
    public static final RegistryObject<EntityType<SandSpoutConstruct>> SAND_SPOUT =
            ENTITIES.register("sand_spout", () -> EntityType.Builder
                    .<SandSpoutConstruct>of(SandSpoutConstruct::new, MobCategory.MISC)
                    .sized(0.9f, 0.9f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":sand_spout"));

    private EarthEntities() {}

    /** Plan 3D Task 7 (P-9): the large earth coin - wall section, tower piece, vehicle, thrown shot. */
    public static final RegistryObject<EntityType<LargeEarthCoinEntity>> LARGE_EARTH_COIN = ENTITIES.register("large_earth_coin",
            () -> EntityType.Builder.<LargeEarthCoinEntity>of(LargeEarthCoinEntity::new, MobCategory.MISC)
                    .sized(3.0f, 3.0f).clientTrackingRange(10).updateInterval(2).build("avatarbending:large_earth_coin"));

    /** Plan 3D Task 10: a lesson coin of the metalbending coin lesson (bent remotely, never touched). */
    public static final RegistryObject<EntityType<LessonCoinEntity>> LESSON_COIN = ENTITIES.register("lesson_coin",
            () -> EntityType.Builder.<LessonCoinEntity>of(LessonCoinEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.25f).clientTrackingRange(8).updateInterval(2).build("avatarbending:lesson_coin"));
    /** Plan 3D Task 5: Kyoshi's metal war fan in flight (thrown and returned). */
    public static final RegistryObject<EntityType<MetalWarFanEntity>> METAL_WAR_FAN = ENTITIES.register("metal_war_fan",
            () -> EntityType.Builder.<MetalWarFanEntity>of(MetalWarFanEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(2).build("avatarbending:metal_war_fan"));
    /** Plan 3D Task 5: Dai Li surveyors' chains in flight. */
    public static final RegistryObject<EntityType<SurveyorsChainsEntity>> SURVEYORS_CHAINS = ENTITIES.register("surveyors_chains",
            () -> EntityType.Builder.<SurveyorsChainsEntity>of(SurveyorsChainsEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(4).updateInterval(2).build("avatarbending:surveyors_chains"));
    /** Plan 3B Task 18: ironshard-cloud shards and creeping-metal lumps (an EarthBlockConstruct drawn at a quarter block). */
    public static final RegistryObject<EntityType<EarthBlockConstruct>> EARTH_SHARD = ENTITIES.register("earth_shard",
            () -> EntityType.Builder.<EarthBlockConstruct>of(EarthBlockConstruct::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":earth_shard"));

    /** Lavabending (#14): the flung lava disc, the erupting lava column and the lava moat's ring. */
    public static final RegistryObject<EntityType<LavaDiscConstruct>> LAVA_DISC =
            ENTITIES.register("lava_disc", () -> EntityType.Builder
                    .<LavaDiscConstruct>of(LavaDiscConstruct::new, MobCategory.MISC)
                    .sized(0.6f, 0.2f).clientTrackingRange(8).updateInterval(1)
                    .build(AvatarBending.MODID + ":lava_disc"));
    public static final RegistryObject<EntityType<LavaColumnConstruct>> LAVA_COLUMN =
            ENTITIES.register("lava_column", () -> EntityType.Builder
                    .<LavaColumnConstruct>of(LavaColumnConstruct::new, MobCategory.MISC)
                    .sized(1.8f, 0.5f).clientTrackingRange(8).updateInterval(20)
                    .build(AvatarBending.MODID + ":lava_column"));
    public static final RegistryObject<EntityType<LavaMoatConstruct>> LAVA_MOAT =
            ENTITIES.register("lava_moat", () -> EntityType.Builder
                    .<LavaMoatConstruct>of(LavaMoatConstruct::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(10).updateInterval(20)
                    .build(AvatarBending.MODID + ":lava_moat"));
}
