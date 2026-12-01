package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.DustCloudConstruct;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dust Cloud (earth spec #10) as cover for creatures, not only players: a creature blinded by a
 * cloud it stands in, or looking for a target that stands inside a cloud, cannot pick that target
 * (the target change is cancelled). Players are covered by the Blindness the cloud applies.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class DustCloudEvents {
    private DustCloudEvents() {}

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity viewer = event.getEntity();
        LivingEntity target = event.getNewTarget();
        if (target == null || viewer.level().isClientSide) return;
        if (DustCloudConstruct.conceals(viewer, target)) event.setCanceled(true);
    }
}
