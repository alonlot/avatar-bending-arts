package com.avatarbending.entity.fire;

import com.avatarbending.ability.fire.BlazingRingCampMath;
import com.avatarbending.ability.fire.BlazingRingCampVfx;
import com.avatarbending.ability.fire.BlazingRingMath;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The camp ring (Blazing Ring's full hold): a stationary ring of fire on the ground round the caster that
 * breathes on the {@link BlazingRingCampMath} timeline. A creature that touches the flame band is hurt (fire
 * damage), thrown outward and set alight, at most once per {@link BlazingRingCampMath#REHIT_TICKS} ticks; the
 * ground well inside the ring is safe. No fire blocks. With the owner offline the ring hurts nobody and ends.
 * On each exhale a small flame curls at the owner's mouth. Visuals through the VfxSpec seam.
 */
public class CampRingConstruct extends BendingConstruct {

    private float damage = -1f;
    private double baseRadius = BlazingRingCampMath.MIN_RADIUS;
    private VfxRamp ramp = VfxRamp.FIRE;
    private final Map<UUID, Integer> lastHit = new HashMap<>();
    @org.jetbrains.annotations.Nullable private com.avatarbending.ability.VfxHandle effect;

    public CampRingConstruct(EntityType<? extends CampRingConstruct> type, Level level) {
        super(type, level);
    }

    /** Spawns the ring round {@code centre} (the caster's feet). */
    public static CampRingConstruct spawnRing(ServerPlayer owner, ResourceLocation abilityId, Vec3 centre,
                                              float scaledDamage, double radius, VfxRamp ramp, int lifeTicks) {
        if (!(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) {
            throw new IllegalArgumentException("damage " + scaledDamage);
        }
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.CAMP_RING_CONSTRUCT.get(), owner,
                abilityId, centre, lifeTicks, e -> {
                    e.damage = scaledDamage;
                    e.baseRadius = radius;
                    e.ramp = ramp;
                });
    }

    public float damage() { return damage; }

    public double baseRadius() { return baseRadius; }

    private int totalLife = BlazingRingCampMath.LIFE_TICKS;

    /** Ticks since the ring appeared (0 on its first tick). */
    public int age() { return totalLife - 1 - life; }

    @Override
    public void configure(ServerPlayer owner, ResourceLocation abilityId, int lifeTicks) {
        super.configure(owner, abilityId, lifeTicks);
        this.totalLife = lifeTicks;
    }

    @Override
    protected void constructTick() {
        if (damage < 0f || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || !owner.isAlive()) {
            onExpire();
            discard();
            return;
        }
        int age = age();
        Vec3 centre = position();
        double radius = BlazingRingCampMath.radiusAt(baseRadius, age);
        if (age == 0) vfx().play(BlazingRingCampVfx.ignite(centre, baseRadius, ramp));
        if (effect == null) effect = vfx().startAnchored(BlazingRingCampVfx.standing(baseRadius, ramp));
        if (age % BlazingRingCampVfx.REFRESH_TICKS == 0) {
            vfx().play(BlazingRingCampVfx.breathe(centre, radius, BlazingRingCampMath.breath(age), ramp));
        }
        if (BlazingRingCampMath.exhaleStart(age)) {
            Vec3 look = owner.getLookAngle();
            Vec3 mouth = owner.getEyePosition().add(look.x * 0.35, -0.2, look.z * 0.35);
            vfx().play(BlazingRingCampVfx.mouthFlame(mouth, look, ramp));
            FireCues.playBeat(level, centre, abilityId().toString(), Beat.LOOP);
        }
        if (age >= BlazingRingCampMath.GROW_TICKS) burn(level, owner, centre, radius, age); // the growing ring is harmless: it must not sweep the ground inside it
    }

    private void burn(ServerLevel level, ServerPlayer owner, Vec3 c, double radius, int age) {
        double reach = radius + BlazingRingCampMath.HALF_WIDTH + 0.5;
        AABB search = new AABB(c.x - reach, c.y - 0.5, c.z - reach, c.x + reach, c.y + BlazingRingCampMath.HEIGHT + 0.5, c.z + reach);
        DamageSource source = FireDamage.source(level, this, owner);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e)
                        && e != owner.getRootVehicle() && !owner.isPassengerOfSameVehicle(e))) {
            AABB box = target.getBoundingBox();
            if (!BlazingRingCampMath.touchesBand(c.x, c.y, c.z, radius,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) continue;
            Integer last = lastHit.get(target.getUUID());
            if (last != null && age - last < BlazingRingCampMath.REHIT_TICKS) continue;
            lastHit.put(target.getUUID(), age); // a refused hit still counts as this creature's hit for now
            if (!target.hurt(source, damage)) continue;
            double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double[] push = BlazingRingMath.knockback(target.getX() - c.x, target.getZ() - c.z,
                    BlazingRingCampMath.PUSH, BlazingRingCampMath.LIFT, resistance);
            target.setDeltaMovement(target.getDeltaMovement().add(push[0], push[1], push[2]));
            target.hurtMarked = true;
            target.setSecondsOnFire(BlazingRingCampMath.IGNITE_SECONDS);
        }
    }

    @Override
    protected void onExpire() {
        if (damage < 0f) return;
        if (effect != null) effect.stop();
        vfx().play(BlazingRingCampVfx.fizzle(position(), baseRadius, ramp));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (damage < 0f) return;
        tag.putFloat("Damage", damage);
        tag.putDouble("Radius", baseRadius);
        tag.putInt("TotalLife", totalLife);
        tag.putString("Ramp", ramp.name());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = -1f;
        this.ramp = VfxRamp.FIRE;
        this.lastHit.clear();
        this.effect = null; // a reloaded ring restarts its sustained effect on its next tick
        if (!tag.contains("Damage", 99)) return;
        float saved = tag.getFloat("Damage");
        if (saved >= 0f && Float.isFinite(saved)) this.damage = saved;
        double r = tag.getDouble("Radius");
        if (r > 0 && Double.isFinite(r)) this.baseRadius = r;
        int total = tag.getInt("TotalLife");
        if (total > 0) this.totalLife = total;
        try {
            this.ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            this.ramp = VfxRamp.FIRE;
        }
    }
}
