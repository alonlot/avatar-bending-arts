package com.avatarbending.entity.water;

import com.avatarbending.item.water.GearSounds;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hakoda's tangle mine, "Stink 'n Sink" (water spec 5): a bamboo frame and dried animal skin
 * filled with skunk fish and seaweed, netted round with kelp rope. It floats, it arms after
 * {@link #ARM_TICKS} so the one who set it can step away, and it bursts on contact (or when hit).
 *
 * <p>The burst is a puff, not a blast: it never interacts with blocks (no block damage, no fire,
 * no {@code Level.explode}) and only stings whoever is right on top of it ({@link #BURST_DAMAGE}).
 * The work is done by what it throws out: the stink (nausea, a moment of blindness) and the
 * seaweed net that snares everything within {@link #EFFECT_RADIUS} (heavy slowness, momentum
 * stopped dead).
 */
public class TangleMineEntity extends Entity implements ItemSupplier {
    public static final int ARM_TICKS = 40;
    public static final double EFFECT_RADIUS = 3.0;
    /** Only things within this distance of the burst take {@link #BURST_DAMAGE}. */
    public static final double BURST_RADIUS = 1.5;
    public static final float BURST_DAMAGE = 2.0f;
    /** The seaweed net: Slowness IV, i.e. nearly rooted, for 5 s. */
    public static final int SNARE_TICKS = 100;
    public static final int SNARE_AMPLIFIER = 3;
    public static final int STINK_TICKS = 200;
    public static final int BLIND_TICKS = 40;
    /** How deep the floating bundle rides in the water (blocks of its 0.5 high box submerged). */
    public static final double FLOAT_DEPTH = 0.2;

    private int age;

    public TangleMineEntity(EntityType<? extends TangleMineEntity> type, Level level) {
        super(type, level);
    }

    /** Server side: spawns a new, unarmed mine at the given position. */
    public static TangleMineEntity place(Level level, double x, double y, double z) {
        TangleMineEntity mine = new TangleMineEntity(WaterEntities.TANGLE_MINE.get(), level);
        mine.setPos(x, y, z);
        mine.setYRot(level.random.nextFloat() * 360f);
        level.addFreshEntity(mine);
        GearSounds.play(mine, GearSounds.TANGLE_MINE_ARM);
        return mine;
    }

    public void armNow() {
        age = Math.max(age, ARM_TICKS);
    }

    public boolean isArmed() {
        return age >= ARM_TICKS;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();   // baseTick measures how deep in water the box sits (getFluidHeight) and lets currents push it
        Vec3 motion = getDeltaMovement();
        double submerged = getFluidHeight(FluidTags.WATER);
        if (submerged > 0.0) {
            // buoyant: pulled toward riding FLOAT_DEPTH deep, damped so it settles and bobs
            double lift = (submerged - FLOAT_DEPTH) * 0.12;
            motion = new Vec3(motion.x * 0.85, motion.y * 0.75 + lift, motion.z * 0.85);
        } else {
            motion = new Vec3(motion.x * 0.9, motion.y - 0.04, motion.z * 0.9);
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, getDeltaMovement());
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
        if (level().isClientSide) return;
        age++;
        if (isArmed() && !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.25),
                e -> e.isAlive() && !e.isSpectator()).isEmpty()) {
            detonate();
        }
    }

    /** Bursts the mine: stink and seaweed over {@link #EFFECT_RADIUS}; touches no block. */
    public void detonate() {
        if (level().isClientSide || isRemoved()) return;
        discard();
        Vec3 at = position().add(0, getBbHeight() * 0.5, 0);
        DamageSource burst = damageSources().explosion(this, null);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(EFFECT_RADIUS), e -> e.isAlive() && !e.isSpectator())) {
            if (victim.distanceToSqr(at) > EFFECT_RADIUS * EFFECT_RADIUS) continue;
            if (victim.distanceToSqr(at) <= BURST_RADIUS * BURST_RADIUS) victim.hurt(burst, BURST_DAMAGE);
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, STINK_TICKS));       // the skunk fish
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SNARE_TICKS, SNARE_AMPLIFIER)); // the net
            Vec3 m = victim.getDeltaMovement();
            victim.setDeltaMovement(0.0, Math.min(m.y, 0.0), 0.0);   // caught mid-stride
            victim.hurtMarked = true;
        }
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 40, 0.8, 0.3, 0.8, 0.3);
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.KELP)),
                    at.x, at.y + 0.2, at.z, 36, 0.4, 0.3, 0.4, 0.25);           // shredded seaweed
            server.sendParticles(ParticleTypes.SNEEZE, at.x, at.y + 0.3, at.z, 30, 1.2, 0.5, 1.2, 0.02); // the stink
        }
        GearSounds.play(level(), at.x, at.y, at.z, GearSounds.TANGLE_MINE_BURST, 1.0f, 1.0f);
    }

    /** Ticks since it was set (the renderer's bob phase is seeded from the entity id instead). */
    public int age() {
        return age;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushedByFluid() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (!level().isClientSide) detonate();
        return true;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(WaterItems.TANGLE_MINE.get());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        age = tag.getInt("MineAge");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("MineAge", age);
    }
}
