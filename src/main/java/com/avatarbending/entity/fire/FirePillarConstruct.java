package com.avatarbending.entity.fire;

import com.avatarbending.ability.fire.FirePillarMath;
import com.avatarbending.ability.fire.FirePillarVfx;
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

/**
 * One column of the fire pillar ({@code fire_stream} SHIFT variant): a stationary construct standing on the
 * ground that rises, stands and sinks on the {@link FirePillarMath} timeline. Area denial: every
 * {@link FirePillarMath#PULSE_TICKS} ticks, each living creature inside the column is hurt with fire damage
 * and, if the hit landed, thrown up and out and set alight. It places no fire blocks. The owner (and what
 * the owner rides) is never hurt; with the owner offline the column hurts nobody and ends. The look is sent
 * through the VfxSpec seam ({@link FirePillarVfx}); the renderer is a no-op.
 */
public class FirePillarConstruct extends BendingConstruct {

    /** Damage per pulse, already scaled; negative = never configured (a corrupt save): discards itself. */
    private float damage = -1f;
    private float height = (float) FirePillarMath.HEIGHT;
    private VfxRamp ramp = VfxRamp.FIRE;

    public FirePillarConstruct(EntityType<? extends FirePillarConstruct> type, Level level) {
        super(type, level);
    }

    /** Spawns a column standing on {@code base} (a ground point), {@code height} tall at full size. */
    public static FirePillarConstruct spawnColumn(ServerPlayer owner, ResourceLocation abilityId, Vec3 base,
                                                  float scaledDamage, double height, VfxRamp ramp) {
        if (!(scaledDamage >= 0f) || !Float.isFinite(scaledDamage)) {
            throw new IllegalArgumentException("damage " + scaledDamage);
        }
        return BendingConstruct.spawn(owner.serverLevel(), FireEntities.FIRE_PILLAR_CONSTRUCT.get(), owner,
                abilityId, base, FirePillarMath.LIFE_TICKS, e -> {
                    e.damage = scaledDamage;
                    e.height = (float) height;
                    e.ramp = ramp;
                });
    }

    public float damage() { return damage; }

    /** Ticks since the column appeared (0 on its first tick). */
    public int age() { return FirePillarMath.LIFE_TICKS - 1 - life; }

    @Override
    protected void constructTick() {
        if (damage < 0f || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null) { // an ownerless pillar must not hurt anyone (no attacker: it would sail past PvP rules)
            onExpire();
            discard();
            return;
        }
        int age = age();
        Vec3 base = position();
        double h = FirePillarMath.heightAt(age, height);
        if (age == 0) {
            vfx().play(FirePillarVfx.eruption(base, ramp));
            FireCues.playBeat(level, base, abilityId().toString(), Beat.CAST);
        }
        if (age % FirePillarVfx.REFRESH_TICKS == 0) vfx().play(FirePillarVfx.column(base, h, ramp));
        if (age > 0 && age % 20 == 0) FireCues.playBeat(level, base, abilityId().toString(), Beat.LOOP);
        if (FirePillarMath.pulseDue(age)) pulse(level, owner, base, h);
    }

    private void pulse(ServerLevel level, ServerPlayer owner, Vec3 base, double h) {
        double r = FirePillarMath.RADIUS;
        AABB search = new AABB(base.x - r - 1, base.y - 0.5, base.z - r - 1, base.x + r + 1, base.y + h + 0.5, base.z + r + 1);
        DamageSource source = FireDamage.source(level, this, owner);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e.isAlive() && !e.isSpectator() && !isOwner(e) && !ridesWith(owner, e))) {
            AABB box = target.getBoundingBox();
            if (!FirePillarMath.inColumn(base.x, base.y, base.z, r, h,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) continue;
            if (!target.hurt(source, damage)) continue; // refused (PvP off, fire immune...): no lift, no ignition
            double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double[] v = FirePillarMath.pulse(target.getX() - base.x, target.getZ() - base.z,
                    FirePillarMath.LIFT, FirePillarMath.PUSH, resistance);
            target.setDeltaMovement(target.getDeltaMovement().add(v[0], v[1], v[2]));
            target.hurtMarked = true;
            target.setSecondsOnFire(FirePillarMath.IGNITE_SECONDS);
        }
    }

    private static boolean ridesWith(ServerPlayer owner, Entity other) {
        return other == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(other);
    }

    @Override
    protected void onExpire() {
        if (damage < 0f) return;
        vfx().play(FirePillarVfx.fizzle(position(), ramp));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (damage < 0f) return;
        tag.putFloat("Damage", damage);
        tag.putFloat("Height", height);
        tag.putString("Ramp", ramp.name());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = -1f;
        this.ramp = VfxRamp.FIRE;
        if (!tag.contains("Damage", 99)) return;
        float saved = tag.getFloat("Damage");
        if (saved >= 0f && Float.isFinite(saved)) this.damage = saved;
        float savedHeight = tag.getFloat("Height");
        if (savedHeight > 0f && Float.isFinite(savedHeight)) this.height = savedHeight;
        try {
            this.ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            this.ramp = VfxRamp.FIRE;
        }
    }
}
