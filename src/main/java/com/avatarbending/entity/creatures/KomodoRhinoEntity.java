package com.avatarbending.entity.creatures;

import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The komodo rhino (creatures spec 3.7): Fire Nation heavy cavalry. A plated lizard with a rhino's
 * horn. Slow, armoured and fire immune; tamed by riding. Sprinting while ridden builds a CHARGE:
 * after {@value #CHARGE_TICKS} ticks the first creature in its path is rammed for
 * {@value #RAM_DAMAGE} damage and thrown back, then the charge cools down.
 */
public class KomodoRhinoEntity extends CreatureMount {
    public static final int CHARGE_TICKS = 20;
    public static final float RAM_DAMAGE = 10f;
    public static final int RAM_COOLDOWN = 80;
    public static final double SPRINT_BONUS = 1.6;

    private int chargeTicks;
    /** Ticks in a row without sprinting movement while ridden (the charge survives {@value #STILL_GRACE}). */
    private int stillTicks;
    private static final int STILL_GRACE = 3;
    private int ramCooldown;
    private double lastX, lastZ;

    public KomodoRhinoEntity(EntityType<? extends KomodoRhinoEntity> type, Level level) {
        super(type, level, "komodo_rhino");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(48 + random.nextInt(5));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.19 + random.nextDouble() * 0.03);
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.45 + random.nextDouble() * 0.05);
    }

    @Override
    public boolean canSprint() {
        return true;
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        float base = super.getRiddenSpeed(player);
        return player.isSprinting() ? (float) (base * SPRINT_BONUS) : base;
    }

    public int chargeTicks() { return chargeTicks; }

    public int ramCooldown() { return ramCooldown; }

    /** GameTest seam: as if the rider had sprinted for {@code ticks}. */
    public void setChargeTicks(int ticks) { this.chargeTicks = ticks; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (ramCooldown > 0) ramCooldown--;
        // a player-steered mount is moved by its rider's client: on the server its velocity is zero and
        // xo is reset before this runs, so "moving" is read from where it was one tick ago
        double dx = getX() - lastX, dz = getZ() - lastZ;
        lastX = getX();
        lastZ = getZ();
        boolean sprinting = getControllingPassenger() instanceof Player rider && rider.isSprinting()
                && dx * dx + dz * dz > 0.01;
        // the rider's client moves the mount, so a tick or two can pass with no movement packet: a short grace
        if (sprinting) { chargeTicks++; stillTicks = 0; }
        else if (getControllingPassenger() != null && ++stillTicks > STILL_GRACE) chargeTicks = 0;
        if (sprinting && chargeTicks >= 4 && level() instanceof ServerLevel dust) {
            // the charge kicks up a trail of dust from the ground under its feet
            var below = level().getBlockState(blockPosition().below());
            if (!below.isAir()) {
                float yawBack = getYRot() * Mth.DEG_TO_RAD;
                dust.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, below),
                        getX() + Mth.sin(yawBack) * 0.9, getY() + 0.15, getZ() - Mth.cos(yawBack) * 0.9,
                        chargeTicks >= CHARGE_TICKS ? 14 : 8, 0.6, 0.1, 0.6, 0.12);
                dust.sendParticles(ParticleTypes.POOF, getX() + Mth.sin(yawBack) * 0.9, getY() + 0.2,
                        getZ() - Mth.cos(yawBack) * 0.9, 2, 0.4, 0.05, 0.4, 0.04);
            }
        }
        if (chargeTicks >= CHARGE_TICKS && ramCooldown == 0) {
            if (tickCount % 4 == 0 && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.1, getZ(), 2, 0.4, 0, 0.4, 0.01);
            }
            tryRam();
        }
    }

    /** Rams the first creature just ahead. @return the rammed entity, or null */
    public LivingEntity tryRam() {
        if (chargeTicks < CHARGE_TICKS || ramCooldown > 0) return null;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 front = position().add(forward.scale(getBbWidth() * 0.5 + 0.6));
        List<LivingEntity> hit = level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().move(forward.scale(0.9)).inflate(0.3, 0, 0.3),
                e -> e != this && !hasPassenger(e) && e.isAlive());
        if (hit.isEmpty()) return null;
        LivingEntity target = hit.get(0);
        for (LivingEntity e : hit) if (e.distanceToSqr(front) < target.distanceToSqr(front)) target = e;
        target.hurt(damageSources().mobAttack(this), RAM_DAMAGE);
        target.knockback(2.5, -forward.x, -forward.z);
        target.setDeltaMovement(target.getDeltaMovement().add(0, 0.5, 0));
        target.hurtMarked = true;
        level().broadcastEntityEvent(this, EVENT_ATTACK);
        if (level() instanceof ServerLevel impact) {
            impact.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 0.8, target.getZ(), 1, 0, 0, 0, 0);
            impact.sendParticles(ParticleTypes.POOF, target.getX(), target.getY() + 0.3, target.getZ(), 25, 0.5, 0.3, 0.5, 0.15);
            impact.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.4, 0.4, 0.4, 0.4);
        }
        playSound(cue("charge"), 2.0f, 1.0f);
        ramCooldown = RAM_COOLDOWN;
        chargeTicks = 0;
        com.avatarbending.AvatarBending.LOGGER.info("Komodo rhino {} rammed {}", getId(), target.getType().getDescriptionId());
        return target;
    }

    @Override
    protected CreatureMount createChild(ServerLevel level) {
        return CreatureEntities.KOMODO_RHINO.get().create(level);
    }

    @Override
    protected double seatHeight() {
        return 1.12;
    }

    public static boolean checkSpawnRules(EntityType<KomodoRhinoEntity> type, LevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).isSolid() && level.getRawBrightness(pos, 0) > 8;
    }
}
