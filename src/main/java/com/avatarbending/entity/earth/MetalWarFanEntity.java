package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kyoshi's metal war fan, thrown and returned (earth spec 6; plan Task 5 ruling): it flies
 * straight (no gravity) for {@link #OUTBOUND_TICKS} or until it strikes something, then turns back
 * through blocks toward the thrower's eyes and is caught within {@link #CATCH_DISTANCE}. If the
 * thrower is gone, or after {@link #MAX_LIFE_TICKS}, it drops as an item. Server-authoritative;
 * the client draws it spinning flat ({@code client.earth.ThrownKitRenderer}).
 */
public class MetalWarFanEntity extends ThrowableItemProjectile {
    public static final int OUTBOUND_TICKS = 12;
    public static final int MAX_LIFE_TICKS = 100;
    public static final float DAMAGE = 6.0f;
    public static final double RETURN_SPEED = 1.2;
    public static final double CATCH_DISTANCE = 1.5;

    private boolean returning;
    private int life;

    public MetalWarFanEntity(EntityType<? extends MetalWarFanEntity> type, Level level) {
        super(type, level);
    }

    public MetalWarFanEntity(Level level, LivingEntity thrower) {
        super(EarthEntities.METAL_WAR_FAN.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return EarthItems.METAL_WAR_FAN.get();
    }

    @Override
    protected float getGravity() {
        return 0f;
    }

    public boolean isReturning() {
        return returning;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && super.canHitEntity(entity);
    }

    @Override
    protected void onHit(HitResult result) {
        // On the way back the fan cuts through walls to its thrower: blocks no longer stop it.
        if (returning && result.getType() == HitResult.Type.BLOCK) return;
        super.onHit(result);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide) return;
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        returning = true;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        returning = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        life++;
        if (life >= OUTBOUND_TICKS) returning = true;
        Entity owner = getOwner();
        if (life >= MAX_LIFE_TICKS || owner == null || !owner.isAlive() || owner.level() != level()) {
            spawnAtLocation(getItem().copy());
            discard();
            return;
        }
        if (returning) {
            noPhysics = true;
            Vec3 toOwner = owner.getEyePosition().subtract(position());
            if (toOwner.length() <= CATCH_DISTANCE) {
                catchBy(owner);
                return;
            }
            setDeltaMovement(toOwner.normalize().scale(RETURN_SPEED));
        }
    }

    private void catchBy(Entity owner) {
        if (owner instanceof Player player) {
            if (!player.getAbilities().instabuild && !player.getInventory().add(getItem().copy())) {
                player.drop(getItem().copy(), false);
            }
            level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    EarthSounds.WAR_FAN_CATCH.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        } else {
            spawnAtLocation(getItem().copy());
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Returning", returning);
        tag.putInt("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        returning = tag.getBoolean("Returning");
        life = tag.getInt("Life");
    }
}
