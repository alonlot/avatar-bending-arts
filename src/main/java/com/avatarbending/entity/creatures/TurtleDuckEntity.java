package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureEntities;
import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * The turtle duck (creatures spec 3.9): a passive pond bird of every nation. Swims and dabbles,
 * follows bread, breeds with bread or seeds, and its ducklings climb onto their mother's shell when
 * she swims (up to {@value #MAX_DUCKLINGS}). Drops feathers only (ruling C-7).
 */
public class TurtleDuckEntity extends Animal {
    public static final int MAX_DUCKLINGS = 3;
    public static final byte EVENT_DABBLE = 80;
    private static final Ingredient FOOD = Ingredient.of(Items.BREAD, Items.WHEAT_SEEDS);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState swimState = new AnimationState();
    public final AnimationState dabbleState = new AnimationState();

    public TurtleDuckEntity(EntityType<? extends TurtleDuckEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, FOOD, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return FOOD.test(stack);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // buoyant: a turtle duck rides on the surface with its shell out of the water
        if (isInWater() && getFluidHeight(net.minecraft.tags.FluidTags.WATER) > 0.2) {
            var v = getDeltaMovement();
            setDeltaMovement(v.x, Math.max(v.y, 0.05), v.z);
        }
        if (level().isClientSide) return;
        if (isBaby()) {
            if (!isPassenger() && isInWater()) {
                for (TurtleDuckEntity mother : level().getEntitiesOfClass(TurtleDuckEntity.class,
                        getBoundingBox().inflate(3), d -> !d.isBaby() && d.isInWater() && d.canCarryDuckling())) {
                    startRiding(mother);
                    break;
                }
            } else if (getVehicle() instanceof TurtleDuckEntity mother && !mother.isInWater()) {
                stopRiding();
            }
        }
        if (random.nextInt(400) == 0 && !isPassenger()) level().broadcastEntityEvent(this, EVENT_DABBLE);
    }

    public boolean canCarryDuckling() {
        return getPassengers().size() < MAX_DUCKLINGS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof TurtleDuckEntity d && d.isBaby() && canCarryDuckling();
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        int i = getPassengers().indexOf(passenger);
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double back = -0.05 - 0.12 * i, side = (i - 1) * 0.12;
        double x = getX() + Mth.cos(yaw) * side - Mth.sin(yaw) * back;
        double z = getZ() + Mth.sin(yaw) * side + Mth.cos(yaw) * back;
        move.accept(passenger, x, getY() + 0.42, z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            swimState.animateWhen(isInWater() && !isPassenger(), tickCount);
            idleState.animateWhen(!isInWater(), tickCount);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_DABBLE) dabbleState.start(tickCount);
        else super.handleEntityEvent(id);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return CreatureEntities.TURTLE_DUCK.get().create(level);
    }

    public static boolean checkSpawnRules(EntityType<TurtleDuckEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        var below = level.getBlockState(pos.below());
        return (below.is(Blocks.GRASS_BLOCK) || below.is(BlockTags.SAND) || below.is(Blocks.MUD))
                && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return CreatureSounds.get(isBaby() ? "creature.turtle_duck.peep" : "creature.turtle_duck.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.get("creature.turtle_duck.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.get("creature.turtle_duck.death");
    }
}
