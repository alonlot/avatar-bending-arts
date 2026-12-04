package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.air.bending.HoverMath;
import com.avatarbending.core.air.bending.ScooterSeat;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The air scooter's ball (air spec ability 11): a spinning sphere of air the bender RIDES, a real
 * vehicle. The bender stands on top of it (Forge {@code shouldRiderSit} false: adults ride standing,
 * spec), a passenger sits behind on the same ball, and the ball itself is steered by its rider's
 * own client exactly like a boat or a horse: the walk keys and the look drive it, it climbs a block
 * and rolls on over water. The server accepts the rider's vehicle moves (vanilla
 * move-vehicle checks) and owns everything else: life, the channel, the air wheel's cutting, the
 * look ({@code AirMobilityVfx}, anchored to this entity).
 *
 * <p>Modes (synced): {@link Mode#RIDE} the fast ride; {@link Mode#HOVER} the held, stationary
 * levitation (spec: "hold stationary: levitate in place 5-10 seconds"), the ball rising a block and
 * holding still whatever the keys say; {@link Mode#WHEEL} the air wheel, a taller sphere spinning
 * round the bender, who runs inside it at ground level.
 *
 * <p>Never saved: a reloaded world has no rider to resume.
 */
public class AirScooterConstruct extends BendingConstruct {
    public enum Mode { RIDE, HOVER, WHEEL }

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(AirScooterConstruct.class, EntityDataSerializers.INT);
    /** Synced: the sneak held at the mount is still held (both sides refuse a sneak-dismount meanwhile). */
    private static final EntityDataAccessor<Boolean> SNEAK_LOCK =
            SynchedEntityData.defineId(AirScooterConstruct.class, EntityDataSerializers.BOOLEAN);
    /** Synced: the rider sits on the ball (still for a second), lowered onto its top; see {@link ScooterSeat}. */
    private static final EntityDataAccessor<Boolean> SEATED =
            SynchedEntityData.defineId(AirScooterConstruct.class, EntityDataSerializers.BOOLEAN);
    /** CONSTANT: server ticks the rider's sneak must stay let go before the lock opens (the client re-sends a held key). */
    public static final int SNEAK_LOCK_RELEASE_TICKS = 4;
    /** CONSTANT: top speed (blocks/tick) of the ride and of the wheel; the rider's keys reach it in a few ticks. */
    public static final double RIDE_SPEED = 0.62;
    public static final double WHEEL_SPEED = 0.45;
    /** CONSTANT: fraction of the way to the wanted velocity the ball goes each tick (its responsiveness). */
    public static final double ACCEL = 0.22;
    /** CONSTANT: height of the rider's feet above the ball's base (the ball's diameter, 2 x BALL_RADIUS), and in the wheel. */
    public static final double RIDE_OFFSET = 1.0;
    public static final double WHEEL_OFFSET = 0.15;
    /** CONSTANT: how high the held ball levitates above the ground (blocks). */
    public static final double HOVER_HEIGHT = 0.9;
    /** CONSTANT: the ball's own gravity (blocks/tick^2) when it rolls off an edge. */
    public static final double GRAVITY = 0.06;
    /** CONSTANT: how far behind the bender a passenger sits on the ball (separated enough that a side view sees both). */
    public static final double PASSENGER_BACK = 0.65;
    /** CONSTANT: with a passenger the ball is grown to this radius (see AirMobilityVfx.BALL_RADIUS_PASSENGER). */
    public static final double PASSENGER_BALL_RADIUS = 0.85;
    /**
     * Height of a seated passenger's feet above the ball's base: the hips (0.75 above the feet) rest on the
     * grown ball's surface {@link #PASSENGER_BACK} behind its centre.
     */
    public static final double PASSENGER_SEAT = PASSENGER_BALL_RADIUS
            + Math.sqrt(PASSENGER_BALL_RADIUS * PASSENGER_BALL_RADIUS - PASSENGER_BACK * PASSENGER_BACK) - 0.75;

    @Nullable private VfxHandle look;
    /** Set by the channel just before it puts its riders down. */
    private boolean releasing;
    /** Consecutive server ticks the rider has not been sneaking, while locked. */
    private int sneakFreeTicks;

    public AirScooterConstruct(EntityType<? extends AirScooterConstruct> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0f);
    }

    /** Spawns the ball under {@code rider} and mounts them (and a passenger behind them, if any). */
    public static AirScooterConstruct mount(ServerPlayer rider, ResourceLocation abilityId, Mode mode, int lifeTicks,
                                            @Nullable Entity passenger) {
        AirScooterConstruct ball = BendingConstruct.spawn(rider.serverLevel(), AirAbilityEntities.AIR_SCOOTER.get(), rider,
                abilityId, rider.position(), lifeTicks, e -> {
                    e.entityData.set(MODE, mode.ordinal());
                    e.entityData.set(SNEAK_LOCK, rider.isShiftKeyDown());
                    e.setYRot(rider.getYRot());
                });
        rider.startRiding(ball, true);
        if (passenger != null && passenger != rider && passenger.isAlive() && !passenger.isPassenger()) {
            passenger.startRiding(ball, true);
        }
        return ball;
    }

    public Mode mode() {
        int i = entityData.get(MODE);
        return i >= 0 && i < Mode.values().length ? Mode.values()[i] : Mode.RIDE;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MODE, Mode.RIDE.ordinal());
        entityData.define(SNEAK_LOCK, false);
        entityData.define(SEATED, false);
    }

    /** True while the rider sits cross-legged on the ball (a still, lone rider); synced to every viewer. */
    public boolean seated() { return entityData.get(SEATED); }

    /** Server side: sit the rider on the ball or stand them up. */
    public void setSeated(boolean seated) { entityData.set(SEATED, seated); }

    /** Height of the lone bender's feet above the ball's base: standing on top, or lowered by {@link ScooterSeat#SIT_DROP} when seated. */
    public double riderFeetOffset() {
        return RIDE_OFFSET - (seated() && mode() != Mode.WHEEL && getPassengers().size() <= 1 ? ScooterSeat.SIT_DROP : 0.0);
    }

    /** Starts (or re-aims) the ball's anchored look; it is stopped when the ball goes. Server side. */
    public void showLook(VfxSpec spec) {
        if (look == null || look.isStopped()) look = vfx().startAnchored(spec);
        else look.update(spec);
    }

    /** A one-shot effect from the ball (a cut, a bump). Server side. */
    public void flash(VfxSpec spec) { vfx().play(spec); }

    @Nullable public VfxHandle look() { return look; }

    /** The channel is ending the ride: from now on the riders may be put down. */
    public void release() { releasing = true; }

    /**
     * Whether a dismount should be refused: only while the sneak held AT THE MOUNT is still held (the
     * air wheel is cast with sneak held, and vanilla dismounts a sneaking passenger at once). Once it
     * is let go, a fresh sneak gets off as on any vehicle, which ends the channel.
     */
    public boolean holdsOn(Entity rider) { return !releasing && !isRemoved() && entityData.get(SNEAK_LOCK); }

    @Override
    protected void constructTick() {
        if (getPassengers().isEmpty()) {
            discard(); // the rider got off: the ball dissolves
            return;
        }
        if (entityData.get(SNEAK_LOCK)) {
            sneakFreeTicks = getFirstPassenger().isShiftKeyDown() ? 0 : sneakFreeTicks + 1;
            if (sneakFreeTicks >= SNEAK_LOCK_RELEASE_TICKS) entityData.set(SNEAK_LOCK, false);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isControlledByLocalInstance()) drive();
    }

    /**
     * The rider's own client steers the ball (as a boat): the walk keys relative to the look, the
     * ball easing toward the wanted velocity; gravity off an edge; over water it skims the surface;
     * held (HOVER) it rises to {@link #HOVER_HEIGHT} and holds still.
     */
    private void drive() {
        LivingEntity rider = getControllingPassenger();
        if (rider == null) return;
        setYRot(rider.getYRot());
        Mode mode = mode();
        Vec3 v = getDeltaMovement();
        TargetingMath.Vec want = mode == Mode.HOVER ? TargetingMath.Vec.ZERO
                : HoverMath.steer(rider.xxa, rider.zza, rider.getYRot(), mode == Mode.WHEEL ? WHEEL_SPEED : RIDE_SPEED);
        double vx = v.x + (want.x() - v.x) * ACCEL;
        double vz = v.z + (want.z() - v.z) * ACCEL;
        double vy = v.y;
        boolean water = level().getFluidState(blockPosition()).is(FluidTags.WATER)
                || level().getFluidState(BlockPos.containing(getX(), getY() - 0.2, getZ())).is(FluidTags.WATER);
        if (mode == Mode.HOVER) {
            vy = HoverMath.ballSpeed(getY(), groundBelow() + HOVER_HEIGHT);
        } else if (water) {
            vy = Math.max(vy, 0.08); // the spinning ball skims the surface
        } else if (onGround()) {
            vy = 0.0;
        } else {
            vy = Math.max(-1.5, vy - GRAVITY);
        }
        Vec3 next = new Vec3(vx, vy, vz);
        setDeltaMovement(next);
        move(MoverType.SELF, next);
    }

    /** Y of the first solid or liquid surface at or under the ball (8 blocks), else the ball's own y. */
    private double groundBelow() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(getY() - 0.01);
        for (int y = top; y >= top - 8; y--) {
            p.set(getX(), y, getZ());
            if (!level().getFluidState(p).isEmpty()) return y + level().getFluidState(p).getHeight(level(), p);
            var shape = level().getBlockState(p).getCollisionShape(level(), p);
            if (!shape.isEmpty()) return y + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return getY();
    }

    // ------------------------------------------------------------------ riding

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof Player p ? p : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) { return getPassengers().size() < 2; }

    @Override
    public double getPassengersRidingOffset() {
        if (mode() == Mode.WHEEL) return WHEEL_OFFSET;
        return getPassengers().size() > 1 ? 2 * PASSENGER_BALL_RADIUS : RIDE_OFFSET; // the grown ball's top
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        // The standing rider's soles are placed exactly RIDE_OFFSET above the ball's base (the ball top); the
        // player's own riding offset (-0.35) would sink the feet into the ball. The wheel keeps its old placement.
        double y = getY() + getPassengersRidingOffset()
                + (mode() == Mode.WHEEL || ridesSeated(passenger) ? passenger.getMyRidingOffset() : 0.0);
        if (mode() != Mode.WHEEL && getPassengers().size() <= 1) y = getY() + riderFeetOffset(); // lowered onto the ball when seated
        Vec3 at = new Vec3(getX(), y, getZ());
        if (ridesSeated(passenger)) {
            at = new Vec3(getX(), getY() + PASSENGER_SEAT, getZ()); // sitting on the ball's top, not standing in it
            Vec3 back = Vec3.directionFromRotation(0f, getYRot()).scale(-PASSENGER_BACK);
            at = at.add(back);
        }
        if (ridesSeated(passenger) && passenger instanceof LivingEntity seated) {
            seated.setYBodyRot(getYRot()); // sits facing the way the ball goes
            seated.setYHeadRot(getYRot());
            seated.setYRot(getYRot());
        }
        move.accept(passenger, at.x, at.y, at.z);
    }

    /** True for a passenger carried behind the bender: it sits on the ball; the bender stands. */
    public boolean ridesSeated(Entity rider) { return getPassengers().indexOf(rider) > 0; }

    /**
     * The bender rides standing (spec 11) and a passenger sits. Forge decides this per vehicle, so with a
     * passenger aboard the vehicle seats its riders and the bender's own scooter clip keys the legs and arms
     * (the standing pose); alone, nobody sits.
     */
    @Override
    public boolean shouldRiderSit() { return getPassengers().size() > 1; }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(getX(), getY() + 0.05, getZ());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (look != null) look.stop();
        super.remove(reason);
    }

    @Override public boolean shouldBeSaved() { return false; }

}
