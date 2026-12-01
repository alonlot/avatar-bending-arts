package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.CondensationRules;
import com.avatarbending.entity.water.IceGauntletConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * #5 shift, the ice gauntlet: "a hand sheath that parries". While sheathed, a melee blow (a living
 * direct attacker, not a projectile, not an explosion) is cut to
 * {@link CondensationRules#PARRY_FACTOR}, the attacker is shoved back, and the sheath loses one of
 * its {@link CondensationRules#GAUNTLET_PARRIES} parries; the last one cracks it
 * ({@link IceGauntletConstruct#crack}). Server-side Forge-bus handler; the sheath is an expiry time
 * and a parry count in the bender's persistent data (survives nothing past the ten seconds, so no
 * save handling is needed).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterDefenseHandler {
    public static final String GAUNTLET_UNTIL = "avatarbending_ice_gauntlet_until";
    public static final String GAUNTLET_PARRIES = "avatarbending_ice_gauntlet_parries";
    public static final float PARRY_FACTOR = CondensationRules.PARRY_FACTOR;

    private WaterDefenseHandler() {}

    public static void armGauntlet(LivingEntity entity, int ticks) {
        CompoundTag data = entity.getPersistentData();
        data.putLong(GAUNTLET_UNTIL, entity.level().getGameTime() + Math.max(0, ticks));
        data.putInt(GAUNTLET_PARRIES, CondensationRules.GAUNTLET_PARRIES);
    }

    public static boolean gauntletActive(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        return data.getLong(GAUNTLET_UNTIL) > entity.level().getGameTime() && data.getInt(GAUNTLET_PARRIES) > 0;
    }

    public static int parriesLeft(LivingEntity entity) {
        return gauntletActive(entity) ? entity.getPersistentData().getInt(GAUNTLET_PARRIES) : 0;
    }

    public static void disarm(LivingEntity entity) {
        entity.getPersistentData().remove(GAUNTLET_UNTIL);
        entity.getPersistentData().remove(GAUNTLET_PARRIES);
    }

    /** True for a blow the sheath can turn: a living attacker striking directly (no projectile, no blast). */
    static boolean parryable(DamageSource source, LivingEntity victim) {
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.BYPASSES_ARMOR)) return false;
        return source.getDirectEntity() instanceof LivingEntity attacker && attacker == source.getEntity()
                && attacker != victim;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !gauntletActive(victim)) return;
        DamageSource source = event.getSource();
        if (!parryable(source, victim)) return;
        LivingEntity attacker = (LivingEntity) source.getDirectEntity();
        event.setAmount(CondensationRules.parried(event.getAmount()));
        attacker.knockback(CondensationRules.PARRY_SHOVE, victim.getX() - attacker.getX(), victim.getZ() - attacker.getZ());
        int left = CondensationRules.parriesAfterBlock(victim.getPersistentData().getInt(GAUNTLET_PARRIES));
        victim.getPersistentData().putInt(GAUNTLET_PARRIES, left);
        if (victim.level() instanceof ServerLevel server) {
            Vec3 at = victim.getEyePosition().add(attacker.getEyePosition().subtract(victim.getEyePosition())
                    .normalize().scale(0.6)).subtract(0, 0.4, 0);
            WaterSoundCues.playFamily(server, at, IceClaws.FAMILY, "impact", 0.8f);
            WaterVfx.emitterFor(victim, victim instanceof ServerPlayer p ? p : null)
                    .play(IceClawsVfx.parry(at, attacker.position().subtract(victim.position())));
        }
        if (left <= 0) {
            disarm(victim);
            if (victim instanceof ServerPlayer player) {
                for (IceGauntletConstruct g : WaterConstructs.ownedBy(player, IceGauntletConstruct.class)) g.crack();
            }
        }
    }
}
