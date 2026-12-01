package com.avatarbending.entity.earth;

import com.avatarbending.registry.EarthEntities;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.SurveyorsChains;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Dai Li surveyors' chains thrown from the sleeves (earth spec 6, spec 7). Whatever living thing
 * they strike is wrapped: a light blow and Slowness II for {@link #SLOW_TICKS}; a player is also
 * bound ({@link SurveyorsChains#bind}), which the earth cast gate refuses for
 * {@link SurveyorsChains#INHIBIT_TICKS} (plan Task 5 ruling: any player; Plan 3B chooses which
 * elements respect it). The chains then drop where they landed. Drawn tumbling end over end.
 */
public class SurveyorsChainsEntity extends ThrowableItemProjectile {
    public static final float DAMAGE = 2.0f;
    public static final int SLOW_TICKS = 100;

    public SurveyorsChainsEntity(EntityType<? extends SurveyorsChainsEntity> type, Level level) {
        super(type, level);
    }

    public SurveyorsChainsEntity(Level level, LivingEntity thrower) {
        super(EarthEntities.SURVEYORS_CHAINS.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return EarthItems.SURVEYORS_CHAINS.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!level().isClientSide) bind(hit.getEntity());
    }

    /** Wraps the target: a light blow, Slowness II, and for a player a bending inhibition. */
    public void bind(Entity target) {
        if (!(target instanceof LivingEntity living)) return;
        living.hurt(damageSources().thrown(this, getOwner()), DAMAGE);
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1), getOwner());
        if (living instanceof ServerPlayer player) SurveyorsChains.bind(player);
        level().playSound(null, getX(), getY(), getZ(), EarthSounds.CHAINS_BIND.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && !isRemoved()) {
            spawnAtLocation(getItem().copy());
            discard();
        }
    }
}
