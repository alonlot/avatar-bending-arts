package com.avatarbending.entity.air;

import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.registry.AirItems;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.UUID;

/**
 * The airball (spec 7/8): light, elastic, bounced off the court's poles by airbending. Physics
 * is plain: gravity, air drag, ground friction, and a restitution bounce off any block face.
 * Airbending moves it through {@link #pushByAir}; a fist barely does (canon: "non-airbenders
 * find it nearly impossible"). It scores by entering an {@link AirballGoalBlock}'s cell.
 */
public class AirballEntity extends Entity implements ItemSupplier {
    public static final double GRAVITY = 0.04;
    public static final double DRAG = 0.985;
    public static final double GROUND_FRICTION = 0.9;
    public static final double RESTITUTION = 0.75;
    public static final double MAX_IMPULSE = 2.0;
    public static final double PUNCH = 0.25;
    public static final int MAX_IDLE = 20 * 60 * 3;

    @Nullable private UUID lastPusher;
    private WeakReference<ServerPlayer> lastPusherRef = new WeakReference<>(null);
    private int idleTicks;

    public AirballEntity(EntityType<? extends AirballEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        lastPusher = tag.hasUUID("LastPusher") ? tag.getUUID("LastPusher") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (lastPusher != null) tag.putUUID("LastPusher", lastPusher);
    }

    @Override
    public ItemStack getItem() { return new ItemStack(AirItems.AIRBALL.get()); }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean isAttackable() { return true; }

    /** Plan 4B hook: an air technique struck the ball. */
    public boolean pushByAir(Vec3 impulse, @Nullable ServerPlayer by) {
        if (impulse == null || !Double.isFinite(impulse.x) || !Double.isFinite(impulse.y) || !Double.isFinite(impulse.z)) {
            return false;
        }
        Vec3 i = impulse.length() > MAX_IMPULSE ? impulse.normalize().scale(MAX_IMPULSE) : impulse;
        setDeltaMovement(getDeltaMovement().add(i));
        hasImpulse = true;
        hurtMarked = true;
        idleTicks = 0;
        if (by != null) setPusher(by);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide() || isInvulnerableTo(source)) return false;
        if (!(source.getEntity() instanceof Player p)) return false;
        Vec3 away = position().subtract(p.position());
        away = away.lengthSqr() < 1.0e-6 ? new Vec3(0, 0, 1) : away.normalize();
        setDeltaMovement(getDeltaMovement().add(away.x * PUNCH, 0.12, away.z * PUNCH));
        hurtMarked = true;
        idleTicks = 0;
        if (p instanceof ServerPlayer sp) setPusher(sp);
        return true;
    }

    public Optional<ServerPlayer> lastPusher(ServerLevel level) {
        ServerPlayer live = lastPusherRef.get();
        if (live != null && !live.isRemoved()) return Optional.of(live);
        return lastPusher == null ? Optional.empty()
                : Optional.ofNullable(level.getServer().getPlayerList().getPlayer(lastPusher));
    }

    public void resetTo(Vec3 home) {
        moveTo(home.x, home.y, home.z, 0f, 0f);
        setDeltaMovement(Vec3.ZERO);
        lastPusher = null;
        lastPusherRef = new WeakReference<>(null);
    }

    private void setPusher(ServerPlayer p) {
        lastPusher = p.getUUID();
        lastPusherRef = new WeakReference<>(p);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (!isNoGravity()) v = v.add(0, -GRAVITY, 0);
        setDeltaMovement(v);
        move(MoverType.SELF, v);
        Vec3 after = getDeltaMovement(); // move() zeroes each component that collided
        double vx = after.x, vy = after.y, vz = after.z;
        boolean bounced = false;
        if (horizontalCollision) {
            if (after.x == 0 && Math.abs(v.x) > 1.0e-3) { vx = -v.x * RESTITUTION; bounced = true; }
            if (after.z == 0 && Math.abs(v.z) > 1.0e-3) { vz = -v.z * RESTITUTION; bounced = true; }
        }
        if (verticalCollision) {
            if (Math.abs(v.y) > 0.12) { vy = -v.y * RESTITUTION; bounced = true; } else { vy = 0; }
        }
        double h = onGround() ? GROUND_FRICTION : DRAG;
        setDeltaMovement(vx * h, vy * DRAG, vz * h);

        if (level() instanceof ServerLevel sl) {
            if (bounced && v.lengthSqr() > 0.04) TempleSfx.play(sl, blockPosition(), TempleSfx.Moment.AIRBALL_BOUNCE);
            BlockPos at = blockPosition();
            if (sl.getBlockState(at).getBlock() instanceof AirballGoalBlock) AirballGoalBlock.scored(sl, at, this);
            if (++idleTicks > MAX_IDLE) discard();
        }
    }
}
