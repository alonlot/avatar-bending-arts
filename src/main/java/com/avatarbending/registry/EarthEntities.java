package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.avatarbending.entity.earth.LessonCoinEntity;
import com.avatarbending.entity.earth.BadgermoleEntity;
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

    private EarthEntities() {}

    /** Plan 3D Task 7 (P-9): the large earth coin - wall section, tower piece, vehicle, thrown shot. */
    public static final RegistryObject<EntityType<LargeEarthCoinEntity>> LARGE_EARTH_COIN = ENTITIES.register("large_earth_coin",
            () -> EntityType.Builder.<LargeEarthCoinEntity>of(LargeEarthCoinEntity::new, MobCategory.MISC)
                    .sized(3.0f, 3.0f).clientTrackingRange(10).updateInterval(2).build("avatarbending:large_earth_coin"));

    /** Plan 3D Task 10: a lesson coin of the metalbending coin lesson (bent remotely, never touched). */
    public static final RegistryObject<EntityType<LessonCoinEntity>> LESSON_COIN = ENTITIES.register("lesson_coin",
            () -> EntityType.Builder.<LessonCoinEntity>of(LessonCoinEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.25f).clientTrackingRange(8).updateInterval(2).build("avatarbending:lesson_coin"));
}
