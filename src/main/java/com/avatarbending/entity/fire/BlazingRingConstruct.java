package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.fire.BlazingRingMath;
import com.avatarbending.ability.fire.BlazingRingVfx;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Blazing Ring's R variant (Fire spec ability 5; canon "Sun Warrior suspended burning circle"):
 * a horizontal circle of fire hanging in the air for {@link BlazingRingMath#RING_LIFE_TICKS}
 * ticks. The second {@link BendingConstruct} user of Plan 1D (after Fire Blade's disc, which is a
 * {@code FireProjectileConstruct}); this one is a plain stationary construct.
 *
 * <p><b>Hit rule.</b> Every tick, every living creature whose box touches the flame band of the
 * circle ({@link BlazingRingMath#touchesRing}) is hurt ONCE over the ring's whole life
 * ({@code damageOnce}: the dedup is shared and a refused hit still counts as that creature's one
 * hit). Only if the hit LANDED (milestone review M1) is the creature thrown outward and set alight
 * for {@link BlazingRingMath#RING_IGNITE_SECONDS}; a refused hit (PvP off, a claim mod, Fire
 * Resistance, a fire-immune mob) does nothing more. The owner, and what the owner is riding, are
 * never hurt. Standing in the middle of the circle is safe.
 *
 * <p><b>Damage</b> is {@code FireDamage.source(level, ring, owner)} (direct entity the ring, causing
 * entity the owner), scaled ONCE at cast time by the caster's {@code FireDamage.scale} and stored
 * on the ring (saved with it). If the owner is offline the ring hurts nobody and discards itself
 * (a null causing entity would bypass PvP-off and claim protection).
 *
 * <p><b>Visuals</b> arrive through the VfxSpec seam only: one anchored sustained effect started on
 * the first tick ({@link BlazingRingVfx#suspended}) and stopped on expiry, followed by a collapse
 * one-shot. The entity renderer is a no-op.
 *
 * <p>Spawn it with {@link #spawnRing}. Deviation from the plan's draft (labelled): the plan
 * sampled twelve 0.8 block boxes round the circle and damaged without a source; this tests the
 * whole box against the circle's band exactly, damages through {@code FireDamage}, and ignites
 * only on a landed hit.
 */
public class BlazingRingConstruct extends BendingConstruct {

    /** Damage per hit, already scaled; negative = never configured (a corrupt save): discards itself. */
    private float damage = -1f;
    private VfxRamp ramp = VfxRamp.FIRE;
    @Nullable private VfxHandle effect;

    public BlazingRingConstruct(EntityType<? extends BlazingRingConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Spawns a ring for {@code owner} centred on {@code centre} (the middle of the circle, at the
     * height of its flame band).
     */
    public static BlazingRingConstruct spawnRing(ServerPlayer owner, ResourceLocation abilityId, Vec3 centre,
                                                 float scaledDamage, VfxRamp ramp, int lifeTicks) {
        if (!(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) {
            throw new IllegalArgumentException("damage " + scaledDamage);
        }
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.BLAZING_RING_CONSTRUCT.get(), owner,
                abilityId, centre, lifeTicks, e -> {
                    e.damage = scaledDamage;
                    e.ramp = ramp;
                });
    }

    /** The damage each creature touching the ring takes, once. */
    public float damage() { return damage; }

    public VfxRamp ramp() { return ramp; }

    @Override
    protected void constructTick() {
        if (damage < 0f || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (effect == null) {
            effect = vfx().startAnchored(BlazingRingVfx.suspended(ramp));
        }
        if (lifeTicks() % 20 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS,
                    0.8f, 0.9f);
        }

        double cx = getX(), cy = getY(), cz = getZ();
        double reach = BlazingRingMath.RING_RADIUS + BlazingRingMath.RING_HALF_WIDTH;
        AABB search = new AABB(cx - reach, cy - BlazingRingMath.RING_HALF_HEIGHT, cz - reach,
                cx + reach, cy + BlazingRingMath.RING_HALF_HEIGHT, cz + reach);
        ServerPlayer owner = owner();
        if (owner == null) {
            // Owner offline: a ring with no attacker must not hurt anyone. Damage with a null causing
            // entity is not attributed to a player, so it sails past PvP-off, teams and claim mods that
            // key on the attacker. The ring fizzles out instead of going on as an anonymous hazard.
            onExpire();
            discard();
            return;
        }
        DamageSource source = FireDamage.source(level, this, owner);

        // Two single-pass steps on purpose (see BendingConstruct.hitOnce): the candidate query, then
        // the exact band test and the once-only dedup inside damageOnce.
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !isOwnersVehicle(owner, e))) {
            AABB box = target.getBoundingBox();
            if (!BlazingRingMath.touchesRing(cx, cy, cz, BlazingRingMath.RING_RADIUS,
                    BlazingRingMath.RING_HALF_WIDTH, BlazingRingMath.RING_HALF_HEIGHT,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) {
                continue;
            }
            if (!damageOnce(target, damage, source)) continue; // refused or already hit: nothing more
            double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double[] push = BlazingRingMath.knockback(target.getX() - cx, target.getZ() - cz,
                    BlazingRingMath.RING_KNOCKBACK, BlazingRingMath.RING_LIFT, resistance);
            target.setDeltaMovement(target.getDeltaMovement().add(push[0], push[1], push[2]));
            target.hurtMarked = true; // a player target only receives velocity if it is flagged
            target.setSecondsOnFire(BlazingRingMath.RING_IGNITE_SECONDS);
        }
    }

    /** A rider's own mount (or what it shares a vehicle with) is never burned by its rider's ring. */
    private static boolean isOwnersVehicle(@Nullable ServerPlayer owner, Entity other) {
        return owner != null && (other == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(other));
    }

    @Override
    protected void onExpire() {
        if (damage < 0f) return; // never configured: nothing was drawn
        if (effect != null) effect.stop();
        vfx().play(BlazingRingVfx.fizzle(position(), ramp));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (damage < 0f) return;
        tag.putFloat("Damage", damage);
        tag.putString("Ramp", ramp.name());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.effect = null; // a reloaded ring restarts its sustained effect on its next tick
        this.damage = -1f;
        this.ramp = VfxRamp.FIRE;
        if (!tag.contains("Damage", 99)) return;
        float saved = tag.getFloat("Damage");
        if (saved >= 0f && Float.isFinite(saved)) this.damage = saved;
        try {
            this.ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            this.ramp = VfxRamp.FIRE;
        }
    }
}
