package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.GlideModel;
import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.ShoulderRidingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The winged lemur (creatures spec 3.2; air spec section 7): a small white lemur with a black face,
 * big green eyes, huge ears, black stripes and a ringed tail, and fur membranes from its wrists to
 * its flanks.
 *
 * <ul>
 *   <li><b>Wild.</b> It climbs (walls and trunks, like a spider), leaps, and glides down from any
 *       height with its membranes spread ({@link GlideModel}); it can flap a couple of times per
 *       flight but cannot keep climbing in the air. It takes no fall damage.</li>
 *   <li><b>Taming.</b> Fruit ({@link #FOOD}), one chance in {@value #TAME_CHANCE} per fruit.</li>
 *   <li><b>Tamed.</b> Follows its owner, sits on command (use with an empty hand), rides the
 *       owner's shoulder like a parrot (vanilla shoulder mechanism; our own player layer draws it)
 *       and fetches fruit: dropped fruit and ripe sweet berries within {@value LemurGoals.Fetch#RANGE}
 *       blocks are brought to the owner's feet ({@link LemurGoals.Fetch}).</li>
 *   <li>Drops nothing when killed (ruling C-6); a fruit it was carrying falls where it dies.</li>
 * </ul>
 */
public class WingedLemurEntity extends ShoulderRidingEntity {
    public static final int TAME_CHANCE = 3;
    public static final float MAX_HEALTH = 12f;
    /** A lemur that fetched recently keeps looking for fruit before it settles on the shoulder. */
    public static final int SHOULDER_AFTER_FETCH = 200;

    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM,
            ResourceLocation.tryBuild("avatarbending", "winged_lemur_food"));

    public static final byte EVENT_EAT = 70;
    public static final byte EVENT_FLAP = 71;

    private static final EntityDataAccessor<Boolean> GLIDING =
            SynchedEntityData.defineId(WingedLemurEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(WingedLemurEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> CARRIED =
            SynchedEntityData.defineId(WingedLemurEntity.class, EntityDataSerializers.ITEM_STACK);

    // client animation states (read by the model)
    public final AnimationState idleState = new AnimationState();
    public final AnimationState glideState = new AnimationState();
    public final AnimationState flapState = new AnimationState();
    public final AnimationState sitState = new AnimationState();
    public final AnimationState eatState = new AnimationState();
    private int flapAnimTicks;

    private int flapsLeft = GlideModel.MAX_FLAPS;
    private int flapCooldown;
    private int fetchIdle;
    /** The owner as last seen (players a GameTest builds are not in the level's player list). */
    @Nullable private Player ownerRef;

    public WingedLemurEntity(EntityType<? extends WingedLemurEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GLIDING, false);
        this.entityData.define(CLIMBING, false);
        this.entityData.define(CARRIED, ItemStack.EMPTY);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new LemurGoals.Fetch(this));
        this.goalSelector.addGoal(4, new LemurGoals.Shoulder(this));
        this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6f, 2f, false));
        this.goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(6, new TemptGoal(this, 1.1, Ingredient.of(FOOD), false));
        this.goalSelector.addGoal(7, new LemurGoals.Leap(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8f));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    /** A fresh fetch goal for {@code lemur} (the recorder's stage re-adds it after clearing the goals). */
    public static net.minecraft.world.entity.ai.goal.Goal fetchGoal(WingedLemurEntity lemur) {
        return new LemurGoals.Fetch(lemur);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    // ------------------------------------------------------------------ state

    public boolean isGliding() { return this.entityData.get(GLIDING); }

    public boolean isClimbing() { return this.entityData.get(CLIMBING); }

    public ItemStack carried() { return this.entityData.get(CARRIED); }

    public boolean hasCarried() { return !carried().isEmpty(); }

    public void setCarried(ItemStack stack) { this.entityData.set(CARRIED, stack.copy()); }

    public int flapsLeft() { return flapsLeft; }

    int fetchIdle() { return fetchIdle; }

    void resetFetchIdle() { fetchIdle = 0; }

    @Override
    public boolean onClimbable() {
        return isClimbing() && !isOrderedToSit();
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            tickAnimationStates();
        } else {
            this.entityData.set(CLIMBING, horizontalCollision && !isOrderedToSit());
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        fetchIdle++;
        if (flapCooldown > 0) flapCooldown--;
        boolean grounded = onGround() || isInWater() || onClimbable() || isPassenger();
        if (grounded) flapsLeft = GlideModel.MAX_FLAPS;
        Vec3 v = getDeltaMovement();
        boolean airborne = !grounded;
        if (GlideModel.opens(airborne, v.y) || (isGliding() && airborne && v.y < 0)) {
            double[] n = GlideModel.step(v.x, v.y, v.z, getYRot());
            setDeltaMovement(n[0], n[1], n[2]);
            resetFallDistance();
            if (!isGliding()) this.entityData.set(GLIDING, true);
        } else if (grounded && isGliding()) {
            this.entityData.set(GLIDING, false);
        }
    }

    private void tickAnimationStates() {
        boolean sitting = isInSittingPose();
        boolean gliding = isGliding();
        idleState.animateWhen(!gliding && !sitting, tickCount);
        sitState.animateWhen(sitting && !gliding, tickCount);
        glideState.animateWhen(gliding, tickCount);
        if (flapAnimTicks > 0 && --flapAnimTicks == 0) flapState.stop();
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_EAT -> eatState.start(tickCount);
            case EVENT_FLAP -> {
                flapState.start(tickCount);
                flapAnimTicks = 12;
            }
            default -> super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ moves

    /** One flap: a short lift (spec 3.2: brief flaps, no sustained climbing). Server side. */
    public boolean flap() {
        if (flapsLeft <= 0 || flapCooldown > 0 || isInWater() || onGround()) return false;
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x, GlideModel.flap(v.y), v.z);
        hasImpulse = true;
        flapsLeft--;
        flapCooldown = GlideModel.FLAP_COOLDOWN;
        level().broadcastEntityEvent(this, EVENT_FLAP);
        playSound(CreatureSounds.get("creature.winged_lemur.flap"), 0.8f, 0.9f + random.nextFloat() * 0.2f);
        return true;
    }

    /** A leap off the ground (or off a ledge) in {@code direction}: it then glides. Server side. */
    public void leap(Vec3 direction, double speed) {
        Vec3 d = new Vec3(direction.x, 0, direction.z);
        if (d.lengthSqr() < 1e-6) return;
        d = d.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        setDeltaMovement(d.x * speed, 0.42, d.z * speed);
        hasImpulse = true;
        getNavigation().stop();
        level().broadcastEntityEvent(this, EVENT_FLAP);
        playSound(CreatureSounds.get("creature.winged_lemur.flap"), 0.8f, 1.0f);
    }

    // ------------------------------------------------------------------ taming and orders

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTame()) {
            if (isFood(stack)) {
                if (!level().isClientSide) feed(player, stack);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            return super.mobInteract(player, hand);
        }
        if (isOwnedBy(player)) {
            if (isFood(stack) && getHealth() < getMaxHealth()) {
                if (!level().isClientSide) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    heal(4f);
                    eat();
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (stack.isEmpty()) {
                if (!level().isClientSide) toggleSit();
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }
        return super.mobInteract(player, hand);
    }

    /** One fruit for a wild lemur: eaten, and one chance in {@value #TAME_CHANCE} to tame. Server side. */
    public boolean feed(Player player, ItemStack stack) {
        if (isTame()) return false;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        eat();
        if (random.nextInt(TAME_CHANCE) == 0 && !ForgeEventFactory.onAnimalTame(this, player)) {
            tame(player);
            getNavigation().stop();
            setOrderedToSit(false);
            setInSittingPose(false);
            setTarget(null);
            level().broadcastEntityEvent(this, (byte) 7); // vanilla taming hearts
            playSound(CreatureSounds.get("creature.winged_lemur.happy"), 1.0f, 1.0f);
            return true;
        }
        level().broadcastEntityEvent(this, (byte) 6); // vanilla taming smoke
        return false;
    }

    private void eat() {
        gameEvent(GameEvent.EAT, this);
        level().broadcastEntityEvent(this, EVENT_EAT);
        playSound(SoundEvents.GENERIC_EAT, 0.6f, 1.5f);
    }

    /** The owner's order: sit, or get up again. Server side. */
    public void toggleSit() {
        boolean sit = !isOrderedToSit();
        setOrderedToSit(sit);
        setInSittingPose(sit);
        jumping = false;
        getNavigation().stop();
        setTarget(null);
    }

    @Override
    public void tame(Player player) {
        super.tame(player);
        this.ownerRef = player;
    }

    @Nullable
    @Override
    public LivingEntity getOwner() {
        UUID owner = getOwnerUUID();
        if (owner == null) return null;
        Player online = level().getPlayerByUUID(owner);
        if (online != null) return online;
        if (ownerRef != null && ownerRef.isAlive() && ownerRef.level() == level() && owner.equals(ownerRef.getUUID())) {
            return ownerRef;
        }
        return null;
    }

    /** By UUID, so an owner who is not in the level's player list (a GameTest player) still counts. */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        UUID owner = getOwnerUUID();
        return owner != null && entity != null && owner.equals(entity.getUUID());
    }

    @Override
    public boolean canSitOnShoulder() {
        return super.canSitOnShoulder() && fetchIdle > SHOULDER_AFTER_FETCH && !hasCarried() && !isGliding();
    }

    // ------------------------------------------------------------------ fetching (LemurGoals.Fetch)

    /** Takes a fruit item off the ground. */
    void takeItem(ItemEntity item) {
        setCarried(item.getItem());
        item.discard();
        playSound(SoundEvents.ITEM_PICKUP, 0.4f, 1.6f);
        resetFetchIdle();
    }

    /** Picks a ripe sweet berry bush like a player would: berries for the owner, the bush back to age 1. */
    void harvest(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof SweetBerryBushBlock)) return;
        int age = state.getValue(SweetBerryBushBlock.AGE);
        if (age < 2) return;
        int count = 1 + random.nextInt(2) + (age == 3 ? 1 : 0);
        setCarried(new ItemStack(net.minecraft.world.item.Items.SWEET_BERRIES, count));
        BlockState picked = state.setValue(SweetBerryBushBlock.AGE, 1);
        level().setBlock(pos, picked, 2);
        level().playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, net.minecraft.sounds.SoundSource.BLOCKS,
                1.0f, 0.8f + random.nextFloat() * 0.4f);
        level().gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(this, picked));
        resetFetchIdle();
    }

    /** Drops the carried fruit at {@code owner}'s feet. */
    void deliver(LivingEntity owner) {
        ItemStack stack = carried();
        if (stack.isEmpty()) return;
        ItemEntity drop = new ItemEntity(level(), owner.getX(), owner.getY() + 0.2, owner.getZ(), stack.copy());
        drop.setDeltaMovement(Vec3.ZERO);
        drop.setDefaultPickUpDelay();
        level().addFreshEntity(drop);
        setCarried(ItemStack.EMPTY);
        playSound(CreatureSounds.get("creature.winged_lemur.happy"), 1.0f, 1.0f);
        resetFetchIdle();
    }

    // ------------------------------------------------------------------ life, death, data

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.SWEET_BERRY_BUSH)) return false; // a nimble berry picker
        if (!level().isClientSide && !isInvulnerableTo(source)) {
            setOrderedToSit(false);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motion) {
        if (!(state.getBlock() instanceof SweetBerryBushBlock)) super.makeStuckInBlock(state, motion);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && hasCarried()) {
            spawnAtLocation(carried().copy()); // the fetched fruit, not loot: the loot table is empty (C-6)
            setCarried(ItemStack.EMPTY);
        }
        super.die(source);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        WingedLemurEntity baby = CreatureEntities.WINGED_LEMUR.get().create(level);
        if (baby != null && getOwnerUUID() != null) {
            baby.setOwnerUUID(getOwnerUUID());
            baby.setTame(true);
        }
        return baby;
    }

    /** Spawn rule: on grass, leaves or logs (tree tops too), in the light (spec section 2). */
    public static boolean checkSpawnRules(EntityType<WingedLemurEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWNER) {
            return true;
        }
        BlockState below = level.getBlockState(pos.below());
        boolean ground = below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS);
        return ground && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasCarried()) tag.put("Carried", carried().save(new CompoundTag()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCarried(tag.contains("Carried") ? ItemStack.of(tag.getCompound("Carried")) : ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return isInSittingPose() && random.nextInt(3) != 0 ? null : CreatureSounds.get("creature.winged_lemur.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.get("creature.winged_lemur.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.get("creature.winged_lemur.death");
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? 1.3f + random.nextFloat() * 0.1f : 0.95f + random.nextFloat() * 0.1f;
    }
}
