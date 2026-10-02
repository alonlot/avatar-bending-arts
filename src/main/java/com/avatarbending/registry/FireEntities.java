package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.fire.FireBladeDiscConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FireWhipConstruct;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Fire construct entity types (merge-safety ruling R-MS: element-specific registrations live in
 * element-specific classes, with their own {@code DeferredRegister}, hooked into
 * {@code AvatarBending} by ONE line; there is deliberately no shared {@code ModEntities} with
 * fire fields in it). Each later fire construct (Blazing Ring, Fire Whip, Flame Shield...) adds
 * one entry here and one renderer line in {@code client.ConstructRenderers}.
 */
public final class FireEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /**
     * {@code avatarbending:fire_projectile}: Fire Fists' fireball and the other travelling fire
     * missiles. Small box (the hit radius, not the box, decides hits), fire immune (a fireball
     * does not burn), tracked by clients out to 4 chunks = 64 blocks (the vanilla fireball's
     * range; note {@code clientTrackingRange} is in CHUNKS, and the server caps it by view
     * distance anyway) and updated EVERY tick so a fast mover looks continuous.
     */
    public static final RegistryObject<EntityType<FireProjectileConstruct>> FIRE_PROJECTILE =
            ENTITY_TYPES.register("fire_projectile", () ->
                    EntityType.Builder.<FireProjectileConstruct>of(FireProjectileConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_projectile"));

    /**
     * {@code avatarbending:fire_blade_disc}: Fire Blade's whirling disc (Task 11), a piercing
     * {@link FireProjectileConstruct}. Same sizing, tracking and update rate as the fireball.
     */
    public static final RegistryObject<EntityType<FireBladeDiscConstruct>> FIRE_BLADE_DISC =
            ENTITY_TYPES.register("fire_blade_disc", () ->
                    EntityType.Builder.<FireBladeDiscConstruct>of(FireBladeDiscConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_blade_disc"));

    /**
     * {@code avatarbending:fire_whip}: Fire Whip's lash(es) (Task 10), a stationary
     * {@link FireWhipConstruct} that lives a few ticks at the caster's shoulder. Small box (the
     * lash is hit-tested along its drawn curve, not by this box), fire immune, tracked out to 4
     * chunks like the other fire constructs; it never moves, so it needs no frequent position
     * updates.
     */
    public static final RegistryObject<EntityType<FireWhipConstruct>> FIRE_WHIP =
            ENTITY_TYPES.register("fire_whip", () ->
                    EntityType.Builder.<FireWhipConstruct>of(FireWhipConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("fire_whip"));

    private FireEntities() {}

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }
}
