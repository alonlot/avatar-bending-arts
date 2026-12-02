package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import com.avatarbending.entity.creatures.WingedLemurEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Creature entity types (creatures spec section 2): the wildlife and mounts of the four nations.
 * Registered once, by {@link CreatureRegistries} (ruling P-32). Each later species appends one
 * entry here.
 */
public final class CreatureEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /** Spec 3.1. Hitbox 3.0 x 2.6 (the model is longer than wide); tracked far, it flies. */
    public static final RegistryObject<EntityType<FlyingBisonEntity>> FLYING_BISON =
            ENTITIES.register("flying_bison", () -> EntityType.Builder
                    .<FlyingBisonEntity>of(FlyingBisonEntity::new, MobCategory.CREATURE)
                    .sized(3.0f, 2.6f)
                    .clientTrackingRange(16)
                    .build("flying_bison"));

    /** Spec 3.4: the Earth Kingdom's fast mount. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.OstrichHorseEntity>> OSTRICH_HORSE =
            ENTITIES.register("ostrich_horse", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.OstrichHorseEntity>of(com.avatarbending.entity.creatures.OstrichHorseEntity::new, MobCategory.CREATURE)
                    .sized(1.1f, 2.2f).clientTrackingRange(10).build("ostrich_horse"));

    /** Spec 3.5: the Water Tribes' snow mount. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.PolarBearDogEntity>> POLAR_BEAR_DOG =
            ENTITIES.register("polar_bear_dog", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.PolarBearDogEntity>of(com.avatarbending.entity.creatures.PolarBearDogEntity::new, MobCategory.CREATURE)
                    .sized(1.5f, 1.7f).clientTrackingRange(10).build("polar_bear_dog"));

    /** Spec 3.7: Fire Nation heavy cavalry, fire immune. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.KomodoRhinoEntity>> KOMODO_RHINO =
            ENTITIES.register("komodo_rhino", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.KomodoRhinoEntity>of(com.avatarbending.entity.creatures.KomodoRhinoEntity::new, MobCategory.CREATURE)
                    .sized(1.7f, 1.5f).fireImmune().clientTrackingRange(10).build("komodo_rhino"));

    /** Spec 3.6: the Water Tribes' sea mount. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.EelHoundEntity>> EEL_HOUND =
            ENTITIES.register("eel_hound", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.EelHoundEntity>of(com.avatarbending.entity.creatures.EelHoundEntity::new, MobCategory.WATER_CREATURE)
                    .sized(1.3f, 0.9f).clientTrackingRange(10).build("eel_hound"));

    /** Spec 3.9: pond bird of every nation. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.TurtleDuckEntity>> TURTLE_DUCK =
            ENTITIES.register("turtle_duck", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.TurtleDuckEntity>of(com.avatarbending.entity.creatures.TurtleDuckEntity::new, MobCategory.CREATURE)
                    .sized(0.5f, 0.55f).clientTrackingRange(8).build("turtle_duck"));

    /** Spec 3.10: temple-pond fish. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.KoiEntity>> KOI =
            ENTITIES.register("koi", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.KoiEntity>of(com.avatarbending.entity.creatures.KoiEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5f, 0.3f).clientTrackingRange(4).build("koi"));

    /** Spec 3.2. Hitbox 0.5 x 0.6; a shoulder companion. */
    public static final RegistryObject<EntityType<WingedLemurEntity>> WINGED_LEMUR =
            ENTITIES.register("winged_lemur", () -> EntityType.Builder
                    .<WingedLemurEntity>of(WingedLemurEntity::new, MobCategory.CREATURE)
                    .sized(0.5f, 0.6f)
                    .clientTrackingRange(10)
                    .build("winged_lemur"));

    /** Spec 3.8. Hitbox 1.4 x 1.3: the desert predator that rolls in an armoured ball. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.ArmadilloLionEntity>> ARMADILLO_LION =
            ENTITIES.register("armadillo_lion", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.ArmadilloLionEntity>of(com.avatarbending.entity.creatures.ArmadilloLionEntity::new, MobCategory.CREATURE)
                    .sized(1.4f, 1.3f).clientTrackingRange(10).build("armadillo_lion"));

    /** Spec 3.12 (stretch). Hitbox 0.6 x 0.9: the pig-snouted monkey. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.HogMonkeyEntity>> HOG_MONKEY =
            ENTITIES.register("hog_monkey", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.HogMonkeyEntity>of(com.avatarbending.entity.creatures.HogMonkeyEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 0.9f).clientTrackingRange(10).build("hog_monkey"));

    /** Spec 3.11. Hitbox 0.5 x 0.75: the nocturnal forest flier (ambient). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.creatures.CatOwlEntity>> CAT_OWL =
            ENTITIES.register("cat_owl", () -> EntityType.Builder
                    .<com.avatarbending.entity.creatures.CatOwlEntity>of(com.avatarbending.entity.creatures.CatOwlEntity::new, MobCategory.AMBIENT)
                    .sized(0.5f, 0.75f).clientTrackingRange(8).build("cat_owl"));

    private CreatureEntities() {}
}
