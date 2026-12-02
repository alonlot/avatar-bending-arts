package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.HogMonkeyRules;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The hog monkey (creatures spec 3.12): a small pig-snouted monkey. Neutral: it wanders, climbs
 * walls like a spider (wall-climber navigation) and leaps in bounds while it walks, and panics
 * when hurt, snorting and squealing (the vanilla pig cues). Drops nothing. Rules:
 * {@link HogMonkeyRules}.
 */
public class HogMonkeyEntity extends PathfinderMob {
    public static final byte EVENT_LEAP = 97;
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(HogMonkeyEntity.class, EntityDataSerializers.BOOLEAN);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState leapState = new AnimationState();
    public final AnimationState climbState = new AnimationState();

    private int leapCooldown = HogMonkeyRules.nextLeapCooldown(0.3);
    private int leapCount;

    public HogMonkeyEntity(EntityType<? extends HogMonkeyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CLIMBING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, HogMonkeyRules.PANIC_SPEED));
        this.goalSelector.addGoal(2, new LeapGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, HogMonkeyRules.WANDER_SPEED));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public static boolean checkSpawnRules(EntityType<HogMonkeyEntity> type,
                                          net.minecraft.world.level.LevelAccessor level, MobSpawnType reason,
                                          net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), type)
                && level.getRawBrightness(pos, 0) > 8;
    }

    // ------------------------------------------------------------------ state

    public boolean isClimbingWall() {
        return this.entityData.get(CLIMBING);
    }

    @Override
    public boolean onClimbable() {
        return isClimbingWall();
    }

    public int leapCount() {
        return leapCount;
    }

    /** True while the monkey has been hurt recently and runs for its life. */
    public boolean isPanicking() {
        return this.getLastHurtByMob() != null && this.tickCount - this.getLastHurtByMobTimestamp() < 100;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            boolean climbing = isClimbingWall();
            idleState.animateWhen(!climbing && !this.walkAnimation.isMoving() && !leapState.isStarted(), tickCount);
            climbState.animateWhen(climbing, tickCount);
        } else {
            this.entityData.set(CLIMBING, this.horizontalCollision && !this.onGround());
            if (leapCooldown > 0) leapCooldown--;
        }
    }

    /** One bounding leap in the direction it faces. */
    public void leap() {
        double[] dir = HogMonkeyRules.leapDirection(this.getYRot());
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x + dir[0], HogMonkeyRules.LEAP_LIFT, v.z + dir[1]);
        this.hasImpulse = true;
        this.leapCount++;
        this.leapCooldown = HogMonkeyRules.nextLeapCooldown(this.random.nextDouble());
        this.level().broadcastEntityEvent(this, EVENT_LEAP);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_LEAP) {
            leapState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) this.leapCooldown = 0;   // bolts at once
        return hurt;
    }

    // ------------------------------------------------------------------ sounds (vanilla pig cues: a snort and a squeal)

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PIG_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PIG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PIG_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8f;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.25f;
    }

    // ------------------------------------------------------------------ goals

    /** While it walks (or flees) it now and then bounds forward in a leap. */
    private final class LeapGoal extends Goal {
        LeapGoal() {
            setFlags(EnumSet.noneOf(Goal.Flag.class));
        }

        @Override
        public boolean canUse() {
            boolean moving = !getNavigation().isDone();
            return HogMonkeyRules.shouldLeap(onGround(), moving, isClimbingWall(), leapCooldown);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            leap();
        }
    }
}
