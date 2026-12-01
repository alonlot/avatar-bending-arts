package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The land mounts of the nations that follow horse rules (creatures spec, ruling C-9): the ostrich
 * horse, the polar bear dog and the komodo rhino. Taming, the saddle slot and inventory screen,
 * breeding, jumping and riding come from vanilla's {@link AbstractHorse}; each species supplies its
 * model, stats, sounds and its own special.
 *
 * <p>Sounds are the species' catalog cues {@code creature.<species>.ambient|hurt|death|angry}.
 * Animation states are client side, read by the species model.
 */
public abstract class CreatureMount extends AbstractHorse {
    public static final byte EVENT_ATTACK = 70;
    public static final byte EVENT_CALL = 71;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    public final AnimationState callState = new AnimationState();

    private final String species;

    protected CreatureMount(EntityType<? extends CreatureMount> type, Level level, String species) {
        super(type, level);
        this.species = species;
    }

    public String species() { return species; }

    /** A new foal of this species (vanilla calls this for breeding). */
    protected abstract CreatureMount createChild(ServerLevel level);

    /** Seat height of the rider above the mount's feet, in blocks (before the rider's own offset). */
    protected abstract double seatHeight();

    @Override
    public double getPassengersRidingOffset() {
        return seatHeight();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        CreatureMount child = createChild(level);
        if (child != null && partner instanceof AbstractHorse other) setOffspringAttributes(partner, child);
        return child;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return other != this && other.getClass() == getClass() && canParent() && ((AbstractHorse) other).isTamed()
                && ((CreatureMount) other).canParentPublic();
    }

    private boolean canParentPublic() { return canParent(); }

    @Override
    public boolean canWearArmor() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) idleState.animateWhen(!isStanding(), tickCount);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_ATTACK) attackState.start(tickCount);
        else if (id == EVENT_CALL) callState.start(tickCount);
        else super.handleEntityEvent(id);
    }

    /** A melee hit with the species' attack animation; the base adds no special. */
    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, EVENT_ATTACK);
        return super.doHurtTarget(target);
    }

    // ------------------------------------------------------------------ sounds

    protected SoundEvent cue(String beat) {
        return CreatureSounds.get("creature." + species + "." + beat);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (!level().isClientSide) level().broadcastEntityEvent(this, EVENT_CALL);
        return cue("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return cue("hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return cue("death");
    }

    @Override
    protected SoundEvent getAngrySound() {
        return cue("angry");
    }

    /** True when {@code entity} is this mount's owner, by UUID (an offline-listed owner still counts). */
    public boolean isOwner(@Nullable LivingEntity entity) {
        return entity != null && getOwnerUUID() != null && getOwnerUUID().equals(entity.getUUID());
    }
}
