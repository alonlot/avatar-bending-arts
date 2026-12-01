package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Earth armor's fire resistance and meteor fall's landing (earth spec #15). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthArmorEvents {
    private EarthArmorEvents() {}

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!EarthStatuses.has(player, EarthStatus.EARTH_ARMOR)) return;
        if (!event.getSource().is(DamageTypeTags.IS_FIRE)) return;
        event.setAmount(EarthArmorBehaviour.absorbFire(player, event.getAmount()));
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!EarthStatuses.has(player, EarthStatus.METEOR_FALL)) return;
        float release = EarthStatuses.magnitude(player, EarthStatus.METEOR_FALL);
        event.setDamageMultiplier(0f);
        EarthStatuses.clear(player, EarthStatus.METEOR_FALL);
        MeteorFallBehaviour.impact(player, event.getDistance(), release);
    }
}
