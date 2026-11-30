package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.BadgermoleEntity;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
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

    /** Spec 3.3. Hitbox 2.4 x 1.8: the enormous blind tunneller. */
    public static final RegistryObject<EntityType<BadgermoleEntity>> BADGERMOLE =
            ENTITIES.register("badgermole", () -> EntityType.Builder
                    .<BadgermoleEntity>of(BadgermoleEntity::new, MobCategory.CREATURE)
                    .sized(2.4f, 1.8f)
                    .clientTrackingRange(10)
                    .build("badgermole"));

    private CreatureEntities() {}
}
