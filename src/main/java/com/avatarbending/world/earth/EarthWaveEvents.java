package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Earth spec passive <b>Concentration</b>: "the earth wave costs enormous energy and the slightest
 * distraction loses control" - any damage to a rider collapses the wave (or the elevator) under
 * them and dismounts them.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthWaveEvents {
    private EarthWaveEvents() {}

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getAmount() <= 0f) return;
        if (e.getVehicle() instanceof EarthWaveConstruct wave) wave.collapse();
    }
}
