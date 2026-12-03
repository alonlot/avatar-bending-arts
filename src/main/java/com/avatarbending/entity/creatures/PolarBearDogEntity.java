package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidType;

/**
 * The polar bear dog (creatures spec 3.5): the Water Tribes' snow mount. A huge white bear with a
 * dog's long muzzle and upright ears. Tamed with raw fish (not by riding), fast on snow and ice,
 * swims with its rider, and bites whatever hurts its rider.
 */
public class PolarBearDogEntity extends CreatureMount {
    public static final double SNOW_SPEED_BONUS = 1.4;
    public static final int TAME_CHANCE = 3;
    public static final int DEFEND_COOLDOWN = 30;

    private int defendCooldown;

    public PolarBearDogEntity(EntityType<? extends PolarBearDogEntity> type, Level level) {
        super(type, level, "polar_bear_dog");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(38 + random.nextInt(5));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.26 + random.nextDouble() * 0.04);
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.55 + random.nextDouble() * 0.1);
    }

    @Override
    protected void registerGoals() {
        // no RunAroundLikeCrazyGoal: a polar bear dog is won with fish, not broken in
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.4, true));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.2, Ingredient.of(ItemTags.FISHES), false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.FISHES);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTamed() && !isBaby() && stack.is(ItemTags.FISHES)) {
            if (!level().isClientSide) feedFish(player, stack);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!isTamed() && !isBaby() && stack.isEmpty()) {
            makeMad(); // not yours yet
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** One fish: a {@value #TAME_CHANCE}-in-one chance to tame. Server side. @return tamed now */
    public boolean feedFish(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
        playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1f, 0.8f);
        if (random.nextInt(TAME_CHANCE) == 0) {
            tameWithName(player);
            playSound(cue("happy_whine"), 1f, 1f);
            setTarget(null);
            level().broadcastEntityEvent(this, (byte) 7);
            return true;
        }
        level().broadcastEntityEvent(this, (byte) 6);
        return false;
    }

    /** True on snow, powder snow's neighbours, and every kind of ice. */
    public boolean onSnowOrIce() {
        BlockPos below = getBlockPosBelowThatAffectsMyMovement();
        BlockState s = level().getBlockState(below);
        BlockState at = level().getBlockState(blockPosition());
        return s.is(BlockTags.ICE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SNOW) || at.is(Blocks.SNOW)
                || s.is(Blocks.POWDER_SNOW);
    }

    /** The ridden speed multiplier of the ground underfoot. */
    public double terrainSpeedFactor() {
        return onSnowOrIce() ? SNOW_SPEED_BONUS : 1.0;
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) (super.getRiddenSpeed(player) * terrainSpeedFactor());
    }

    @Override
    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            sprayPaws();
            return;
        }
        if (defendCooldown > 0) defendCooldown--;
        // bite whatever hurts the rider
        if (getControllingPassenger() instanceof Player rider && defendCooldown == 0) {
            LivingEntity attacker = rider.getLastHurtByMob();
            if (attacker != null && attacker.isAlive() && attacker != this
                    && rider.tickCount - rider.getLastHurtByMobTimestamp() < 60 && attacker.distanceToSqr(this) < 9.0) {
                defendRider(attacker);
            }
        }
        if (isInWater() && getControllingPassenger() != null) {
            // a strong swimmer: keep its head (and the rider) above water
            var v = getDeltaMovement();
            setDeltaMovement(v.x, SwimLift.verticalSpeed(v.y, getFluidHeight(net.minecraft.tags.FluidTags.WATER)), v.z);
        }
    }

    /** Snow and ice spray at the paws while it runs over them (client side: particles are not simulated on the server). */
    private void sprayPaws() {
        double speed = Math.max(Math.hypot(getX() - xo, getZ() - zo), getDeltaMovement().horizontalDistance());
        int puffs = SnowSpray.puffsPerPaw(onGround() && onSnowOrIce(), speed);
        if (puffs == 0) return;
        double yaw = Math.toRadians(yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -fz, rz = fx;
        var block = new net.minecraft.core.particles.BlockParticleOption(
                net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        for (double[] paw : SnowSpray.PAWS) {
            double px = getX() + rx * paw[0] + fx * paw[1], pz = getZ() + rz * paw[0] + fz * paw[1];
            for (int i = 0; i < puffs; i++) {
                double vx = -fx * (0.12 + random.nextDouble() * 0.12) + rx * (random.nextDouble() - 0.5) * 0.2;
                double vz = -fz * (0.12 + random.nextDouble() * 0.12) + rz * (random.nextDouble() - 0.5) * 0.2;
                double vy = 0.12 + random.nextDouble() * 0.12;
                level().addParticle(block, px, getY() + 0.1, pz, vx, vy, vz);
                level().addParticle(net.minecraft.core.particles.ParticleTypes.ITEM_SNOWBALL, px, getY() + 0.15, pz,
                        vx * 0.6, vy * 0.8, vz * 0.6);
            }
        }
    }

    /** Bites {@code attacker} for the rider. @return true if the bite landed */
    public boolean defendRider(LivingEntity attacker) {
        defendCooldown = DEFEND_COOLDOWN;
        getLookControl().setLookAt(attacker);
        return doHurtTarget(attacker);
    }

    @Override
    protected CreatureMount createChild(ServerLevel level) {
        return CreatureEntities.POLAR_BEAR_DOG.get().create(level);
    }

    @Override
    protected double seatHeight() {
        return 1.45;
    }

    public static boolean checkSpawnRules(EntityType<PolarBearDogEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.GRASS_BLOCK) || below.is(BlockTags.ICE)
                || level.getBlockState(pos).is(Blocks.SNOW)) && level.getRawBrightness(pos, 0) > 8;
    }
}
