package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.CatOwlRules;
import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The cat owl (creatures spec 3.11): an ambient, nocturnal flier of the northern forests. By day it
 * perches on leaves or a log and sleeps (eyes closed); at night it wakes, flies from tree to tree
 * (vanilla's flying move control and path navigation, like the parrot), hoots, and hunts rabbits,
 * chickens and silverfish, which it pounces on. Passive to players: a blow wakes it and it flies
 * off. Drops 0-2 feathers. Rules: {@link CatOwlRules}.
 */
public class CatOwlEntity extends Animal implements FlyingAnimal {
    public static final byte EVENT_POUNCE = 95;
    private static final EntityDataAccessor<Boolean> SLEEPING =
            SynchedEntityData.defineId(CatOwlEntity.class, EntityDataSerializers.BOOLEAN);

    public final AnimationState perchState = new AnimationState();
    public final AnimationState sleepState = new AnimationState();
    public final AnimationState flyState = new AnimationState();
    public final AnimationState glideState = new AnimationState();
    public final AnimationState pounceState = new AnimationState();

    private int alarmTicks;
    private int groundTicks;
    private int huntCooldown;
    private int restTicks;
    private boolean wasGrounded = true;
    @Nullable private LivingEntity prey;
    /** A perch someone sent it to (the recorder's stage), flown to at the next flight. */
    @Nullable private BlockPos sentTo;

    public CatOwlEntity(EntityType<? extends CatOwlEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, false);
        this.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.COCOA, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, CatOwlRules.POUNCE_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SLEEPING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HuntGoal());
        this.goalSelector.addGoal(2, new PerchGoal());
        this.goalSelector.addGoal(3, new FlightGoal());
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8f) {
            @Override public boolean canUse() { return !isOwlSleeping() && super.canUse(); }
        });
    }

    // ------------------------------------------------------------------ state

    public boolean isOwlSleeping() {
        return this.entityData.get(SLEEPING);
    }

    public void setOwlSleeping(boolean sleeping) {
        this.entityData.set(SLEEPING, sleeping);
    }

    public boolean isNight() {
        return CatOwlRules.isNight(level().getDayTime());
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Nullable
    public LivingEntity prey() {
        return prey;
    }

    /** Sends the owl to land on the block above {@code perch} at its next flight. */
    public void sendTo(BlockPos perch) {
        this.sentTo = perch.immutable();
        this.restTicks = 0;
    }

    /** Holds the owl where it is for {@code ticks} before its next flight. */
    public void rest(int ticks) {
        this.restTicks = ticks;
    }

    /** Keeps the owl awake (as if startled) for {@code ticks}, by day too. */
    public void stayAwake(int ticks) {
        this.alarmTicks = ticks;
        setOwlSleeping(false);
    }

    /** Leaves or a log under its feet. */
    public boolean onPerch() {
        BlockState below = level().getBlockState(BlockPos.containing(getX(), getY() - 0.2, getZ()));
        return isPerch(below);
    }

    static boolean isPerch(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS);
    }

    public static boolean isPrey(LivingEntity e) {
        return e instanceof Rabbit || e instanceof Chicken || e instanceof Silverfish;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 v = getDeltaMovement();
        if (!onGround() && v.y < 0.0) setDeltaMovement(v.multiply(1.0, 0.6, 1.0)); // a soft owl's glide
        if (level().isClientSide) return;
        if (alarmTicks > 0) alarmTicks--;
        if (huntCooldown > 0) huntCooldown--;
        if (restTicks > 0) restTicks--;
        boolean grounded = onGround();
        groundTicks = grounded && !onPerch() ? groundTicks + 1 : 0;
        if (wasGrounded && !grounded && v.y > 0.02) {
            playSound(CreatureSounds.get("creature.cat_owl.flap"), 0.6f, 0.9f + random.nextFloat() * 0.2f);
        }
        wasGrounded = grounded;
        if (tickCount % 10 == 0 || (isOwlSleeping() && isNight())) {
            boolean sleep = CatOwlRules.shouldSleep(isNight(), grounded, onPerch(), alarmTicks, groundTicks);
            if (sleep != isOwlSleeping()) {
                setOwlSleeping(sleep);
                if (!sleep) restTicks = 10 + random.nextInt(30); // awake: off soon
            }
        }
        if (isOwlSleeping()) {
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            boolean sleeping = isOwlSleeping();
            boolean flying = !onGround() && !sleeping;
            sleepState.animateWhen(sleeping, tickCount);
            perchState.animateWhen(!sleeping && !flying, tickCount);
            boolean gliding = flying && getDeltaMovement().y < -0.03;
            flyState.animateWhen(flying && !gliding, tickCount);
            glideState.animateWhen(gliding, tickCount);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_POUNCE) pounceState.start(tickCount);
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            setOwlSleeping(false);
            alarmTicks = CatOwlRules.ALARM_TICKS;
            restTicks = 0;
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sleeping", isOwlSleeping());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setOwlSleeping(tag.getBoolean("Sleeping"));
    }

    // ------------------------------------------------------------------ goals

    /** At night, prey within 16 blocks: fly at it and pounce. */
    private final class HuntGoal extends Goal {
        private int pathTicks;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!CatOwlRules.mayHunt(isNight(), isOwlSleeping(), huntCooldown) || tickCount % 5 != 0) return false;
            LivingEntity best = null;
            double bestD = Double.MAX_VALUE;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(CatOwlRules.HUNT_RANGE), e -> e.isAlive() && isPrey(e))) {
                double d = distanceToSqr(e);
                if (d < bestD) {
                    bestD = d;
                    best = e;
                }
            }
            prey = best;
            return best != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && isNight() && !isOwlSleeping()
                    && distanceToSqr(prey) < (CatOwlRules.HUNT_RANGE + 8) * (CatOwlRules.HUNT_RANGE + 8);
        }

        @Override
        public void start() {
            pathTicks = 0;
            playSound(CreatureSounds.get("creature.cat_owl.screech"), 0.8f, 1.0f);
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) return;
            getLookControl().setLookAt(prey, 30f, 30f);
            double d = distanceTo(prey);
            if (d < 3.0) {
                // the final swoop straight at it, past the path
                getNavigation().stop();
                getMoveControl().setWantedPosition(prey.getX(), prey.getY() + prey.getBbHeight() * 0.5, prey.getZ(), 1.4);
            } else if (pathTicks++ % 5 == 0) {
                getNavigation().moveTo(prey.getX(), prey.getY() + 1.0, prey.getZ(), 1.3);
            }
            if (getBoundingBox().inflate(0.4).intersects(prey.getBoundingBox())) {
                level().broadcastEntityEvent(CatOwlEntity.this, EVENT_POUNCE);
                doHurtTarget(prey);
                huntCooldown = CatOwlRules.HUNT_COOLDOWN;
                if (!prey.isAlive()) prey = null;
            }
        }
    }

    /** By day, awake and not perched: fly to the nearest leaf or log top and land there. */
    private final class PerchGoal extends Goal {
        @Nullable private BlockPos target;

        PerchGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isNight() || isOwlSleeping() || alarmTicks > 0 || (onGround() && onPerch())) return false;
            if (tickCount % 20 != 0) return false;
            target = findPerch(12, null);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && !isNight() && !(onGround() && onPerch()) && !getNavigation().isDone();
        }

        @Override
        public void start() {
            if (target != null) getNavigation().moveTo(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5, 1.0);
        }
    }

    /**
     * At night (or startled by day): flights from perch to perch, tree to tree, with rests between
     * them; a hoot now and then. Where there is no perch it flies to a random spot in the air.
     */
    private final class FlightGoal extends Goal {
        @Nullable private BlockPos perch;
        private Vec3 dest;

        FlightGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isOwlSleeping() || restTicks > 0) return false;
            if (!isNight() && alarmTicks <= 0) return false;
            perch = sentTo != null ? sentTo : findPerch(14, BlockPos.containing(getX(), getY() - 0.2, getZ()));
            sentTo = null;
            if (perch != null) {
                dest = new Vec3(perch.getX() + 0.5, perch.getY() + 1.0, perch.getZ() + 0.5);
            } else {
                dest = randomAir();
            }
            return dest != null;
        }

        private int flightTicks;

        @Override
        public boolean canContinueToUse() {
            if (isOwlSleeping() || flightTicks > 300) return false;
            if (perch == null) return !getNavigation().isDone();
            // a perch: until it has landed on it
            return !(onGround() && position().distanceToSqr(dest) < 0.8);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            flightTicks++;
            if (perch == null) return;
            double d2 = position().distanceToSqr(dest);
            if (d2 < 4.0 || getNavigation().isDone()) {
                // the last two blocks: straight onto the perch top, past the path's tolerance; right
                // over it, it folds its wings and drops onto it
                getNavigation().stop();
                double dx = dest.x - getX(), dz = dest.z - getZ();
                if (dx * dx + dz * dz < 0.09 && getY() >= dest.y - 0.05) {
                    setNoGravity(false);
                    setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
                } else {
                    getMoveControl().setWantedPosition(dest.x, dest.y + 0.3, dest.z, 0.7);
                }
            }
        }

        @Override
        public void start() {
            flightTicks = 0;
            getNavigation().moveTo(dest.x, dest.y, dest.z, 1.0);
            if (random.nextInt(3) == 0) playSound(CreatureSounds.get("creature.cat_owl.hoot"), 1.0f, 1.0f);
        }

        @Override
        public void stop() {
            restTicks = 40 + random.nextInt(120);
        }

        @Nullable
        private Vec3 randomAir() {
            for (int i = 0; i < 10; i++) {
                double x = getX() + random.nextInt(17) - 8, z = getZ() + random.nextInt(17) - 8;
                BlockPos top = level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                        BlockPos.containing(x, getY(), z));
                double y = Math.min(top.getY() + 2 + random.nextInt(5), getY() + 6);
                if (level().getBlockState(BlockPos.containing(x, y, z)).isAir()) return new Vec3(x, y, z);
            }
            return null;
        }
    }

    /** The nearest leaf or log block with air above it within {@code r} blocks (other than {@code not}). */
    @Nullable
    BlockPos findPerch(int r, @Nullable BlockPos not) {
        BlockPos here = blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -6; dy <= 6; dy++) {
                    p.set(here.getX() + dx, here.getY() + dy, here.getZ() + dz);
                    if (not != null && (Math.abs(p.getX() - not.getX()) + Math.abs(p.getZ() - not.getZ()) < 3)) continue;
                    if (!isPerch(level().getBlockState(p))) continue;
                    if (!level().getBlockState(p.above()).isAir() || !level().getBlockState(p.above(2)).isAir()) continue;
                    // at night prefer a different tree some way off; by day simply the nearest
                    double d = p.distSqr(here) + (not != null ? random.nextDouble() * 40 : 0);
                    if (d < bestD) {
                        bestD = d;
                        best = p.immutable();
                    }
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ animal plumbing

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    public static boolean checkSpawnRules(EntityType<CatOwlEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return isPerch(below) || below.is(BlockTags.DIRT);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (isOwlSleeping()) return null;
        return CreatureSounds.get(isNight() ? "creature.cat_owl.hoot" : "creature.cat_owl.screech");
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.get("creature.cat_owl.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.get("creature.cat_owl.death");
    }

    @Override
    protected float getSoundVolume() {
        return 0.7f;
    }
}
