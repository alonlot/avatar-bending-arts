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

    /** {@code avatarbending:air_funnel}: Directed Funnel's spiral barrel (air-area lane). Static; tracked 4 chunks. */
    public static final RegistryObject<EntityType<com.avatarbending.entity.air.AirFunnelConstruct>> AIR_FUNNEL =
            ENTITY_TYPES.register("air_funnel", () ->
                    EntityType.Builder.<com.avatarbending.entity.air.AirFunnelConstruct>of(
                                    com.avatarbending.entity.air.AirFunnelConstruct::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f).fireImmune().clientTrackingRange(4).updateInterval(5)
                            .build("air_funnel"));

    /** {@code avatarbending:air_vortex}: a travelling tornado or a static air vortex (air-area lane). */
    public static final RegistryObject<EntityType<com.avatarbending.entity.air.AirVortexConstruct>> AIR_VORTEX =
            ENTITY_TYPES.register("air_vortex", () ->
                    EntityType.Builder.<com.avatarbending.entity.air.AirVortexConstruct>of(
                                    com.avatarbending.entity.air.AirVortexConstruct::new, MobCategory.MISC)
                            .sized(1.0f, 2.0f).fireImmune().clientTrackingRange(6).updateInterval(2)
                            .build("air_vortex"));

    private AirAbilityEntities() {}

    public static void register(IEventBus modBus) { ENTITY_TYPES.register(modBus); }
}
