package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.BloodbendingVfx;
import com.avatarbending.ability.water.MasterBody;
import com.avatarbending.ability.water.MasterPose;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.BloodbendingRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/**
 * The bloodbender's grip on one body (#16). HOLD lifts, holds and drags the victim to a point in
 * front of the bender (it follows the bender's gaze); MARIONETTE walks it along the bender's gaze
 * and, every {@link BloodbendingRules#STRIKE_INTERVAL_TICKS}, makes a mob puppet strike the nearest
 * other body - Hama made Aang and Sokka fight. Either way the victim's arms are bound every tick
 * ({@link ArmBinding}), fall damage is cleared, its head is forced to face where the bender wants,
 * and it jerks on a fixed beat: "rigid and abrupt", never flowing (spec row 16).
 */
public class BloodHoldConstruct extends WaterConstruct {
    public enum Kind { HOLD, MARIONETTE }

    private Kind kind = Kind.HOLD;
    @Nullable private UUID targetId;
    @Nullable private LivingEntity targetRef;
    private int strikes;
    private int age;
    private boolean posed;

    public BloodHoldConstruct(EntityType<? extends BloodHoldConstruct> type, Level level) {
        super(type, level);
    }

    public void setup(Kind kind, LivingEntity target) {
        this.kind = kind;
        this.targetRef = target;
        this.targetId = target.getUUID();
    }

    public Kind kind() { return kind; }

    public int strikeCount() { return strikes; }

    @Nullable
    public LivingEntity target() {
        if (targetRef != null && targetRef.isAlive()) return targetRef;
        if (targetId == null || !(level() instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(targetId);
        return e instanceof LivingEntity living && living.isAlive() ? (targetRef = living) : null;
    }

    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        LivingEntity target = target();
        if (owner == null || target == null
                || target.distanceToSqr(owner) > BloodbendingRules.BREAK_DISTANCE * BloodbendingRules.BREAK_DISTANCE) {
            discard();
            return;
        }
        age++;
        if (age == BloodbendingRules.POSE_HOLD_TICK && life > 10) {
            MasterPose.hold(owner, abilityId());
            posed = true;
        }
        setPos(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
        ArmBinding.bind(target, 5);
        target.resetFallDistance();
        if (target instanceof Mob mob) mob.getNavigation().stop();
        boolean twitch = BloodbendingRules.twitchDue(age);
        if (kind == Kind.HOLD) {
            Vec3 anchor = owner.getEyePosition().add(owner.getLookAngle().scale(BloodbendingRules.HOLD_DISTANCE))
                    .add(0, BloodbendingRules.LIFT - target.getBbHeight() * 0.5, 0);
            Vec3 gap = anchor.subtract(target.position());
            // Puppet-string jerks: the body is yanked on its beat ticks and hangs frozen in between.
            if (BloodbendingRules.jerkOn(age)) {
                double[] pull = BloodbendingRules.jerkPull(gap.x, gap.y, gap.z);
                target.setDeltaMovement(pull[0], pull[1], pull[2]);
            } else {
                target.setDeltaMovement(Vec3.ZERO);
            }
        } else {
            Vec3 look = owner.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            if (flat.lengthSqr() > 1e-6) flat = flat.normalize().scale(BloodbendingRules.MARIONETTE_WALK);
            // Stiff steps: the puppet only moves on its beats, standing rigid between them.
            double step = BloodbendingRules.jerkOn(age) ? BloodbendingRules.MARIONETTE_BEAT_SCALE : 0.0;
            target.setDeltaMovement(flat.x * step, target.getDeltaMovement().y, flat.z * step);
            if (BloodbendingRules.strikeDue(age) && target instanceof Mob puppet) forceStrike(level, owner, target, puppet);
        }
        if (twitch) {
            float jerk = (age / BloodbendingRules.TWITCH_PERIOD_TICKS % 2 == 0) ? 14f : -14f;
            target.setYRot(owner.getYRot() + 180f + jerk);
            target.setYHeadRot(target.getYRot());
            target.setYBodyRot(target.getYRot());
            // The head is yanked too: pitch kicks up and down on alternate twitches.
            target.setXRot((age / BloodbendingRules.TWITCH_PERIOD_TICKS % 2 == 0 ? 1f : -1f) * BloodbendingRules.HEAD_JERK_DEGREES);
        }
        target.hurtMarked = true;
        if (age % 20 == 1) WaterSoundCues.playFamily(level, target.position(), "bloodbending", "loop", 0.8f);
    }

    private void forceStrike(ServerLevel level, ServerPlayer owner, LivingEntity target, Mob puppet) {
        LivingEntity victim = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3),
                        e -> e.isAlive() && e != target && e != owner && !e.isSpectator())
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(target))).orElse(null);
        if (victim == null) return;
        puppet.lookAt(victim, 360f, 360f);
        puppet.swing(InteractionHand.MAIN_HAND);
        if (puppet.doHurtTarget(victim)) {
            strikes++;
            vfx().play(BloodbendingVfx.strike(victim.position().add(0, victim.getBbHeight() * 0.6, 0)));
            WaterSoundCues.playFamily(level, victim.position(), "bloodbending", "impact", 0.8f);
        }
    }

    @Override
    protected void onExpire() {
        // The body drops when the grip lets go.
        LivingEntity target = target();
        if (target != null) target.setDeltaMovement(target.getDeltaMovement().multiply(0.2, 0, 0.2));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (posed && reason.shouldDestroy()) {
            posed = false;
            MasterPose.relax(waterOwner(), abilityId());
        }
        super.remove(reason);
    }

    @Override
    protected VfxSpec vfxSpec() {
        LivingEntity target = target();
        ServerPlayer owner = waterOwner();
        if (target == null || owner == null) return VfxSpec.builder().build();
        return BloodbendingVfx.grip(MasterBody.raisedHands(owner), target, age, BloodbendingRules.twitchDue(age));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = tag.getInt("Kind") == 1 ? Kind.MARIONETTE : Kind.HOLD;
        if (tag.hasUUID("Target")) targetId = tag.getUUID("Target");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        if (targetId != null) tag.putUUID("Target", targetId);
    }
}
