package com.avatarbending.entity;

import com.avatarbending.registry.FireEntities;
import com.avatarbending.registry.FireItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * A thrown stiletto (Mai, Fire spec section 5).
 *
 * <ul>
 *   <li><b>Server authority:</b> damage is dealt only on the server; the client copy just flies
 *       (it is drawn by vanilla's ThrownItemRenderer, registered in client-only code).</li>
 *   <li><b>Bounded:</b> it despawns {@link #MAX_FLIGHT_TICKS} ticks after being thrown even if it
 *       never hits anything (the count is saved, so unloading and reloading cannot extend it).</li>
 *   <li><b>No block edits, no sticking:</b> a block hit does not call vanilla's
 *       {@code Projectile#onHitBlock}, so it does not trigger target blocks, bells or any other
 *       {@code onProjectileHit} block behaviour. The knife simply stops.</li>
 *   <li><b>No duplication:</b> every ending (entity hit, block hit, timeout) runs through
 *       {@link #finish}, which is guarded by a flag, discards the entity and drops <i>one</i> item
 *       to be picked up again, unless the entity was thrown from creative mode, where throwing
 *       consumed nothing so nothing is returned. {@code /kill}, void and similar removals drop
 *       nothing (the knife is lost, never doubled).</li>
 * </ul>
 *
 * <p>Networking: the spawn packet is vanilla's {@code Projectile#getAddEntityPacket}, which
 * resolves the entity type by registry id and already carries the owner id. Forge 47.4.23 does
 * not patch it and the stiletto has no extra spawn data, so Forge's custom spawn packet
 * ({@code NetworkHooks#getEntitySpawningPacket}) is deliberately not used (it would drop the
 * owner id that the vanilla packet carries).
 */
public class StilettoEntity extends ThrowableItemProjectile {
    public static final float DAMAGE = 5.0f;
    /** 5 seconds of flight; at the throw speed of 2 blocks per tick this is far more than any range. */
    public static final int MAX_FLIGHT_TICKS = 100;

    private int flightTicks;
    private boolean retrievable = true;
    private boolean finished;

    public StilettoEntity(EntityType<? extends StilettoEntity> type, Level level) {
        super(type, level);
    }

    public StilettoEntity(Level level, LivingEntity owner) {
        super(FireEntities.STILETTO.get(), owner, level);
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return FireItems.STILETTO.get();
    }

    /** False when the throw consumed nothing (creative): the entity then returns no item. */
    public void setRetrievable(boolean retrievable) {
        this.retrievable = retrievable;
    }

    public boolean isRetrievable() {
        return retrievable;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !isRemoved() && ++flightTicks >= MAX_FLIGHT_TICKS) {
            finish();
        }
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity target = result.getEntity();
        target.hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        finish();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        // Deliberately no super call: see the class comment (no block interaction at all).
        if (level().isClientSide) return;
        finish();
    }

    /** The single exit: returns at most one stiletto item, then removes the entity. */
    private void finish() {
        if (finished || level().isClientSide) return;
        finished = true;
        if (retrievable) {
            ItemStack back = getItem().copyWithCount(1);
            level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), back));
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FlightTicks", flightTicks);
        tag.putBoolean("Retrievable", retrievable);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flightTicks = Math.max(0, Math.min(MAX_FLIGHT_TICKS, tag.getInt("FlightTicks")));
        retrievable = !tag.contains("Retrievable") || tag.getBoolean("Retrievable");
    }
}
