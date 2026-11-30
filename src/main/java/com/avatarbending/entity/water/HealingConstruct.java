package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.HealingVfx;
import com.avatarbending.ability.water.MasterBody;
import com.avatarbending.ability.water.MasterPose;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.HealingRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * #14 Healing's channel: the water clinging to a body while it heals. It follows the body, heals
 * one pulse every {@link HealingRules#PULSE_TICKS} ticks until the channel's total is spent, and
 * carries the silvery-blue glow ({@link HealingVfx}). Kinds: the bender's own watery GLOVE (L), an
 * ALLY being healed (R, D5), and a CLEANSE (shift) that only shows the poison drawn out. The
 * channel ends early if the body dies or walks out of reach of its healer. It only ever writes
 * health and the frozen-ticks counter - never a bender's element.
 */
public class HealingConstruct extends WaterConstruct {
    public enum Kind { GLOVE, ALLY, CLEANSE }

    /** The channel breaks if the body is farther than this from its healer. */
    public static final double REACH = 12;

    private Kind kind = Kind.GLOVE;
    @Nullable private UUID targetId;
    @Nullable private LivingEntity targetRef;
    private float perPulse;
    private int pulsesLeft;
    private int age;
    private boolean spirit;
    /** Visuals wait for the release clip's strike (the water reaches the body with the palms). */
    private int dormant;
    private boolean posed;
    /** From this tick the healer keeps the slow circular passes (healing loop pose) until the end. */
    public static final int POSE_HOLD_TICK = 28;

    public HealingConstruct(EntityType<? extends HealingConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * @param total  health the whole channel restores
     * @param pulses how many pulses it is spread over (the caller may have applied the first)
     */
    public void setup(Kind kind, LivingEntity target, float total, int pulses, boolean spirit) {
        this.kind = kind;
        this.targetRef = target;
        this.targetId = target.getUUID();
        this.pulsesLeft = Math.max(0, pulses);
        this.perPulse = HealingRules.perPulse(total, Math.max(1, pulses));
        this.spirit = spirit;
    }

    public void setDormant(int ticks) { this.dormant = Math.max(0, ticks); }

    public Kind kind() { return kind; }

    public boolean spirit() { return spirit; }

    public int pulsesLeft() { return pulsesLeft; }

    @Nullable
    public LivingEntity target() {
        if (targetRef != null && targetRef.isAlive()) return targetRef;
        if (targetId == null || !(level() instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(targetId);
        return e instanceof LivingEntity living && living.isAlive() ? (targetRef = living) : null;
    }

    /** One heal pulse now (the ability calls this at once so the first pulse lands on the cast). */
    public void pulse() {
        LivingEntity target = target();
        if (target == null || pulsesLeft <= 0) return;
        pulsesLeft--;
        if (kind != Kind.CLEANSE) target.heal(perPulse);
        // "Body temperature control": the water's warmth thaws a freezing body.
        target.setTicksFrozen(0);
    }

    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        LivingEntity target = target();
        if (owner == null || target == null || target.distanceToSqr(owner) > REACH * REACH) {
            discard();
            return;
        }
        age++;
        if (age == POSE_HOLD_TICK && kind != Kind.CLEANSE && life > 12) {
            MasterPose.hold(owner, abilityId());
            posed = true;
        }
        setPos(target.getX(), target.getY(), target.getZ());
        if (HealingRules.pulseDue(age)) pulse();
        if (age % 40 == 20) WaterSoundCues.playFamily((ServerLevel) level(), position(), "healing", "loop", 0.5f);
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
    protected void onExpire() {
        LivingEntity target = target();
        if (target == null || !(level() instanceof ServerLevel server)) return;
        WaterSoundCues.playFamily(server, target.position(), "healing", "impact", 0.6f);
        ServerPlayer owner = waterOwner();
        if (owner != null) vfx().play(HealingVfx.release(target));
    }

    @Override
    protected VfxSpec vfxSpec() {
        LivingEntity target = target();
        if (target == null || age < dormant) return VfxSpec.builder().build();
        ServerPlayer owner = waterOwner();
        return switch (kind) {
            case GLOVE -> HealingVfx.glow(target, MasterBody.hands(target), age, spirit);
            case ALLY -> {
                VfxSpec glow = HealingVfx.glow(target, null, age, spirit);
                if (owner == null) yield glow;
                VfxSpec stream = HealingVfx.allyStream(MasterBody.hands(owner), target, age);
                VfxSpec.Builder b = VfxSpec.builder();
                glow.emitters().forEach(b::emitter);
                glow.ribbons().forEach(b::ribbon);
                stream.emitters().forEach(b::emitter);
                stream.ribbons().forEach(b::ribbon);
                yield b.build();
            }
            case CLEANSE -> HealingVfx.glow(target, null, age, false);
        };
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Kind[] kinds = Kind.values();
        kind = kinds[Math.max(0, Math.min(kinds.length - 1, tag.getInt("Kind")))];
        if (tag.hasUUID("Target")) targetId = tag.getUUID("Target");
        float p = tag.getFloat("PerPulse");
        perPulse = Float.isFinite(p) ? Math.max(0f, Math.min(40f, p)) : 0f;
        pulsesLeft = Math.max(0, Math.min(20, tag.getInt("PulsesLeft")));
        spirit = tag.getBoolean("Spirit");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind.ordinal());
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putFloat("PerPulse", perPulse);
        tag.putInt("PulsesLeft", pulsesLeft);
        tag.putBoolean("Spirit", spirit);
    }
}
