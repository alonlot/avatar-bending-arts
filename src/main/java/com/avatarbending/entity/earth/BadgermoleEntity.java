package com.avatarbending.entity.earth;

import com.avatarbending.entity.creatures.BadgermoleTrialActor;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.avatarbending.core.earth.VibrationSense;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The badgermole (earth spec 3, 6, 7; ruling P-7): enormous, blind, brown-furred with one white
 * stripe between two black down the back and white mask-like face patches. Targets by vibration
 * only ({@link VibrationSense}), calmed by music ({@code world.earth.BadgermoleMusic}), and, inside
 * its cavern, the teacher of the neutral-jing trial (circle and lead orders from the trial
 * service). Not rideable (P-7: the mount is Phase 5) and never spawned naturally.
 */
public class BadgermoleEntity extends PathfinderMob implements GeoEntity, BadgermoleTrialActor {
    public static final String ANIM_IDLE = "animation.badgermole.idle";
    public static final String ANIM_WALK = "animation.badgermole.walk";
    public static final String ANIM_CALM = "animation.badgermole.calm";
    public static final String ANIM_STAMP = "animation.badgermole.stamp";
    /** Name of the triggerable stamp on the main controller. */
    public static final String TRIGGER_STAMP = "stamp";

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(ANIM_IDLE);
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(ANIM_WALK);
    private static final RawAnimation CALM = RawAnimation.begin().thenLoop(ANIM_CALM);
    private static final RawAnimation STAMP = RawAnimation.begin().thenPlay(ANIM_STAMP);

    /** Client mirror of {@link #isPacified(long)}, for the calm-sit animation. */
    private static final EntityDataAccessor<Boolean> CALM_FLAG =
            SynchedEntityData.defineId(BadgermoleEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Vec3> lastHeard = new HashMap<>();
    private long pacifiedUntil;
    private long lastPerceivedTarget;
    @Nullable private BlockPos home;
    @Nullable private UUID circleTarget;
    @Nullable private BlockPos leadPad;
    /** The pads still to lead to after {@link #leadPad} (BadgermoleTrialActor#leadRoute). */
    private final ArrayDeque<BlockPos> route = new ArrayDeque<>();
    /** Every pad this mole has stamped while leading, in order (read by the trial and the tests). */
    private final List<BlockPos> stamped = new ArrayList<>();

    public BadgermoleEntity(EntityType<? extends BadgermoleEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CALM_FLAG, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BadgermoleCircleGoal(this));
        goalSelector.addGoal(1, new BadgermoleLeadGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        // A calmed badgermole settles down and sits instead of wandering.
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override
            public boolean canUse() {
                return !isCalm() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new BadgermoleVibrationTargetGoal(this));
    }

    public boolean isPacified(long now) {
        return now < pacifiedUntil;
    }

    /** Calm until game time {@code until} (never shortens an existing calm); drops any target. */
    public void pacify(long until) {
        if (until > pacifiedUntil) pacifiedUntil = until;
        setTarget(null);
        getNavigation().stop();
        lastHeard.clear();
        if (!level().isClientSide) entityData.set(CALM_FLAG, isPacified(level().getGameTime()));
    }

    /** Synced calm state (both sides): drives the calm-sit animation. */
    public boolean isCalm() {
        return entityData.get(CALM_FLAG);
    }

    /** True while the trial service has it circling a student or leading the follow sequence. */
    public boolean isTeaching() {
        return circleTarget != null || leadPad != null;
    }

    @Nullable public BlockPos getHome() { return home; }
    public void setHome(BlockPos home) { this.home = home.immutable(); }
    @Nullable public UUID getCircleTarget() { return circleTarget; }
    public void setCircleTarget(@Nullable UUID player) { this.circleTarget = player; if (player != null) setTarget(null); }
    /**
     * BadgermoleTrialActor (lane-earth-world's cavern trial, beat 3 "copy the badgermoles"): walk the
     * route pad by pad and stamp on each one ({@link BadgermoleLeadGoal}). A new route replaces the old.
     */
    @Override
    public void leadRoute(List<BlockPos> pads) {
        route.clear();
        for (BlockPos pad : pads) route.add(pad.immutable());
        setLeadPad(route.poll());
        playSound(EarthSounds.hero("badgermole_rumble").get(), 1.0f, 1.0f);
    }

    /** BadgermoleTrialActor: calm (music) and so willing to lead right now. */
    @Override
    public boolean isPacified() {
        return isPacified(level().getGameTime());
    }

    /** Stamps the current lead pad (animation, sound, dust of the pad's block) and moves on to the next. */
    public void stampLeadPad() {
        BlockPos pad = leadPad;
        if (pad == null) return;
        stamped.add(pad);
        triggerAnim("main", TRIGGER_STAMP);
        if (level() instanceof ServerLevel server) {
            EarthSounds.play(server, null, pad.getX() + 0.5, pad.getY() + 1.0, pad.getZ() + 0.5,
                    EarthSounds.BADGERMOLE_STAMP, SoundSource.NEUTRAL, 1.2f, 0.8f);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(pad)),
                    pad.getX() + 0.5, pad.getY() + 1.05, pad.getZ() + 0.5, 24, 0.6, 0.05, 0.6, 0.1);
        }
        setLeadPad(route.poll());
    }

    /** The pads stamped so far while leading, oldest first. */
    public List<BlockPos> stampedPads() {
        return Collections.unmodifiableList(stamped);
    }

    @Nullable public BlockPos getLeadPad() { return leadPad; }
    public void setLeadPad(@Nullable BlockPos pad) { this.leadPad = pad == null ? null : pad.immutable(); if (pad != null) setTarget(null); }

    /**
     * The blind hunt: remembers where each candidate was at the last sample, and targets the
     * nearest one whose movement since then is felt (VibrationSense). No line of sight, no light.
     */
    public void updateVibrationTarget(Iterable<? extends Player> candidates, long now) {
        if (isPacified(now) || isTeaching()) {
            lastHeard.clear();
            if (getTarget() != null) setTarget(null);
            return;
        }
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player p : candidates) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                lastHeard.remove(p.getUUID());
                continue;
            }
            Vec3 pos = p.position();
            Vec3 previous = lastHeard.put(p.getUUID(), pos);
            if (previous == null) continue;
            double distance = distanceTo(p);
            if (VibrationSense.perceives(pos.x - previous.x, pos.y - previous.y, pos.z - previous.z,
                    p.isShiftKeyDown(), distance) && distance < bestDistance) {
                best = p;
                bestDistance = distance;
            }
        }
        if (best != null) {
            setTarget(best);
            lastPerceivedTarget = now;
        } else if (getTarget() != null && now - lastPerceivedTarget > VibrationSense.FORGET_TICKS) {
            setTarget(null);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            boolean calm = isPacified(level().getGameTime());
            if (calm != isCalm()) entityData.set(CALM_FLAG, calm);
        }
    }

    /** The attack is a stamp and a rake of the digging claws. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        triggerAnim("main", TRIGGER_STAMP);
        playSound(EarthSounds.BADGERMOLE_STAMP.get(), 1.2f, 0.9f + random.nextFloat() * 0.2f);
        return hit;
    }

    /** P-7: not a mount (deferred to Phase 5). */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() { return isCalm() ? EarthSounds.BADGERMOLE_SNIFF.get() : EarthSounds.BADGERMOLE_AMBIENT.get(); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return EarthSounds.BADGERMOLE_HURT.get(); }

    @Override
    protected SoundEvent getDeathSound() { return EarthSounds.BADGERMOLE_DEATH.get(); }

    @Override
    public int getAmbientSoundInterval() { return 200; }

    @Override
    protected float getSoundVolume() { return 1.4f; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("PacifiedUntil", pacifiedUntil);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        pacifiedUntil = tag.getLong("PacifiedUntil");
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (state.isMoving()) return state.setAndContinue(WALK);
            return state.setAndContinue(isCalm() ? CALM : IDLE);
        }).triggerableAnim(TRIGGER_STAMP, STAMP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
