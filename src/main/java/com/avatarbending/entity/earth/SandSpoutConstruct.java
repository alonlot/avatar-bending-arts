package com.avatarbending.entity.earth;

import com.avatarbending.ability.earth.SandSpoutShape;
import com.avatarbending.ability.earth.SandSpoutVfx;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.world.earth.EarthArmorEffects;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A whirling column of sand (earth spec #11, canon <i>sand spout</i>; Si Wong sandbenders, Lin and
 * Su spouting Zaheer). Drawn with the sand block's own model as a turning, funnel-shaped stack
 * (P-15, {@code SandSpoutRenderer}); every particle it emits is {@link SandSpoutVfx}.
 *
 * <p>Unridden ({@link #lift}) it grows out of the sand under a target, throws whatever stands in it
 * upward, spins it round and disorients it (nausea; Si Wong sandbender goggles keep the sand out of
 * a player's eyes: {@link EarthArmorEffects#immuneToDustBlind}). Ridden ({@link #ride}) it rises
 * under its bender and carries them along their look over sand; the moment it leaves sand it
 * slumps (it sinks back down with the rider on it, fast) and is gone. A rider who dismounts ends
 * it the same way. Never a world edit: the sand is borrowed from the ground's surface and returns
 * as falling grit.
 */
public class SandSpoutConstruct extends BendingConstruct {
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(SandSpoutConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_RIDDEN =
            SynchedEntityData.defineId(SandSpoutConstruct.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockState> DATA_SAND =
            SynchedEntityData.defineId(SandSpoutConstruct.class, EntityDataSerializers.BLOCK_STATE);

    public static final float MAX_HEIGHT = SandSpoutShape.MAX_HEIGHT;
    /** Blocks per tick an unridden spout grows; a ridden one grows slower (it carries a body). */
    static final float GROW = 0.6f;
    static final float GROW_RIDDEN = 0.5f;
    /** Blocks per tick the slumping spout sinks, the rider standing on it (a seven-block spout takes about a second and a half). */
    static final float SLUMP = 0.22f;
    /** Horizontal radius of the column's grip on whatever stands in it. */
    static final double GRIP_RADIUS = 1.2;
    static final double LIFT_SPEED = 0.42;
    /** Degrees a caught creature is spun round per tick. */
    static final float SPIN = 35f;
    static final int NAUSEA_TICKS = 100;
    /** Blocks per tick a ridden spout travels along the rider's look (4 blocks a second), once it stands this tall. */
    static final double TRAVEL = 0.2;
    static final float TRAVEL_FROM_HEIGHT = 2f;

    private float targetHeight = 3f;
    private boolean slumping;
    private boolean riderAnimating;
    /** Ticks into a ride when the rider's spiral loop takes over from the release clip. */
    static final int RIDE_POSE_AFTER = 20;
    private final Set<UUID> disoriented = new HashSet<>();

    public SandSpoutConstruct(EntityType<? extends SandSpoutConstruct> type, Level level) {
        super(type, level);
    }

    private static ResourceLocation id() {
        return new ResourceLocation("avatarbending", "sand_spout");
    }

    /** An unridden spout at {@code base} (the top of the sand), growing to {@code height}. */
    public static SandSpoutConstruct lift(ServerLevel level, EntityType<SandSpoutConstruct> type, ServerPlayer owner,
                                          Vec3 base, BlockState sand, float height, int life) {
        return BendingConstruct.spawn(level, type, owner, id(), base, life, s -> {
            s.targetHeight = clampHeight(height);
            s.entityData.set(DATA_SAND, sand);
        });
    }

    /** A spout rising under {@code rider}, who stands on it and is carried along their look over sand. */
    public static SandSpoutConstruct ride(ServerLevel level, EntityType<SandSpoutConstruct> type, ServerPlayer rider,
                                          BlockState sand, float height, int life) {
        SandSpoutConstruct spout = BendingConstruct.spawn(level, type, rider, id(), rider.position(), life, s -> {
            s.targetHeight = clampHeight(height);
            s.entityData.set(DATA_SAND, sand);
            s.entityData.set(DATA_RIDDEN, true);
        });
        rider.startRiding(spout, true);
        return spout;
    }

    static float clampHeight(float h) {
        return Float.isFinite(h) ? Math.max(1f, Math.min(h, MAX_HEIGHT)) : 3f;
    }

    public float height() { return this.entityData.get(DATA_HEIGHT); }

    public boolean ridden() { return this.entityData.get(DATA_RIDDEN); }

    public BlockState sand() { return this.entityData.get(DATA_SAND); }

    public boolean slumping() { return slumping; }

    private void setHeight(float h) { this.entityData.set(DATA_HEIGHT, Math.max(0f, Math.min(h, MAX_HEIGHT))); }

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        if (slumping) {
            tickSlump(level);
            return;
        }
        float h = height();
        if (ridden()) {
            Entity first = getFirstPassenger();
            if (!(first instanceof ServerPlayer rider) || !rider.isAlive()) {
                if (first == null) startSlump(level); else collapse();
                return;
            }
            rider.fallDistance = 0f;
            boolean risen = h >= targetHeight - 0.01f;
            Vec3 dir = EarthTargets.horizontalLook(rider);
            double step = h >= TRAVEL_FROM_HEIGHT ? TRAVEL : 0.0;
            double nx = getX() + dir.x * step;
            double nz = getZ() + dir.z * step;
            BlockPos ground = EarthTargets.groundBelow(level, BlockPos.containing(nx, getY() + 0.5, nz), 3);
            if (ground == null || !level.getBlockState(ground).is(BlockTags.SAND)) {
                startSlump(level);
                return;
            }
            setPos(nx, ground.getY() + 1.0, nz);
            if (!riderAnimating && tickCount >= RIDE_POSE_AFTER) {
                // the release clip has played out: the rider keeps the sandbending spiral going
                AnimationSync.broadcastPhase(rider, "avatarbending:sand_spout", AnimationPhase.LOOP);
                riderAnimating = true;
            }
            if (!risen) setHeight(Math.min(targetHeight, h + GROW_RIDDEN));
        } else {
            if (h < targetHeight) setHeight(Math.min(targetHeight, h + GROW));
            grip(level);
        }
        SandSpoutVfx.whirl(level, position(), height(), sand(), tickCount);
        if ((tickCount & 1) == 0 && height() > 0.5f) vfx().play(SandSpoutVfx.column(position(), height(), tickCount));
        if (tickCount % 20 == 1) {
            EarthSoundCues.play(level, position().add(0, height() / 2.0, 0), "sand_spout", "loop", 0.6f, 1.0f + 0.03f * height());
        }
    }

    /** Whatever stands in the column is thrown up, spun round and (once) disoriented. */
    private void grip(ServerLevel level) {
        ServerPlayer owner = owner();
        AABB column = new AABB(getX() - GRIP_RADIUS, getY() - 0.2, getZ() - GRIP_RADIUS,
                getX() + GRIP_RADIUS, getY() + height() + 0.6, getZ() + GRIP_RADIUS);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, column,
                e -> e.isAlive() && !e.isSpectator() && (owner == null || !e.getUUID().equals(owner.getUUID())))) {
            catchCreature(level, e);
        }
    }

    /**
     * One tick of the column's hold on {@code e}: pulled to the axis, thrown upward, spun round;
     * the first time, disoriented (nausea and a brief stagger) unless a Si Wong sandbender's
     * goggles keep the sand out of a player's eyes.
     */
    public void catchCreature(ServerLevel level, LivingEntity e) {
        Vec3 v = e.getDeltaMovement();
        double pullX = (getX() - e.getX()) * 0.15;
        double pullZ = (getZ() - e.getZ()) * 0.15;
        // carried up the column, then held spinning just above its top (not shot out of it)
        double top = getY() + height();
        double vy = e.getY() < top - 0.3 ? Math.max(v.y, LIFT_SPEED) : Math.min(Math.max(v.y, -0.02), 0.06);
        e.setDeltaMovement(v.x * 0.4 + pullX, vy, v.z * 0.4 + pullZ);
        e.hurtMarked = true;
        e.fallDistance = 0f;
        e.setYRot(e.getYRot() + SPIN);
        e.setYHeadRot(e.getYHeadRot() + SPIN);
        e.setYBodyRot(e.getYRot());
        if (disoriented.add(e.getUUID())) {
            SandSpoutVfx.caught(level, e.position().add(0, e.getBbHeight() / 2.0, 0), sand());
            if (!(e instanceof Player p && EarthArmorEffects.immuneToDustBlind(p))) {
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
        }
    }

    /** The ride is over: the rider's spiral settles back to neutral. */
    private void endRidePose() {
        if (riderAnimating && getFirstPassenger() instanceof ServerPlayer rider) {
            AnimationSync.broadcastPhase(rider, "avatarbending:sand_spout", AnimationPhase.RECOVER);
        }
        riderAnimating = false;
    }

    private void startSlump(ServerLevel level) {
        endRidePose();
        slumping = true;
        SandSpoutVfx.slump(level, position(), height(), sand());
        EarthSoundCues.hero(level, position(), "sand_hiss", 0.8f, 0.7f);
    }

    private void tickSlump(ServerLevel level) {
        float h = height() - SLUMP;
        // the rider stands on the sinking column the whole way down and is set down by collapse()
        if (getFirstPassenger() instanceof ServerPlayer rider) rider.fallDistance = 0f;
        if (h <= 0.4f) {
            collapse();
            return;
        }
        setHeight(h);
        SandSpoutVfx.whirl(level, position(), h, sand(), tickCount, false);
        if ((tickCount & 1) == 0 && h > 0.5f) vfx().play(SandSpoutVfx.column(position(), h, tickCount));
    }

    /** The spout falls apart into grit (rider set down, entity removed). */
    public void collapse() {
        if (isRemoved()) return;
        slumping = true;
        endRidePose();
        ejectPassengers();
        if (level() instanceof ServerLevel level) {
            SandSpoutVfx.collapse(level, position(), Math.max(1f, height()), sand());
        }
        discard();
    }

    @Override
    protected void onExpire() {
        if (ridden() && !slumping && level() instanceof ServerLevel) {
            // life ran out under the rider: slump down instead of dropping them from the top
            this.life = Math.round(height() / SLUMP) + 2;
            slumping = true;
            return;
        }
        ejectPassengers();
        if (level() instanceof ServerLevel level) SandSpoutVfx.collapse(level, position(), Math.max(1f, height()), sand());
    }

    @Override
    public void tick() {
        // the base class discards after onExpire; a slump that just started must outlive it
        if (!level().isClientSide && life <= 0 && ridden() && !slumping) {
            onExpire();
        }
        super.tick();
    }

    /** The column is drawn far above the small base box: keep it from being culled with the base. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, height() + 1.0, 0).inflate(1.0);
    }

    /** A rider who leaves mid-air (sneaking off) or whose column vanishes falls softly, never hurt. */
    @Override
    public void remove(RemovalReason reason) {
        if (ridden() && !level().isClientSide && height() > 1.5f) {
            for (Entity e : getPassengers()) protectFall(e, Math.round(height() / SLUMP) + 40);
        }
        super.remove(reason);
    }

    private static void protectFall(Entity e, int ticks) {
        e.fallDistance = 0f;
        if (e instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, true, false, false));
        }
    }

    /** Set down at the foot of the column, not at the height the rider stood. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        passenger.fallDistance = 0f;
        return new Vec3(getX(), getY(), getZ());
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide && ridden() && !slumping && !isRemoved() && level() instanceof ServerLevel level) {
            if (height() > 1.5f) protectFall(passenger, Math.round(height() / SLUMP) + 40);
            startSlump(level); // the rider stepped off: the column sinks away under them
        }
    }

    /** The rider stands ON the column's top (a player's own riding offset is -0.35: it sits). */
    @Override
    public double getPassengersRidingOffset() {
        return height() + 0.35;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HEIGHT, 0.4f);
        this.entityData.define(DATA_RIDDEN, false);
        this.entityData.define(DATA_SAND, Blocks.SAND.defaultBlockState());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.life = 0; // a whirling column does not survive a reload
    }
}
