package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.FlightModel;
import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The eel hound (creatures spec 3.6): the Water Tribes' sea mount. A long eel with four flippers
 * and a seal's head. Tamed with raw fish; saddled, its owner rides it: in water it is very fast
 * (steered by look, jump leaps from the surface, the descend key dives) and keeps its rider's air
 * topped up; on land it only wriggles slowly.
 */
public class EelHoundEntity extends TamableAnimal {
    public static final int TAME_CHANCE = 3;
    public static final int LEAP_COOLDOWN = 30;
    public static final byte EVENT_LEAP = 75;
    public static final byte EVENT_CALL = 76;

    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(EelHoundEntity.class, EntityDataSerializers.BOOLEAN);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState swimState = new AnimationState();
    public final AnimationState leapState = new AnimationState();
    public final AnimationState callState = new AnimationState();
    public final AnimationState attackState = new AnimationState();

    private int leapCooldown;
    private boolean testDriven;
    private FlightModel.Input testInput = FlightModel.Input.NONE;

    public EelHoundEntity(EntityType<? extends EelHoundEntity> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(BlockPathTypes.WATER, 0.0f);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.1f, 0.5f, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.setMaxUpStep(1.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SADDLED, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.2, Ingredient.of(ItemTags.FISHES), false));
        this.goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20));
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8, 80));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public boolean isSaddled() { return entityData.get(SADDLED); }

    public void setSaddled(boolean saddled) { entityData.set(SADDLED, saddled); }

    @Override
    public boolean canBreatheUnderwater() { return true; }

    @Override
    public boolean isPushedByFluid() { return false; }

    @Override
    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) { return true; }

    @Override
    public boolean isFood(ItemStack stack) { return stack.is(ItemTags.FISHES); }

    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        UUID owner = getOwnerUUID();
        return owner != null && entity != null && owner.equals(entity.getUUID());
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTame() && !isBaby() && isFood(stack)) {
            if (!level().isClientSide) feedFish(player, stack);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTame() && isOwnedBy(player) && !isBaby() && stack.is(Items.SADDLE) && !isSaddled()) {
            if (!level().isClientSide) {
                setSaddled(true);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                playSound(SoundEvents.HORSE_SADDLE, 1f, 1.1f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTame() && isOwnedBy(player) && isSaddled() && !isBaby() && !isVehicle() && !player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                player.setYRot(getYRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** One fish: a {@value #TAME_CHANCE}-in-one chance to tame. @return tamed now */
    public boolean feedFish(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
        playSound(SoundEvents.GENERIC_EAT, 1f, 1.2f);
        if (random.nextInt(TAME_CHANCE) == 0) {
            tame(player);
            setTarget(null);
            navigation.stop();
            level().broadcastEntityEvent(this, (byte) 7);
            return true;
        }
        level().broadcastEntityEvent(this, (byte) 6);
        return false;
    }

    // ------------------------------------------------------------------ riding and swimming

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return isSaddled() && first instanceof Player p && isOwnedBy(p) ? p : null;
    }

    @Override
    public boolean isControlledByLocalInstance() {
        return testDriven || super.isControlledByLocalInstance();
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.9;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        float diff = Mth.wrapDegrees(player.getYRot() - getYRot());
        setYRot(getYRot() + Mth.clamp(diff, -8f, 8f));
        yRotO = getYRot();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        return new Vec3(0, 0, player.zza > 0 ? player.zza : player.zza * 0.3);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    /** True when the hound is in water up to at least half its height. */
    public boolean swimming() {
        return isInWater();
    }

    private boolean atSurface() {
        return isInWater() && getFluidHeight(FluidTags.WATER) < getBbHeight() * 0.85;
    }

    @Override
    public void travel(Vec3 input) {
        LivingEntity controller = getControllingPassenger();
        if (controller instanceof Player rider && isAlive() && isControlledByLocalInstance() && isInWater()) {
            FlightModel.Input in = testDriven ? testInput : new FlightModel.Input(rider.zza, rider.xxa,
                    RiderInput.ascend(rider), RiderInput.descend(rider));
            Vec3 v = getDeltaMovement();
            double[] n = FlightModel.step(v.x, v.y, v.z, in, getYRot(), rider.getXRot(), FlightModel.Params.EEL_HOUND_SWIM);
            if (atSurface() && n[1] > 0 && !in.ascend()) n[1] = Math.min(n[1], 0.02); // ride along the surface
            if (atSurface() && in.ascend() && leapCooldown == 0) {
                n[1] = 0.7;
                n[0] *= 1.3;
                n[2] *= 1.3;
                leapCooldown = LEAP_COOLDOWN;
                level().broadcastEntityEvent(this, EVENT_LEAP);
                playSound(CreatureSounds.get("creature.eel_hound.leap"), 1.5f, 1f);
            }
            if (!in.descend() && !in.ascend()) {
                // a ridden hound floats: back up to the surface (rider dry) after a leap or a bump into the wall
                n[1] = SwimLift.eelVerticalSpeed(n[1], getFluidHeight(FluidTags.WATER), false);
            }
            setDeltaMovement(n[0], n[1], n[2]);
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(false);
            return;
        }
        if (isEffectiveAi() && isInWater() && controller == null) {
            // unridden swimming, as vanilla's aquatic mobs do
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            if (getTarget() == null) setDeltaMovement(getDeltaMovement().add(0, -0.003, 0));
            return;
        }
        super.travel(input);
    }

    @Override
    public float getSpeed() {
        return isInWater() ? 0.11f : super.getSpeed();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (leapCooldown > 0) leapCooldown--;
        if (level().isClientSide) return;
        for (Entity e : getPassengers()) {
            if (e instanceof Player p) p.setAirSupply(p.getMaxAirSupply()); // the hound surfaces for its rider
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            swimState.animateWhen(isInWater(), tickCount);
            idleState.animateWhen(!isInWater(), tickCount);
            if (isInWater() && getDeltaMovement().horizontalDistanceSqr() > 0.1 && atSurface()) {
                level().addParticle(ParticleTypes.SPLASH, getX(), getY() + getBbHeight() * 0.8, getZ(), 0, 0.1, 0);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_LEAP) leapState.start(tickCount);
        else if (id == EVENT_CALL) callState.start(tickCount);
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        attackState.start(tickCount);
        return super.doHurtTarget(target);
    }

    // ------------------------------------------------------------------ GameTest seam

    public void setTestDriven(boolean driven, FlightModel.Input input) {
        this.testDriven = driven;
        this.testInput = input == null ? FlightModel.Input.NONE : input;
    }

    // ------------------------------------------------------------------ life

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && isSaddled()) spawnAtLocation(Items.SADDLE);
        super.die(source);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return CreatureEntities.EEL_HOUND.get().create(level);
    }

    public static boolean checkSpawnRules(EntityType<EelHoundEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) return true;
        return level.getFluidState(pos).is(FluidTags.WATER) && pos.getY() > level.getSeaLevel() - 13;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddled", isSaddled());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSaddled(tag.getBoolean("Saddled"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (!level().isClientSide) level().broadcastEntityEvent(this, EVENT_CALL);
        return CreatureSounds.get("creature.eel_hound.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return CreatureSounds.get("creature.eel_hound.hurt"); }

    @Override
    protected SoundEvent getDeathSound() { return CreatureSounds.get("creature.eel_hound.death"); }
}
