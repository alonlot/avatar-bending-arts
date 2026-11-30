package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A large earth coin (earth spec 6, ruling P-9): ten feet across with a three-foot square hole,
 * the Earth Kingdom insignia made physical. Upright it is a wall section and a vehicle; flat it
 * stacks into a tower; an earthbender can hurl it. Collidable like a boat.
 *
 * <p>The bounding box is not the EntityType's square footprint: {@link #makeBoundingBox()} builds
 * a 3 x 3 x 0.5 slab (upright) or a 3 x 0.5 x 3 disc (flat), snapped to the nearest axis. It is
 * rebuilt every tick, because vanilla's refreshDimensions and the client's lerpTo set a box
 * without consulting it. Entity's constructor defines synched data before its first setPos, so
 * FLAT exists the first time makeBoundingBox runs (verified in the 1.20.1 bytecode).
 */
public class LargeEarthCoinEntity extends Entity {
    public static final double RADIUS = 1.5;
    public static final double THICKNESS = 0.5;
    public static final double HEIGHT = 3.0;
    public static final double DRIVE_SPEED = 0.25;
    public static final double HURL_SPEED = 1.4;
    public static final float IMPACT_DAMAGE = 10f;

    private static final EntityDataAccessor<Boolean> FLAT =
            SynchedEntityData.defineId(LargeEarthCoinEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> THROWN =
            SynchedEntityData.defineId(LargeEarthCoinEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable private UUID throwerId;
    private final Set<Integer> struck = new HashSet<>();

    public LargeEarthCoinEntity(EntityType<? extends LargeEarthCoinEntity> type, Level level) {
        super(type, level);
    }

    public static LargeEarthCoinEntity create(Level level, Vec3 pos, float yaw, boolean flat) {
        LargeEarthCoinEntity coin = new LargeEarthCoinEntity(EarthEntities.LARGE_EARTH_COIN.get(), level);
        coin.setFlat(flat);
        coin.moveTo(pos.x, pos.y, pos.z, snapYaw(yaw), 0f);
        return coin;
    }

    public static float snapYaw(float yaw) {
        return Math.round(Mth.wrapDegrees(yaw) / 90f) * 90f;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FLAT, false);
        entityData.define(THROWN, false);
    }

    public boolean isFlat() {
        return entityData.get(FLAT);
    }

    public void setFlat(boolean flat) {
        entityData.set(FLAT, flat);
        refreshBox();
    }

    public boolean isThrown() {
        return entityData.get(THROWN);
    }

    private void setThrown(boolean thrown) {
        entityData.set(THROWN, thrown);
    }

    /** Upright: true when the disc faces along Z, so its face spans X. */
    public boolean faceAlongZ() {
        float y = Math.abs(Mth.wrapDegrees(getYRot()));
        return y < 45f || y > 135f;
    }

    private void refreshBox() {
        setBoundingBox(makeBoundingBox());
    }

    @Override
    protected AABB makeBoundingBox() {
        double x = getX(), y = getY(), z = getZ();
        if (isFlat()) return new AABB(x - RADIUS, y, z - RADIUS, x + RADIUS, y + THICKNESS, z + RADIUS);
        double half = THICKNESS / 2;
        return faceAlongZ()
                ? new AABB(x - RADIUS, y, z - half, x + RADIUS, y + HEIGHT, z + half)
                : new AABB(x - half, y, z - RADIUS, x + half, y + HEIGHT, z + RADIUS);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FLAT.equals(key)) refreshBox();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    /** Feet at the bottom of the centre hole (upright) or on top of the disc (flat); a player's own
     *  riding offset is -0.35 (verified). */
    @Override
    public double getPassengersRidingOffset() {
        return isFlat() ? THICKNESS + 0.35 : 1.0 + 0.35;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            if (!EarthBenders.isEarthbender(player)) {
                player.displayClientMessage(Component.translatable("message.avatarbending.large_coin_needs_bender"), true);
                return InteractionResult.FAIL;
            }
            return hurl(player, player.getLookAngle()) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (isThrown() || !getPassengers().isEmpty()) return InteractionResult.PASS;
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /** An earthbender hurls the coin (catapult shot / thrown projectile). */
    public boolean hurl(Player thrower, Vec3 direction) {
        if (isFlat() || !getPassengers().isEmpty()) return false;
        throwerId = thrower.getUUID();
        struck.clear();
        setThrown(true);
        setDeltaMovement(direction.normalize().scale(HURL_SPEED).add(0, 0.25, 0));
        EarthSounds.play(level(), null, getX(), getY(), getZ(), EarthSounds.LARGE_COIN_HURL, SoundSource.PLAYERS, 1.0f, 1.0f);
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        refreshBox();
        if (level().isClientSide) return;
        driveTick(getFirstPassenger());
    }

    /** One tick of motion: an earthbender rider drives, anything else coasts under gravity. */
    public void driveTick(@Nullable Entity rider) {
        Vec3 motion = getDeltaMovement();
        if (!isThrown() && !isFlat() && rider instanceof Player driver && driver.zza > 0f
                && EarthBenders.isEarthbender(driver)) {
            setYRot(driver.getYRot() + 90f);   // the disc rolls edge-first along the rider's heading
            refreshBox();
            Vec3 heading = Vec3.directionFromRotation(0f, driver.getYRot());
            motion = new Vec3(heading.x * DRIVE_SPEED, motion.y, heading.z * DRIVE_SPEED);
        } else if (!isThrown()) {
            motion = new Vec3(motion.x * 0.5, motion.y, motion.z * 0.5);
        }
        motion = motion.add(0, -0.08, 0);
        setDeltaMovement(motion);
        if (isThrown()) strikeAlong(motion);
        move(MoverType.SELF, getDeltaMovement());
        if (isThrown() && (onGround() || horizontalCollision)) {
            setThrown(false);
            struck.clear();
            EarthSounds.play(level(), null, getX(), getY(), getZ(), EarthSounds.LARGE_COIN_IMPACT, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
    }

    private void strikeAlong(Vec3 motion) {
        Entity thrower = throwerId != null && level() instanceof ServerLevel sl ? sl.getEntity(throwerId) : null;
        AABB sweep = getBoundingBox().expandTowards(motion).inflate(0.2);
        for (Entity e : level().getEntities(this, sweep, e -> e instanceof LivingEntity && e != thrower
                && !struck.contains(e.getId()) && !isPassengerOfSameVehicle(e))) {
            struck.add(e.getId());
            e.hurt(damageSources().thrown(this, thrower), IMPACT_DAMAGE);
            e.push(motion.x * 0.5, 0.3, motion.z * 0.5);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isInvulnerableTo(source)) return false;
        if (source.getEntity() instanceof Player player && source.getDirectEntity() == player) {
            if (!player.getAbilities().instabuild) spawnAtLocation(new ItemStack(EarthItems.LARGE_EARTH_COIN.get()));
            ejectPassengers();
            discard();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(EarthItems.LARGE_EARTH_COIN.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Flat", isFlat());
        tag.putBoolean("Thrown", isThrown());
        if (throwerId != null) tag.putUUID("Thrower", throwerId);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setFlat(tag.getBoolean("Flat"));
        setThrown(tag.getBoolean("Thrown"));
        throwerId = tag.hasUUID("Thrower") ? tag.getUUID("Thrower") : null;
    }
}
