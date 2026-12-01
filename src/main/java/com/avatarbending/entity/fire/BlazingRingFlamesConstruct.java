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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One lingering ground flame of Blazing Ring's kick: it stands where a fire block would have, but is
 * owned by the ring, places no block and is drawn with the VFX toolkit only
 * ({@link BlazingRingVfx#groundFlame}). It burns for {@link BlazingRingMath#GROUND_FLAME_LIFE_TICKS}
 * ticks; every {@link BlazingRingMath#GROUND_FLAME_PULSE_TICKS} ticks it hurts each living creature
 * standing in it (fire-bending damage attributed to the owner, scaled once at cast time) and, only if
 * that hit landed, sets it alight. The owner and what the owner rides are never hurt. If the owner is
 * offline the flame goes out (a null causing entity would bypass PvP-off and claim protection).
 */
public class BlazingRingFlamesConstruct extends BendingConstruct {

    /** Damage per pulse, already scaled; negative = never configured (a corrupt save): discards itself. */
    private float damage = -1f;
    private VfxRamp ramp = VfxRamp.FIRE;
    @Nullable private VfxHandle effect;

    public BlazingRingFlamesConstruct(EntityType<? extends BlazingRingFlamesConstruct> type, Level level) {
        super(type, level);
    }

    /** Spawns a ground flame for {@code owner} standing on the ground at {@code at}. */
    public static BlazingRingFlamesConstruct spawnFlame(ServerPlayer owner, ResourceLocation abilityId, Vec3 at,
                                                        float scaledDamage, VfxRamp ramp, int lifeTicks) {
        if (!(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) {
            throw new IllegalArgumentException("damage " + scaledDamage);
        }
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.BLAZING_RING_FLAMES.get(), owner,
                abilityId, at, lifeTicks, e -> {
                    e.damage = scaledDamage;
                    e.ramp = ramp;
                });
    }

    public float damage() { return damage; }

    public VfxRamp ramp() { return ramp; }

    @Override
    protected void constructTick() {
        if (damage < 0f || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null) {
            onExpire();
            discard();
            return;
        }
        if (effect == null) {
            effect = vfx().startAnchored(BlazingRingVfx.groundFlame(ramp));
            vfx().play(BlazingRingVfx.groundScorch(position(), lifeTicks()));
        }
        if ((lifeTicks() + 1) % BlazingRingMath.GROUND_FLAME_PULSE_TICKS != 0) return;
        vfx().play(BlazingRingVfx.groundSmoke(position()));

        double r = BlazingRingMath.GROUND_FLAME_RADIUS;
        AABB column = new AABB(getX() - r, getY() - 0.2, getZ() - r,
                getX() + r, getY() + BlazingRingMath.GROUND_FLAME_HEIGHT, getZ() + r);
        DamageSource source = FireDamage.source(level, this, owner);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, column,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !isOwnersVehicle(owner, e))) {
            if (!target.hurt(source, damage)) continue; // refused: not set alight either
            target.setSecondsOnFire(BlazingRingMath.GROUND_FLAME_IGNITE_SECONDS);
        }
    }

    private static boolean isOwnersVehicle(ServerPlayer owner, Entity other) {
        return other == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(other);
    }

    @Override
    protected void onExpire() {
        if (effect != null) effect.stop();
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
        this.effect = null; // a reloaded flame restarts its sustained effect on its next tick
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
