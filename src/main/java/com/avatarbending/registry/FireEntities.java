package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.StilettoEntity;
import com.avatarbending.entity.fire.BlazingRingConstruct;
import com.avatarbending.entity.fire.BlazingRingFlamesConstruct;
import com.avatarbending.entity.fire.CampRingConstruct;
import com.avatarbending.entity.fire.FirePillarConstruct;
import com.avatarbending.entity.fire.FireBladeDiscConstruct;
import com.avatarbending.entity.fire.FireCrescentConstruct;
import com.avatarbending.entity.fire.FireKickWaveConstruct;
import com.avatarbending.entity.fire.FireBreathConstruct;
import com.avatarbending.entity.fire.FireDartConstruct;
import com.avatarbending.entity.fire.FireRedirectBlast;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.FireWhipConstruct;
import com.avatarbending.entity.fire.FireballVolleyConstruct;
import com.avatarbending.entity.fire.FlameChargeConstruct;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.entity.fire.JetPropulsionConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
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
     * {@code avatarbending:fire_kick_wave}: Leg Forms' travelling kick wave (a flat piercing sheet,
     * {@link FireKickWaveConstruct}). Tracked and updated like the other projectiles.
     */
    public static final RegistryObject<EntityType<FireKickWaveConstruct>> FIRE_KICK_WAVE =
            ENTITY_TYPES.register("fire_kick_wave", () ->
                    EntityType.Builder.<FireKickWaveConstruct>of(FireKickWaveConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_kick_wave"));

    /** {@code avatarbending:fire_crescent}: Fire Blade's thrown horizontal crescent ({@link FireCrescentConstruct}). */
    public static final RegistryObject<EntityType<FireCrescentConstruct>> FIRE_CRESCENT =
            ENTITY_TYPES.register("fire_crescent", () ->
                    EntityType.Builder.<FireCrescentConstruct>of(FireCrescentConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_crescent"));

    /**
     * {@code avatarbending:blazing_ring_construct}: Blazing Ring's R variant (Task 9), the Sun
     * Warrior's suspended burning circle. A stationary construct: it never moves, so it updates
     * rarely (the sustained effect is anchored to its position, which a viewer already has), but
     * it is tracked out to 4 chunks = 64 blocks like the other fire constructs so viewers that
     * come into range pick the effect up. Fire immune, small box (hits are the pure circle test,
     * not the box).
     */
    public static final RegistryObject<EntityType<BlazingRingConstruct>> BLAZING_RING_CONSTRUCT =
            ENTITY_TYPES.register("blazing_ring_construct", () ->
                    EntityType.Builder.<BlazingRingConstruct>of(BlazingRingConstruct::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("blazing_ring_construct"));

    /**
     * {@code avatarbending:blazing_ring_flames}: one lingering ground flame of Blazing Ring's kick
     * (a stationary {@code BendingConstruct} that stands where a fire block would have; tracked like
     * the ring, fire immune).
     */
    public static final RegistryObject<EntityType<BlazingRingFlamesConstruct>> BLAZING_RING_FLAMES =
            ENTITY_TYPES.register("blazing_ring_flames", () ->
                    EntityType.Builder.<BlazingRingFlamesConstruct>of(BlazingRingFlamesConstruct::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("blazing_ring_flames"));

    /**
     * {@code avatarbending:fire_pillar_construct}: one column of the fire pillar (fire_stream SHIFT). Stationary,
     * fire immune, tracked like the ring so viewers in range see the column.
     */
    public static final RegistryObject<EntityType<FirePillarConstruct>> FIRE_PILLAR_CONSTRUCT =
            ENTITY_TYPES.register("fire_pillar_construct", () ->
                    EntityType.Builder.<FirePillarConstruct>of(FirePillarConstruct::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("fire_pillar_construct"));

    /** {@code avatarbending:camp_ring_construct}: Blazing Ring's full hold, a stationary breathing ring of fire. */
    public static final RegistryObject<EntityType<CampRingConstruct>> CAMP_RING_CONSTRUCT =
            ENTITY_TYPES.register("camp_ring_construct", () ->
                    EntityType.Builder.<CampRingConstruct>of(CampRingConstruct::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("camp_ring_construct"));

    /**
     * {@code avatarbending:fire_dart}: one dart of Fireball Barrage (Task 7), a
     * {@link FireProjectileConstruct}. Same sizing, tracking and update rate as the fireball.
     */
    public static final RegistryObject<EntityType<FireDartConstruct>> FIRE_DART =
            ENTITY_TYPES.register("fire_dart", () ->
                    EntityType.Builder.<FireDartConstruct>of(FireDartConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_dart"));

    /** {@code avatarbending:fire_redirect_blast}: the blast a flame-shield parry sends back (larger than the fireball). */
    public static final RegistryObject<EntityType<FireRedirectBlast>> FIRE_REDIRECT_BLAST =
            ENTITY_TYPES.register("fire_redirect_blast", () ->
                    EntityType.Builder.<FireRedirectBlast>of(FireRedirectBlast::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_redirect_blast"));

    /**
     * {@code avatarbending:fire_volley}: the invisible timer entity that throws the later jabs of a
     * Fireball Barrage (Task 7). It never moves by itself (it follows its caster) and is not
     * saved, so it is tracked at the vanilla minimum rate.
     */
    public static final RegistryObject<EntityType<FireballVolleyConstruct>> FIRE_VOLLEY =
            ENTITY_TYPES.register("fire_volley", () ->
                    EntityType.Builder.<FireballVolleyConstruct>of(FireballVolleyConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(2)
                            .build("fire_volley"));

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

    /**
     * {@code avatarbending:flame_shield_construct}: Flame Shield's disc, wall and sphere (Task 12),
     * one entity type for the three shapes. The disc and the sphere follow their caster, so it is
     * updated every tick; tracked out to 4 chunks = 64 blocks like the other fire constructs. Fire
     * immune. The box is small: hits are the pure shape tests of {@code FlameShieldMath}, not the box.
     */
    public static final RegistryObject<EntityType<FlameShieldConstruct>> FLAME_SHIELD_CONSTRUCT =
            ENTITY_TYPES.register("flame_shield_construct", () ->
                    EntityType.Builder.<FlameShieldConstruct>of(FlameShieldConstruct::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("flame_shield_construct"));

    /**
     * {@code avatarbending:flame_charge_construct}: the invisible timer of a Flame Charge dash
     * (Task 14). It follows its caster (the dash moves the caster every tick), is not saved, and
     * only needs viewers to receive its construct-emitter effects, so it is tracked out to 4
     * chunks like the other fire constructs.
     */
    public static final RegistryObject<EntityType<FlameChargeConstruct>> FLAME_CHARGE_CONSTRUCT =
            ENTITY_TYPES.register("flame_charge_construct", () ->
                    EntityType.Builder.<FlameChargeConstruct>of(FlameChargeConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("flame_charge_construct"));

    /**
     * {@code avatarbending:jet_propulsion_construct}: the invisible timer of a Jet Propulsion
     * flight, air walk or wall run (Task 14). Follows its caster, not saved, tracked like the
     * other fire constructs.
     */
    public static final RegistryObject<EntityType<JetPropulsionConstruct>> JET_PROPULSION_CONSTRUCT =
            ENTITY_TYPES.register("jet_propulsion_construct", () ->
                    EntityType.Builder.<JetPropulsionConstruct>of(JetPropulsionConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("jet_propulsion_construct"));

    /**
     * {@code avatarbending:fire_breath}: Fire Breathing's flame, wall and smoke (Task 15), one
     * {@link FireBreathConstruct} with a mode. It sits at the caster's eye and a cone follows the
     * head, so it updates EVERY tick (the anchored effect is read from its client-side position);
     * fire immune, small box (hits are the pure cone test, not the box), tracked out to 4 chunks
     * like the other fire constructs.
     */
    public static final RegistryObject<EntityType<FireBreathConstruct>> FIRE_BREATH =
            ENTITY_TYPES.register("fire_breath", () ->
                    EntityType.Builder.<FireBreathConstruct>of(FireBreathConstruct::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("fire_breath"));

    /**
     * {@code avatarbending:lightning_bolt_construct}: Lightning's travelling bolt and the redirection
     * stance's return bolt (Task 16), a {@link FireProjectileConstruct}. Same sizing, tracking and
     * update rate as the fireball: it flies 4 blocks per tick, so it is updated EVERY tick, and it is
     * tracked out to 4 chunks = 64 blocks like the other fire constructs (its reach is up to 48).
     */
    public static final RegistryObject<EntityType<LightningBoltConstruct>> LIGHTNING_BOLT_CONSTRUCT =
            ENTITY_TYPES.register("lightning_bolt_construct", () ->
                    EntityType.Builder.<LightningBoltConstruct>of(LightningBoltConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f)
                            .fireImmune()
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("lightning_bolt_construct"));

    /**
     * {@code avatarbending:stiletto} (Plan 1E): Mai's thrown stiletto, a vanilla-style thrown
     * item projectile. Not fire immune, tracked out to 4 chunks, position updates every 10 ticks.
     */
    public static final RegistryObject<EntityType<StilettoEntity>> STILETTO = ENTITY_TYPES.register(
            "stiletto", () -> EntityType.Builder.<StilettoEntity>of(StilettoEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(AvatarBending.MODID + ":stiletto"));

    /**
     * {@code avatarbending:sun_dragon}: Ran or Shaw, the two dragon masters of the Ran and Shaw rite
     * (lane-fire). Scripted by {@code RanShawRite}; tracked out to 8 chunks (128 blocks: they are big and
     * fly high) and updated every tick so the serpentine body trail is smooth.
     */
    public static final RegistryObject<EntityType<com.avatarbending.entity.fire.SunDragonEntity>> SUN_DRAGON =
            ENTITY_TYPES.register("sun_dragon", () ->
                    EntityType.Builder.<com.avatarbending.entity.fire.SunDragonEntity>of(
                                    com.avatarbending.entity.fire.SunDragonEntity::new, MobCategory.MISC)
                            .sized(1.5f, 1.5f)
                            .fireImmune()
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("sun_dragon"));

    private FireEntities() {}

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }
}
