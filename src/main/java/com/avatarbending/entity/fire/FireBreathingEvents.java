package com.avatarbending.entity.fire;

import com.avatarbending.AvatarBending;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The smokescreen at the source: a mob standing in a live cloud cannot take its caster as a target
 * (the target change is cancelled), so a live target goal (nearest-player, hurt-by) cannot re-acquire the
 * caster between two of the cloud's scans. The scan still clears targets, last attacker and anger.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireBreathingEvents {
    private FireBreathingEvents() {}

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();
        if (target == null || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (FireBreathConstruct.hides(mob, target)) event.setCanceled(true);
    }
}
