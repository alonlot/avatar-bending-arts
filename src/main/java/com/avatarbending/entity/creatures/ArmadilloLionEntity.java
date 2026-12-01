package com.avatarbending.entity.creatures;

import com.avatarbending.core.creatures.ArmadilloLionRules;
import com.avatarbending.core.creatures.ArmadilloLionRules.Phase;
import com.avatarbending.registry.CreatureSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * The armadillo lion (creatures spec 3.8): a dangerous predator of the deserts and stony heights.
 * By day it stalks players (a crouching one only within 6 blocks) and livestock within 16 blocks,
 * crouched low; within rolling range it <b>roars</b>, <b>curls into an armoured ball</b> (armor
 * +16, a synced flag the model shows as the plated ball) and <b>rolls</b> at its target, hitting
 * for 7 with a big knockback, then uncurls. Too close for a roll, or while the roll cools down, it
 * bites (6). An {@link Animal} in the CREATURE category, not a monster: it does not burn, it does
 * not breed. The sequence's rules are {@link ArmadilloLionRules}.
 */
public class ArmadilloLionEntity extends Animal {
    public static final byte EVENT_BITE = 90;
    private static final UUID CURLED_ARMOR_ID = UUID.fromString("5d0b6c1e-6a4f-4b8e-9f43-2b7a1c9e8d31");

    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(ArmadilloLionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CURLED =
            SynchedEntityData.defineId(ArmadilloLionEntity.class, EntityDataSerializers.BOOLEAN);

    // client animation states (read by the model)
    public final AnimationState idleState = new AnimationState();
    public final AnimationState roarState = new AnimationState();
    public final AnimationState biteState = new AnimationState();
    public final AnimationState curlState = new AnimationState();
    public final AnimationState uncurlState = new AnimationState();
    public final AnimationState rollState = new AnimationState();

    @Nullable private LivingEntity prey;
    private int phaseTicks;
    private int rollCooldown;
    private int biteCooldown;
    private Vec3 rollDir = Vec3.ZERO;
    /** True when the current prey was not chosen by the hunting rule (it hurt the lion, or a stage picked it). */
    private boolean forcedPrey;

    public ArmadilloLionEntity(EntityType<? extends ArmadilloLionEntity> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, ArmadilloLionRules.MAX_HEALTH)
                .add(Attributes.ARMOR, ArmadilloLionRules.BASE_ARMOR)
                .add(Attributes.ATTACK_DAMAGE, ArmadilloLionRules.BITE_DAMAGE)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, Phase.NONE.ordinal());
        this.entityData.define(CURLED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HuntGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ state

    public Phase phase() {
        int i = this.entityData.get(PHASE);
        return Phase.values()[Mth.clamp(i, 0, Phase.values().length - 1)];
    }

    private void setPhase(Phase p) {
        if (p != phase()) phaseTicks = 0;
        this.entityData.set(PHASE, p.ordinal());
    }

    public boolean isCurled() {
        return this.entityData.get(CURLED);
    }

    private void setCurled(boolean curled) {
        this.entityData.set(CURLED, curled);
        AttributeInstance armor = getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        armor.removeModifier(CURLED_ARMOR_ID);
        if (curled) {
            armor.addTransientModifier(new AttributeModifier(CURLED_ARMOR_ID, "Curled armour plates",
                    ArmadilloLionRules.CURLED_ARMOR_BONUS, AttributeModifier.Operation.ADDITION));
        }
    }

    public boolean isStalking() {
        return phase() == Phase.STALK;
    }

    @Nullable
    public LivingEntity prey() {
        return prey;
    }

    /** Hunts {@code target} now, whatever the hour or the noticing rule (retaliation; the recorder's stage). */
    public void hunt(LivingEntity target) {
        this.prey = target;
        this.forcedPrey = true;
        setPhase(Phase.STALK);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key) && level().isClientSide) {
            Phase p = phase();
            // a one-shot holds its last frame while its state runs: end the previous phase's
            roarState.stop();
            curlState.stop();
            uncurlState.stop();
            if (p == Phase.ROAR) roarState.start(tickCount);
            if (p == Phase.CURL) curlState.start(tickCount);
            if (p == Phase.UNCURL) uncurlState.start(tickCount);
            if (p == Phase.ROLL) rollState.start(tickCount);
            else rollState.stop();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) biteState.start(tickCount);
        else super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            idleState.animateWhen(phase() == Phase.NONE && !isCurled() && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4,
                    tickCount);
        }
    }

    // ------------------------------------------------------------------ the hunt

    /** The nearest target the hunting rule allows, or null. Players are found as entities (also ones outside the player list). */
    @Nullable
    LivingEntity findPrey() {
        if (!ArmadilloLionRules.isHuntingHour(level().getDayTime())) return null;
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(ArmadilloLionRules.STALK_RANGE), e -> e != this && e.isAlive())) {
            double d = distanceTo(e);
            boolean ok;
            if (e instanceof Player p) {
                ok = ArmadilloLionRules.mayStalkPlayer(d, crouching(p), p.isCreative() || p.isSpectator());
            } else {
                ok = isLivestock(e) && ArmadilloLionRules.mayStalkLivestock(d);
            }
            if (ok && d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    public static boolean isLivestock(LivingEntity e) {
        return e instanceof Sheep || e instanceof Pig || e instanceof Chicken || e instanceof Rabbit;
    }

    private static boolean crouching(Player p) {
        return p.isShiftKeyDown() || p.isCrouching();
    }

    private boolean keepsPrey() {
        if (prey == null || !prey.isAlive() || prey.level() != level()) return false;
        double d = distanceTo(prey);
        if (forcedPrey) return d <= ArmadilloLionRules.GIVE_UP_RANGE
                && !(prey instanceof Player p && (p.isCreative() || p.isSpectator()));
        if (!ArmadilloLionRules.isHuntingHour(level().getDayTime())) return false;
        boolean player = prey instanceof Player;
        Player p = player ? (Player) prey : null;
        return ArmadilloLionRules.keepsTarget(d, player, p != null && crouching(p), p != null && (p.isCreative() || p.isSpectator()));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (rollCooldown > 0) rollCooldown--;
        if (biteCooldown > 0) biteCooldown--;
        // retaliation: whatever hurt it becomes its prey, by day or night
        LivingEntity attacker = getLastHurtByMob();
        if (attacker != null && attacker != prey && attacker.isAlive() && tickCount - getLastHurtByMobTimestamp() < 5
                && !(attacker instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            prey = attacker;
            forcedPrey = true;
            if (phase() == Phase.NONE) setPhase(Phase.STALK);
        }
        if (phase() == Phase.NONE && tickCount % 10 == 0) {
            LivingEntity found = findPrey();
            if (found != null) {
                prey = found;
                forcedPrey = false;
                setPhase(Phase.STALK);
                playSound(CreatureSounds.get("creature.armadillo_lion.growl"), 1.0f, 0.9f + random.nextFloat() * 0.2f);
            }
        }
        if (phase() == Phase.NONE) return;
        phaseTicks++;
        boolean targetOk = keepsPrey();
        boolean hit = false, blocked = false;
        switch (phase()) {
            case STALK -> {
                if (!targetOk) break;
                getLookControl().setLookAt(prey, 30f, 30f);
                double d = distanceTo(prey);
                if (ArmadilloLionRules.startsRoll(d, rollCooldown == 0, hasLineOfSight(prey))) {
                    getNavigation().stop();
                    setPhase(Phase.ROAR);
                    playSound(CreatureSounds.get("creature.armadillo_lion.roar"), 2.0f, 1.0f);
                    return;
                }
                double reach = getBbWidth() / 2 + prey.getBbWidth() / 2 + 0.9;
                if (d <= reach) {
                    getNavigation().stop();
                    if (biteCooldown == 0) bite(prey);
                } else if (phaseTicks % 8 == 1 || getNavigation().isDone()) {
                    // creeping while the roll is ready, a quick trot while it cools down
                    getNavigation().moveTo(prey, rollCooldown == 0 ? 0.65 : 1.2);
                }
            }
            case ROAR, CURL -> {
                getNavigation().stop();
                if (prey != null) getLookControl().setLookAt(prey, 60f, 60f);
                if (phase() == Phase.CURL && phaseTicks >= ArmadilloLionRules.CURL_TICKS) startRoll();
            }
            case ROLL -> {
                Vec3 to = prey == null ? rollDir : new Vec3(prey.getX() - getX(), 0, prey.getZ() - getZ());
                if (to.lengthSqr() > 1.0E-4) {
                    rollDir = rollDir.scale(0.85).add(to.normalize().scale(0.15)).normalize();
                }
                Vec3 v = getDeltaMovement();
                setDeltaMovement(rollDir.x * ArmadilloLionRules.ROLL_SPEED, v.y, rollDir.z * ArmadilloLionRules.ROLL_SPEED);
                float yaw = (float) (Mth.atan2(rollDir.z, rollDir.x) * Mth.RAD_TO_DEG) - 90f;
                setYRot(yaw);
                setYBodyRot(yaw);
                setYHeadRot(yaw);
                if (prey != null && getBoundingBox().inflate(0.35).intersects(prey.getBoundingBox())) {
                    rollHit(prey);
                    hit = true;
                }
                blocked = horizontalCollision && phaseTicks > 3;
                if (onGround()) {
                    // ground dust kicked up behind the rolling ball, every tick
                    ((ServerLevel) level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                                    net.minecraft.core.particles.ParticleTypes.BLOCK, getBlockStateOn()),
                            getX() - rollDir.x * 0.5, getY() + 0.1, getZ() - rollDir.z * 0.5, 3, 0.35, 0.05, 0.35, 0.08);
                }
            }
            default -> { }
        }
        Phase before = phase();
        Phase next = ArmadilloLionRules.next(before, phaseTicks, targetOk, hit, blocked);
        if (next != before) {
            if (before == Phase.ROLL) endRoll();
            if (before == Phase.UNCURL && next == Phase.STALK) rollCooldown = ArmadilloLionRules.ROLL_COOLDOWN;
            if (next == Phase.NONE) {
                prey = null;
                forcedPrey = false;
                if (isCurled()) setCurled(false);
            }
            setPhase(next);
        }
    }

    private void startRoll() {
        if (phase() != Phase.CURL) return;
        setCurled(true);
        Vec3 to = prey == null ? getLookAngle() : new Vec3(prey.getX() - getX(), 0, prey.getZ() - getZ());
        rollDir = to.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : new Vec3(to.x, 0, to.z).normalize();
        playSound(CreatureSounds.get("creature.armadillo_lion.roll"), 1.5f, 1.0f);
        setPhase(Phase.ROLL);
    }

    private void endRoll() {
        setCurled(false);
        rollCooldown = ArmadilloLionRules.ROLL_COOLDOWN;
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.2, v.y, v.z * 0.2);
    }

    /** The rolling ball strikes: 7 damage and a hard shove along the roll. */
    void rollHit(LivingEntity target) {
        if (target.hurt(damageSources().mobAttack(this), ArmadilloLionRules.ROLL_DAMAGE)) {
            target.knockback(ArmadilloLionRules.ROLL_KNOCKBACK, -rollDir.x, -rollDir.z);
            target.hurtMarked = true;
        }
    }

    private void bite(LivingEntity target) {
        biteCooldown = 20;
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        level().broadcastEntityEvent(this, EVENT_BITE);
        doHurtTarget(target);
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
        return size.height * 0.85f;
    }

    // ------------------------------------------------------------------ animal plumbing

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    public static boolean checkSpawnRules(EntityType<ArmadilloLionEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        var below = level.getBlockState(pos.below());
        boolean ground = below.is(BlockTags.SAND) || below.is(Blocks.GRAVEL) || below.is(Blocks.STONE)
                || below.is(Blocks.GRASS_BLOCK) || below.is(BlockTags.TERRACOTTA) || below.is(Blocks.SANDSTONE)
                || below.is(Blocks.ANDESITE) || below.is(Blocks.CALCITE);
        return ground && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isCurled() ? null : CreatureSounds.get("creature.armadillo_lion.growl");
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CreatureSounds.get("creature.armadillo_lion.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CreatureSounds.get("creature.armadillo_lion.death");
    }

    /** Keeps the hunt's flags while it runs, so wandering goals do not pull the lion away from its prey. */
    private final class HuntGoal extends Goal {
        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return phase() != Phase.NONE;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
