package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Plan 4B's construct types (ruling R4B-ENTITIES: Plan 4C owns its own world entities). Own
 * DeferredRegister, one hook line in the air block of AvatarBending (ruling P-32: registered once).
 * Each later 4B construct adds one entry here and one line in client/air/AirConstructRenderers.
 */
public final class AirAbilityEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /** {@code avatarbending:air_projectile}: every travelling air current. Tracked 4 chunks, updated every tick (fast mover). */
    public static final RegistryObject<EntityType<AirProjectileConstruct>> AIR_PROJECTILE =
            ENTITY_TYPES.register("air_projectile", () ->
                    EntityType.Builder.<AirProjectileConstruct>of(AirProjectileConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f).fireImmune().clientTrackingRange(4).updateInterval(1)
                            .build("air_projectile"));

    private AirAbilityEntities() {}

    public static void register(IEventBus modBus) { ENTITY_TYPES.register(modBus); }
}
